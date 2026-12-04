package com.example

import com.example.data.GameCatalog
import com.example.data.NpcType
import com.example.data.PlayerStats
import com.example.engine.IslandWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameFoundationTest {

    @Test
    fun starterStatsMatchPromptRequirements() {
        val stats = PlayerStats()
        assertEquals(1, stats.level)
        assertEquals(2500, stats.beli)
        assertEquals(0, stats.xp)
        assertTrue(stats.maxHealth > 0f)
        assertTrue(stats.maxEnergy > 0f)
    }

    @Test
    fun islandWorldHasCentralPlazaDockBossMountainAndOcean() {
        val plazaY = IslandWorld.getWalkableSurfaceHeight(0f, 3.5f)
        assertTrue("Central plaza should be above water", plazaY > 2.5f)

        val dockY = IslandWorld.getWalkableSurfaceHeight(3.0f, 51.0f)
        assertEquals(IslandWorld.DOCK_DECK_Y, dockY, 0.05f)
        val underDockWaterY = IslandWorld.getTerrainHeight(3.0f, 51.0f)
        assertTrue("Dock should extend over water", underDockWaterY < IslandWorld.WATER_LEVEL - 1.0f)
        val boatWaterY = IslandWorld.getTerrainHeight(IslandWorld.BOAT_DOCK_SPAWN_X, IslandWorld.BOAT_DOCK_SPAWN_Z)
        assertTrue("Boat spawn should be in deep water", boatWaterY < IslandWorld.WATER_LEVEL - 1.5f)

        val bossPeakY = IslandWorld.getWalkableSurfaceHeight(-38f, -36f)
        assertTrue("Boss plateau should be elevated", bossPeakY > 10f)

        val oceanY = IslandWorld.getTerrainHeight(150f, 150f)
        assertTrue("Surrounding ocean seabed should be below water level", oceanY < IslandWorld.WATER_LEVEL)
    }

    @Test
    fun allFiveInteractiveNpcsAreConfigured() {
        val types = GameCatalog.npcs.map { it.type }.toSet()
        assertEquals(5, types.size)
        assertTrue(types.contains(NpcType.QUEST_GIVER))
        assertTrue(types.contains(NpcType.FRUIT_DEALER))
        assertTrue(types.contains(NpcType.SWORD_DEALER))
        assertTrue(types.contains(NpcType.FIGHTING_TEACHER))
        assertTrue(types.contains(NpcType.BOAT_DEALER))
    }

    @Test
    fun obstacleResolutionPushesOutOfCentralMonument() {
        val out = FloatArray(2)
        IslandWorld.resolveObstacles(0.1f, 0.1f, 0.55f, out)
        val dist = kotlin.math.sqrt(out[0] * out[0] + out[1] * out[1])
        assertTrue("Player should be pushed outside central monument radius", dist >= 1.9f)
    }
}
