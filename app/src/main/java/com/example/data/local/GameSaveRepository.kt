package com.example.data.local

import com.example.data.ActiveQuestState
import com.example.data.CharacterCustomization
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.HairStyle
import com.example.data.PlayerInventory
import com.example.data.PlayerStats

data class LoadedSaveData(
    val stats: PlayerStats,
    val inventory: PlayerInventory,
    val customization: CharacterCustomization,
    val settings: GameSettings,
    val activeQuest: ActiveQuestState?,
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val yawDeg: Float
)

class GameSaveRepository(private val dao: PlayerSaveDao) {

    suspend fun loadOrCreate(userId: String): LoadedSaveData {
        val existing = dao.getSave(userId)
        if (existing == null) {
            val fresh = PlayerSaveEntity(userId = userId)
            dao.upsertSave(fresh)
            return existingToDomain(fresh)
        }
        return existingToDomain(existing)
    }

    suspend fun saveState(
        userId: String,
        stats: PlayerStats,
        inventory: PlayerInventory,
        customization: CharacterCustomization,
        settings: GameSettings,
        activeQuest: ActiveQuestState?,
        posX: Float,
        posY: Float,
        posZ: Float,
        yawDeg: Float
    ) {
        val entity = PlayerSaveEntity(
            userId = userId,
            level = stats.level,
            xp = stats.xp,
            beli = stats.beli,
            health = stats.health,
            energy = stats.energy,
            statPoints = stats.statPoints,
            meleeStat = stats.meleeStat,
            defenseStat = stats.defenseStat,
            swordStat = stats.swordStat,
            fruitStat = stats.fruitStat,
            ownedFruitsCsv = inventory.ownedFruitIds.joinToString(","),
            equippedFruitId = inventory.equippedFruitId,
            ownedSwordsCsv = inventory.ownedSwordIds.joinToString(","),
            equippedSwordId = inventory.equippedSwordId,
            ownedStylesCsv = inventory.ownedStyleIds.joinToString(","),
            equippedStyleId = inventory.equippedStyleId,
            ownedBoatsCsv = inventory.ownedBoatIds.joinToString(","),
            activeBoatId = inventory.activeBoatId,
            activeQuestId = activeQuest?.questId,
            activeQuestProgress = activeQuest?.progress ?: 0,
            posX = posX,
            posY = posY,
            posZ = posZ,
            yawDeg = yawDeg,
            skinColorArgb = customization.skinColorArgb,
            hairStyleName = customization.hairStyle.name,
            hairColorArgb = customization.hairColorArgb,
            coatColorArgb = customization.coatColorArgb,
            pantsColorArgb = customization.pantsColorArgb,
            graphicsQualityName = settings.graphicsQuality.name,
            cameraSensitivity = settings.cameraSensitivity,
            invertY = settings.invertY,
            showFps = settings.showFps,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertSave(entity)
    }

    suspend fun resetSave(userId: String): LoadedSaveData {
        dao.clearSave(userId)
        val fresh = PlayerSaveEntity(userId = userId)
        dao.upsertSave(fresh)
        return existingToDomain(fresh)
    }

    private fun existingToDomain(entity: PlayerSaveEntity): LoadedSaveData {
        val maxHp = PlayerStats.computeMaxHealth(entity.level, entity.defenseStat)
        val maxEn = PlayerStats.computeMaxEnergy(entity.level, entity.fruitStat)
        val xpToNext = PlayerStats.xpRequiredForLevel(entity.level)
        val stats = PlayerStats(
            level = entity.level,
            xp = entity.xp,
            xpToNext = xpToNext,
            beli = entity.beli,
            health = entity.health.coerceIn(1f, maxHp),
            maxHealth = maxHp,
            energy = entity.energy.coerceIn(0f, maxEn),
            maxEnergy = maxEn,
            statPoints = entity.statPoints,
            meleeStat = entity.meleeStat,
            defenseStat = entity.defenseStat,
            swordStat = entity.swordStat,
            fruitStat = entity.fruitStat
        )
        val styles = parseCsv(entity.ownedStylesCsv).ifEmpty { setOf("style_brawler") }
        val inventory = PlayerInventory(
            ownedFruitIds = parseCsv(entity.ownedFruitsCsv),
            equippedFruitId = entity.equippedFruitId,
            ownedSwordIds = parseCsv(entity.ownedSwordsCsv),
            equippedSwordId = entity.equippedSwordId,
            ownedStyleIds = styles,
            equippedStyleId = entity.equippedStyleId.ifBlank { "style_brawler" },
            ownedBoatsCsvToSet(entity.ownedBoatsCsv),
            activeBoatId = entity.activeBoatId
        )
        val customization = CharacterCustomization(
            skinColorArgb = entity.skinColorArgb,
            hairStyle = HairStyle.entries.firstOrNull { it.name == entity.hairStyleName } ?: HairStyle.STRAW_HAT,
            hairColorArgb = entity.hairColorArgb,
            coatColorArgb = entity.coatColorArgb,
            pantsColorArgb = entity.pantsColorArgb
        )
        val settings = GameSettings(
            graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == entity.graphicsQualityName } ?: GraphicsQuality.HIGH,
            cameraSensitivity = entity.cameraSensitivity.coerceIn(0.4f, 2.2f),
            invertY = entity.invertY,
            showFps = entity.showFps
        )
        val quest = entity.activeQuestId?.takeIf { it.isNotBlank() }?.let { qid ->
            ActiveQuestState(questId = qid, progress = entity.activeQuestProgress)
        }
        return LoadedSaveData(
            stats = stats,
            inventory = inventory,
            customization = customization,
            settings = settings,
            activeQuest = quest,
            posX = entity.posX,
            posY = entity.posY,
            posZ = entity.posZ,
            yawDeg = entity.yawDeg
        )
    }

    private fun ownedBoatsCsvToSet(csv: String): Set<String> = parseCsv(csv)

    private fun parseCsv(csv: String): Set<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}
