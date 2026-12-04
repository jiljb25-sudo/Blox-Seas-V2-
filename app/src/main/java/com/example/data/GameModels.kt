package com.example.data

enum class GraphicsQuality(val label: String, val resolutionScale: Float, val drawShadows: Boolean, val detailTrees: Boolean) {
    LOW("Low (Battery)", 0.65f, false, false),
    MEDIUM("Medium (Balanced)", 0.85f, true, true),
    HIGH("High (Ultra 3D)", 1.0f, true, true)
}

enum class HairStyle(val label: String) {
    SPIKY_ANIME("Spiky Pirate"),
    PIRATE_BANDANA("Crimson Bandana"),
    STRAW_HAT("Straw Hat"),
    CAPTAIN_HAT("Captain Bicorne"),
    PONYTAIL("Ronin Ponytail")
}

data class CharacterCustomization(
    val skinColorArgb: Int = 0xFFF3C6A5.toInt(),
    val hairStyle: HairStyle = HairStyle.STRAW_HAT,
    val hairColorArgb: Int = 0xFF1F2430.toInt(),
    val coatColorArgb: Int = 0xFFD9383A.toInt(),
    val pantsColorArgb: Int = 0xFF284B70.toInt()
)

enum class NpcType {
    QUEST_GIVER,
    FRUIT_DEALER,
    SWORD_DEALER,
    FIGHTING_TEACHER,
    BOAT_DEALER
}

data class NpcDefinition(
    val id: String,
    val name: String,
    val roleTitle: String,
    val type: NpcType,
    val x: Float,
    val z: Float,
    val facingYawDeg: Float,
    val greeting: String,
    val coatColorArgb: Int,
    val hatStyle: HairStyle,
    val accentColorArgb: Int
)

data class QuestDefinition(
    val id: String,
    val title: String,
    val description: String,
    val minLevel: Int,
    val targetArchetype: EnemyArchetype,
    val targetCount: Int,
    val rewardXp: Int,
    val rewardBeli: Int
)

data class ActiveQuestState(
    val questId: String,
    val progress: Int = 0
)

data class FruitItem(
    val id: String,
    val name: String,
    val priceBeli: Int,
    val skillName: String,
    val description: String,
    val energyCost: Float,
    val cooldownSec: Float,
    val basePower: Int,
    val elementColorArgb: Int
)

data class SwordItem(
    val id: String,
    val name: String,
    val priceBeli: Int,
    val bonusDamage: Int,
    val rangeBonus: Float,
    val description: String,
    val bladeColorArgb: Int
)

data class FightingStyleItem(
    val id: String,
    val name: String,
    val priceBeli: Int,
    val damageMultiplier: Float,
    val speedMultiplier: Float,
    val description: String,
    val auraColorArgb: Int
)

data class BoatItem(
    val id: String,
    val name: String,
    val priceBeli: Int,
    val speed: Float,
    val description: String,
    val hullColorArgb: Int,
    val sailColorArgb: Int
)

enum class EnemyArchetype(
    val displayName: String,
    val level: Int,
    val maxHealth: Float,
    val attackDamage: Float,
    val xpReward: Int,
    val beliReward: Int,
    val scale: Float,
    val respawnSeconds: Float,
    val isBoss: Boolean,
    val shirtColorArgb: Int,
    val accentColorArgb: Int
) {
    BANDIT(
        displayName = "Island Bandit",
        level = 1,
        maxHealth = 85f,
        attackDamage = 8f,
        xpReward = 45,
        beliReward = 95,
        scale = 1.0f,
        respawnSeconds = 9f,
        isBoss = false,
        shirtColorArgb = 0xFF7A4B31.toInt(),
        accentColorArgb = 0xFFD45D3A.toInt()
    ),
    TOUGH_PIRATE(
        displayName = "Tough Pirate",
        level = 3,
        maxHealth = 165f,
        attackDamage = 15f,
        xpReward = 95,
        beliReward = 210,
        scale = 1.12f,
        respawnSeconds = 11f,
        isBoss = false,
        shirtColorArgb = 0xFF334155.toInt(),
        accentColorArgb = 0xFFEF4444.toInt()
    ),
    ISLAND_RAIDER(
        displayName = "Sea Raider",
        level = 5,
        maxHealth = 260f,
        attackDamage = 22f,
        xpReward = 160,
        beliReward = 350,
        scale = 1.18f,
        respawnSeconds = 13f,
        isBoss = false,
        shirtColorArgb = 0xFF4C1D95.toInt(),
        accentColorArgb = 0xFFF59E0B.toInt()
    ),
    BOSS_CAPTAIN_IRONJAW(
        displayName = "Captain Ironjaw",
        level = 8,
        maxHealth = 720f,
        attackDamage = 36f,
        xpReward = 650,
        beliReward = 1400,
        scale = 1.55f,
        respawnSeconds = 25f,
        isBoss = true,
        shirtColorArgb = 0xFF881337.toInt(),
        accentColorArgb = 0xFFFFC845.toInt()
    )
}

data class PlayerStats(
    val level: Int = 1,
    val xp: Int = 0,
    val xpToNext: Int = 100,
    val beli: Int = 2500,
    val health: Float = 120f,
    val maxHealth: Float = 120f,
    val energy: Float = 100f,
    val maxEnergy: Float = 100f,
    val statPoints: Int = 0,
    val meleeStat: Int = 1,
    val defenseStat: Int = 1,
    val swordStat: Int = 1,
    val fruitStat: Int = 1
) {
    companion object {
        fun xpRequiredForLevel(level: Int): Int = 80 + level * level * 25
        fun computeMaxHealth(level: Int, defenseStat: Int): Float = 100f + (level - 1) * 16f + (defenseStat - 1) * 18f
        fun computeMaxEnergy(level: Int, fruitStat: Int): Float = 90f + (level - 1) * 10f + (fruitStat - 1) * 14f
    }
}

data class PlayerInventory(
    val ownedFruitIds: Set<String> = emptySet(),
    val equippedFruitId: String? = null,
    val ownedSwordIds: Set<String> = emptySet(),
    val equippedSwordId: String? = null,
    val ownedStyleIds: Set<String> = setOf("style_brawler"),
    val equippedStyleId: String = "style_brawler",
    val ownedBoatIds: Set<String> = emptySet(),
    val activeBoatId: String? = null
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val cameraSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val showFps: Boolean = true
)

data class ScreenMarker(
    val id: String,
    val label: String,
    val level: Int,
    val screenX: Float,
    val screenY: Float,
    val healthRatio: Float,
    val isNpc: Boolean,
    val isBoss: Boolean,
    val distance: Float,
    val accentArgb: Int
)

data class FloatingDamageMarker(
    val id: Long,
    val text: String,
    val screenX: Float,
    val screenY: Float,
    val alpha: Float,
    val isCrit: Boolean,
    val isHealOrReward: Boolean
)

data class GameHudSnapshot(
    val stats: PlayerStats = PlayerStats(),
    val inventory: PlayerInventory = PlayerInventory(),
    val customization: CharacterCustomization = CharacterCustomization(),
    val settings: GameSettings = GameSettings(),
    val activeQuest: ActiveQuestState? = null,
    val zoneName: String = "Central Spawn Plaza",
    val fps: Int = 60,
    val isFirstPerson: Boolean = false,
    val isSwimming: Boolean = false,
    val isSailing: Boolean = false,
    val isSprinting: Boolean = false,
    val isCombatReady: Boolean = false,
    val nearbyNpc: NpcDefinition? = null,
    val canBoardBoat: Boolean = false,
    val skillName: String = "Power Strike",
    val skillCooldownFraction: Float = 0f,
    val skillEnergyCost: Float = 18f,
    val markers: List<ScreenMarker> = emptyList(),
    val damageMarkers: List<FloatingDamageMarker> = emptyList(),
    val cameraZoomNormalized: Float = 0.45f
)

sealed interface ActiveModal {
    data object None : ActiveModal
    data class NpcDialog(val npc: NpcDefinition) : ActiveModal
    data object Inventory : ActiveModal
    data object Stats : ActiveModal
    data object Customize : ActiveModal
    data object Settings : ActiveModal
    data object Oracle : ActiveModal
}
