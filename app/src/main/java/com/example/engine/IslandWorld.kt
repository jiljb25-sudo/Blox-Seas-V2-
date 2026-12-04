package com.example.engine

import com.example.data.EnemyArchetype
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class BuildingSpec(
    val id: String,
    val x: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val wallHeight: Float,
    val roofHeight: Float,
    val yawDeg: Float,
    val wallColorArgb: Int,
    val roofColorArgb: Int,
    val hasAwning: Boolean = true,
    val awningColorArgb: Int = 0xFFD9383A.toInt()
)

data class PalmTreeSpec(
    val x: Float,
    val z: Float,
    val height: Float,
    val leanAngle: Float,
    val leanDirDeg: Float
)

data class RockSpec(
    val x: Float,
    val z: Float,
    val radius: Float,
    val height: Float
)

data class EnemySpawnSpec(
    val id: String,
    val archetype: EnemyArchetype,
    val x: Float,
    val z: Float
)

data class CircleCollider(
    val x: Float,
    val z: Float,
    val radius: Float
)

object IslandWorld {
    const val WATER_LEVEL = 0.0f
    const val DOCK_MIN_X = -2.8f
    const val DOCK_MAX_X = 8.2f
    const val DOCK_MIN_Z = 37.5f
    const val DOCK_MAX_Z = 58.0f
    const val DOCK_DECK_Y = 1.65f

    const val BOAT_DOCK_SPAWN_X = 12.8f
    const val BOAT_DOCK_SPAWN_Z = 54.0f

    val buildings: List<BuildingSpec> = listOf(
        // Tavern / Quest Hall near Commander Marco
        BuildingSpec(
            id = "b_quest_hall",
            x = -12.0f, z = -11.5f,
            width = 7.5f, depth = 6.5f, wallHeight = 4.2f, roofHeight = 2.6f, yawDeg = 20f,
            wallColorArgb = 0xFFEADBC8.toInt(), roofColorArgb = 0xFFB8432E.toInt(),
            hasAwning = true, awningColorArgb = 0xFF1D4ED8.toInt()
        ),
        // Fruit Shop beside Zephyr
        BuildingSpec(
            id = "b_fruit_shop",
            x = -21.5f, z = 10.5f,
            width = 6.2f, depth = 5.5f, wallHeight = 3.8f, roofHeight = 2.3f, yawDeg = 75f,
            wallColorArgb = 0xFFF3E5D8.toInt(), roofColorArgb = 0xFF6D28D9.toInt(),
            hasAwning = true, awningColorArgb = 0xFF2CE6D8.toInt()
        ),
        // Sword Dojo beside Master Kenji
        BuildingSpec(
            id = "b_sword_dojo",
            x = 20.5f, z = -13.5f,
            width = 8.0f, depth = 6.4f, wallHeight = 4.0f, roofHeight = 2.8f, yawDeg = -35f,
            wallColorArgb = 0xFFE2D4C0.toInt(), roofColorArgb = 0xFF0F766E.toInt(),
            hasAwning = true, awningColorArgb = 0xFFFFC845.toInt()
        ),
        // Village Cottage 1
        BuildingSpec(
            id = "b_cottage_1",
            x = 13.0f, z = 12.5f,
            width = 6.4f, depth = 5.6f, wallHeight = 3.6f, roofHeight = 2.2f, yawDeg = -15f,
            wallColorArgb = 0xFFF2E2CE.toInt(), roofColorArgb = 0xFFC2593F.toInt(),
            hasAwning = false
        ),
        // Village Cottage 2
        BuildingSpec(
            id = "b_cottage_2",
            x = -11.0f, z = 20.0f,
            width = 6.0f, depth = 5.4f, wallHeight = 3.5f, roofHeight = 2.2f, yawDeg = 12f,
            wallColorArgb = 0xFFEDE0D4.toInt(), roofColorArgb = 0xFF9A3412.toInt(),
            hasAwning = true, awningColorArgb = 0xFFD9383A.toInt()
        ),
        // Harbor Warehouse near Docks
        BuildingSpec(
            id = "b_harbor_house",
            x = -9.5f, z = 30.5f,
            width = 7.0f, depth = 5.8f, wallHeight = 3.8f, roofHeight = 2.2f, yawDeg = 8f,
            wallColorArgb = 0xFFD6C3A5.toInt(), roofColorArgb = 0xFF334155.toInt(),
            hasAwning = true, awningColorArgb = 0xFF38BDF8.toInt()
        )
    )

    val palmTrees: List<PalmTreeSpec> = listOf(
        PalmTreeSpec(-28f, 24f, 8.2f, 11f, 35f),
        PalmTreeSpec(-34f, 18f, 9.5f, 14f, 110f),
        PalmTreeSpec(-24f, 34f, 7.6f, 10f, 200f),
        PalmTreeSpec(22f, 28f, 8.8f, 12f, -45f),
        PalmTreeSpec(30f, 22f, 9.2f, 15f, 65f),
        PalmTreeSpec(18f, 36f, 7.4f, 9f, 130f),
        PalmTreeSpec(44f, 10f, 8.4f, 12f, 240f),
        PalmTreeSpec(48f, -8f, 9.0f, 13f, 15f),
        PalmTreeSpec(38f, -24f, 8.5f, 10f, 310f),
        PalmTreeSpec(-44f, 4f, 9.4f, 12f, 80f),
        PalmTreeSpec(-40f, -12f, 8.0f, 11f, 190f),
        PalmTreeSpec(14f, -38f, 8.8f, 12f, 40f),
        PalmTreeSpec(28f, -44f, 9.6f, 14f, 160f),
        PalmTreeSpec(-6f, -46f, 8.1f, 10f, 270f),
        PalmTreeSpec(55f, 2f, 7.8f, 16f, 90f),
        PalmTreeSpec(-52f, 20f, 7.5f, 15f, 220f)
    )

    val rocks: List<RockSpec> = listOf(
        RockSpec(-48f, -24f, 3.2f, 3.6f),
        RockSpec(-28f, -48f, 3.5f, 4.0f),
        RockSpec(-49f, -42f, 3.8f, 4.5f),
        RockSpec(50f, -26f, 2.8f, 2.9f),
        RockSpec(56f, 16f, 3.1f, 3.0f),
        RockSpec(-36f, 40f, 2.7f, 2.5f),
        RockSpec(26f, 44f, 2.5f, 2.2f),
        RockSpec(0f, -54f, 3.0f, 3.1f)
    )

    val enemySpawns: List<EnemySpawnSpec> = listOf(
        // Eastern Bandit Camp (Lv 1)
        EnemySpawnSpec("bandit_1", EnemyArchetype.BANDIT, 30f, -2f),
        EnemySpawnSpec("bandit_2", EnemyArchetype.BANDIT, 37f, 6f),
        EnemySpawnSpec("bandit_3", EnemyArchetype.BANDIT, 42f, -7f),
        EnemySpawnSpec("bandit_4", EnemyArchetype.BANDIT, 35f, 14f),
        // Northern Coastal Cove - Tough Pirates (Lv 3)
        EnemySpawnSpec("pirate_1", EnemyArchetype.TOUGH_PIRATE, 8f, -34f),
        EnemySpawnSpec("pirate_2", EnemyArchetype.TOUGH_PIRATE, 18f, -40f),
        EnemySpawnSpec("pirate_3", EnemyArchetype.TOUGH_PIRATE, -4f, -40f),
        // Outer Raiders (Lv 5)
        EnemySpawnSpec("raider_1", EnemyArchetype.ISLAND_RAIDER, 26f, -32f),
        EnemySpawnSpec("raider_2", EnemyArchetype.ISLAND_RAIDER, -16f, -38f),
        // Summit Peak Boss (Lv 8)
        EnemySpawnSpec("boss_ironjaw", EnemyArchetype.BOSS_CAPTAIN_IRONJAW, -38f, -38f)
    )

    val colliders: List<CircleCollider> by lazy {
        val list = mutableListOf<CircleCollider>()
        buildings.forEach { b ->
            val r = max(b.width, b.depth) * 0.48f
            list.add(CircleCollider(b.x, b.z, r))
        }
        palmTrees.forEach { p ->
            list.add(CircleCollider(p.x, p.z, 0.72f))
        }
        rocks.forEach { r ->
            list.add(CircleCollider(r.x, r.z, r.radius * 0.85f))
        }
        // Central spawn monument pedestal
        list.add(CircleCollider(0f, 0f, 1.55f))
        list
    }

    fun getTerrainHeight(x: Float, z: Float): Float {
        // Elliptical island distance
        val nx = x / 68f
        val nz = z / 66f
        val r = sqrt(nx * nx + nz * nz)

        // Coastline undulation
        val angle = kotlin.math.atan2(z, x)
        val coastMod = 0.06f * sin(angle * 3f + 0.5f) + 0.04f * cos(angle * 5f - 1.1f)
        val effR = r + coastMod

        // Base island profile: flat interior -> sandy beach -> seabed
        var h = when {
            effR < 0.62f -> 3.2f
            effR < 0.88f -> {
                val t = Math3D.smoothStep(0.62f, 0.88f, effR)
                Math3D.lerp(3.2f, 0.35f, t)
            }
            effR < 1.18f -> {
                val t = Math3D.smoothStep(0.88f, 1.18f, effR)
                Math3D.lerp(0.35f, -6.2f, t)
            }
            else -> -6.2f
        }

        // Gentle rolling meadows on east & north
        val gentleWaves = 0.45f * sin(x * 0.08f) * cos(z * 0.08f)
        val interiorMask = 1f - Math3D.smoothStep(0.55f, 0.85f, effR)
        h += gentleWaves * interiorMask

        // Flatten Central Village & Plaza (radius < 26)
        val villageDist = Math3D.dist2D(x, z, 0f, 2f)
        if (villageDist < 28f) {
            val flatBlend = 1f - Math3D.smoothStep(18f, 28f, villageDist)
            h = Math3D.lerp(h, 3.2f, flatBlend)
        }

        // Northwest Boss Mountain Peak at (-38, -36)
        val bossDist = Math3D.dist2D(x, z, -38f, -36f)
        if (bossDist < 26f) {
            val peakFactor = 1f - Math3D.smoothStep(10f, 26f, bossDist)
            val targetBossH = 12.5f
            h = max(h, Math3D.lerp(3.2f, targetBossH, peakFactor))
        }

        // Scenic Mountain Ramp from (-18, -18) up to Boss Plateau (-32, -31)
        val rampProj = projectOntoSegment(x, z, -16f, -18f, -32f, -31f)
        if (rampProj.dist < 5.5f) {
            val rampWidthMask = 1f - Math3D.smoothStep(2.6f, 5.5f, rampProj.dist)
            val rampHeight = Math3D.lerp(3.2f, 12.5f, rampProj.t)
            h = Math3D.lerp(h, max(h, rampHeight), rampWidthMask)
        }

        // Southwestern Cliff Ridge at (-44, 16)
        val swHillDist = Math3D.dist2D(x, z, -44f, 16f)
        if (swHillDist < 18f) {
            val hill = 6.2f * exp(-(swHillDist * swHillDist) / (2f * 8.5f * 8.5f))
            h += hill * interiorMask
        }

        // Southeastern Lookout Hill at (44, 24)
        val seHillDist = Math3D.dist2D(x, z, 44f, 24f)
        if (seHillDist < 16f) {
            val hill = 4.6f * exp(-(seHillDist * seHillDist) / (2f * 7.5f * 7.5f))
            h += hill * interiorMask
        }

        // South Harbor Cove carving so the Wooden Dock extends seamlessly over ocean water
        if (z > 32f && abs(x - 4f) < 22f) {
            val xMask = 1f - Math3D.smoothStep(11f, 22f, abs(x - 4f))
            val zProgress = Math3D.smoothStep(32f, 52f, z)
            val coveDepth = Math3D.lerp(h, -4.6f, zProgress)
            h = Math3D.lerp(h, min(h, coveDepth), xMask)
        }

        return h
    }

    fun getWalkableSurfaceHeight(x: Float, z: Float): Float {
        val terrain = getTerrainHeight(x, z)
        if (x in DOCK_MIN_X..DOCK_MAX_X && z in DOCK_MIN_Z..DOCK_MAX_Z) {
            return max(terrain, DOCK_DECK_Y)
        }
        return terrain
    }

    fun isOnDock(x: Float, z: Float): Boolean =
        x in DOCK_MIN_X..DOCK_MAX_X && z in DOCK_MIN_Z..DOCK_MAX_Z

    fun getRoadFactor(x: Float, z: Float): Float {
        var factor = 0f
        // Central spawn plaza stone ring
        val plazaDist = Math3D.dist2D(x, z, 0f, 0f)
        factor = max(factor, 1f - Math3D.smoothStep(7.5f, 10.0f, plazaDist))

        // Road segments
        factor = max(factor, segmentRoadFactor(x, z, 0f, 6f, 2.7f, 38.5f, 2.3f)) // Plaza -> Dock
        factor = max(factor, segmentRoadFactor(x, z, 0f, 0f, -15.5f, 7.5f, 1.9f)) // Plaza -> Fruit Stall
        factor = max(factor, segmentRoadFactor(x, z, 0f, 0f, 14.5f, -9.5f, 1.9f)) // Plaza -> Sword Dojo
        factor = max(factor, segmentRoadFactor(x, z, 14.5f, -9.5f, 33f, -2f, 2.0f)) // Dojo -> Bandit Camp
        factor = max(factor, segmentRoadFactor(x, z, -6f, -5f, -18f, -18f, 2.0f)) // Plaza -> Fighting Teacher
        factor = max(factor, segmentRoadFactor(x, z, -18f, -18f, -34f, -33f, 2.2f)) // Mountain Ramp to Boss
        factor = max(factor, segmentRoadFactor(x, z, 2f, -6f, 8f, -34f, 2.0f)) // Plaza -> Northern Cove
        return factor.coerceIn(0f, 1f)
    }

    fun getZoneName(x: Float, z: Float): String {
        val bossDist = Math3D.dist2D(x, z, -38f, -36f)
        if (bossDist < 19f) return "Summit Peak (Boss)"
        if (isOnDock(x, z) || Math3D.dist2D(x, z, 3f, 44f) < 12f) return "Wooden Docks"
        if (getTerrainHeight(x, z) < WATER_LEVEL - 0.15f) return "First Sea Ocean"
        if (Math3D.dist2D(x, z, 36f, 2f) < 19f) return "Bandit Camp"
        if (Math3D.dist2D(x, z, 8f, -38f) < 20f) return "Northern Raider Cove"
        if (Math3D.dist2D(x, z, 0f, 0f) < 11f) return "Central Spawn Plaza"
        if (Math3D.dist2D(x, z, 0f, 2f) < 29f) return "Starter Village"
        return "Starter Island"
    }

    fun resolveObstacles(x: Float, z: Float, entityRadius: Float, outPos: FloatArray) {
        var rx = x
        var rz = z
        for (i in colliders.indices) {
            val c = colliders[i]
            val dx = rx - c.x
            val dz = rz - c.z
            val minDist = c.radius + entityRadius
            val distSq = dx * dx + dz * dz
            if (distSq < minDist * minDist) {
                val dist = sqrt(distSq).coerceAtLeast(0.001f)
                val push = (minDist - dist) / dist
                rx += dx * push
                rz += dz * push
            }
        }
        // Keep within ocean bounds
        rx = rx.coerceIn(-280f, 280f)
        rz = rz.coerceIn(-280f, 280f)
        outPos[0] = rx
        outPos[1] = rz
    }

    private data class SegProj(val t: Float, val dist: Float)

    private fun projectOntoSegment(px: Float, pz: Float, ax: Float, az: Float, bx: Float, bz: Float): SegProj {
        val abx = bx - ax
        val abz = bz - az
        val lenSq = abx * abx + abz * abz
        if (lenSq < 0.0001f) return SegProj(0f, Math3D.dist2D(px, pz, ax, az))
        val t = (((px - ax) * abx + (pz - az) * abz) / lenSq).coerceIn(0f, 1f)
        val cx = ax + abx * t
        val cz = az + abz * t
        return SegProj(t, Math3D.dist2D(px, pz, cx, cz))
    }

    private fun segmentRoadFactor(px: Float, pz: Float, ax: Float, az: Float, bx: Float, bz: Float, halfWidth: Float): Float {
        val proj = projectOntoSegment(px, pz, ax, az, bx, bz)
        return 1f - Math3D.smoothStep(halfWidth * 0.65f, halfWidth * 1.45f, proj.dist)
    }
}
