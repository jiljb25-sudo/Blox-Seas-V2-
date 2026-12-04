package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveModal
import com.example.data.ActiveQuestState
import com.example.data.BoatItem
import com.example.data.CharacterCustomization
import com.example.data.EnemyArchetype
import com.example.data.FightingStyleItem
import com.example.data.FruitItem
import com.example.data.GameCatalog
import com.example.data.GameHudSnapshot
import com.example.data.GameSettings
import com.example.data.NpcDefinition
import com.example.data.PlayerStats
import com.example.data.QuestDefinition
import com.example.data.SwordItem
import com.example.data.cloud.CloudSaveRepository
import com.example.data.local.GameSaveRepository
import com.example.engine.GameWorldListener
import com.example.engine.GameWorldState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min

data class BannerAlert(
    val id: Long,
    val message: String,
    val isLevelUp: Boolean
)

enum class StatKind {
    MELEE, DEFENSE, SWORD, FRUIT
}

class GameViewModel(
    private val cloudRepo: CloudSaveRepository,
    private val localRepo: GameSaveRepository,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel(), GameWorldListener {

    val worldState = GameWorldState()

    private val _hudSnapshot = MutableStateFlow(GameHudSnapshot())
    val hudSnapshot: StateFlow<GameHudSnapshot> = _hudSnapshot.asStateFlow()

    private val _activeModal = MutableStateFlow<ActiveModal>(ActiveModal.None)
    val activeModal: StateFlow<ActiveModal> = _activeModal.asStateFlow()

    private val _bannerAlert = MutableStateFlow<BannerAlert?>(null)
    val bannerAlert: StateFlow<BannerAlert?> = _bannerAlert.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow("Cloud Sync Active")
    val cloudSyncStatus: StateFlow<String> = _cloudSyncStatus.asStateFlow()

    private var bannerCounter = 1L

    init {
        worldState.listener = this
        viewModelScope.launch {
            val localSeed = localRepo.loadOrCreate(currentUserId)
            val cloudResult = cloudRepo.loadOrCreateSave(
                userId = currentUserId,
                displayName = displayName,
                localSeed = localSeed
            )
            val loaded = cloudResult.getOrElse { err ->
                Log.w("GameVM", "Falling back to local cache: ${err.message}")
                _cloudSyncStatus.value = "Offline Cache (Auto-Sync Pending)"
                localSeed
            }
            if (cloudResult.isSuccess) {
                _cloudSyncStatus.value = "Synced to Cloud ($displayName)"
                localRepo.saveState(
                    userId = currentUserId,
                    stats = loaded.stats,
                    inventory = loaded.inventory,
                    customization = loaded.customization,
                    settings = loaded.settings,
                    activeQuest = loaded.activeQuest,
                    posX = loaded.posX,
                    posY = loaded.posY,
                    posZ = loaded.posZ,
                    yawDeg = loaded.yawDeg
                )
            }

            worldState.applyLoadedState(
                loadedStats = loaded.stats,
                loadedInv = loaded.inventory,
                loadedCust = loaded.customization,
                loadedSettings = loaded.settings,
                loadedQuest = loaded.activeQuest,
                x = loaded.posX,
                y = loaded.posY,
                z = loaded.posZ,
                yaw = loaded.yawDeg
            )
            _hudSnapshot.value = GameHudSnapshot(
                stats = loaded.stats,
                inventory = loaded.inventory,
                customization = loaded.customization,
                settings = loaded.settings,
                activeQuest = loaded.activeQuest
            )
            _isLoaded.value = true

            // Periodic auto-save every 15 seconds
            while (isActive) {
                delay(15_000L)
                persistCurrentState()
            }
        }
    }

    override fun onSnapshotUpdated(snapshot: GameHudSnapshot) {
        _hudSnapshot.value = snapshot
    }

    override fun onPlayerStatsMutated(stats: PlayerStats) {
        // Periodic and event-driven persistence keep saves synced cleanly
    }

    override fun onBannerMessage(message: String, isLevelUp: Boolean) {
        showBanner(message, isLevelUp)
    }

    override fun onEnemyDefeated(archetype: EnemyArchetype) {
        viewModelScope.launch {
            grantRewards(archetype.xpReward, archetype.beliReward)
            val currentQuest = worldState.activeQuest
            if (currentQuest != null) {
                val questDef = GameCatalog.questById(currentQuest.questId)
                if (questDef != null && questDef.targetArchetype == archetype && currentQuest.progress < questDef.targetCount) {
                    val nextProg = currentQuest.progress + 1
                    val updated = currentQuest.copy(progress = nextProg)
                    worldState.updateQuest(updated)
                    if (nextProg >= questDef.targetCount) {
                        showBanner("Quest Ready! Return to Commander Marco to claim rewards!", isLevelUp = false)
                    }
                }
            }
            persistCurrentState()
        }
    }

    private fun grantRewards(xpGain: Int, beliGain: Int) {
        var s = worldState.stats
        var newXp = s.xp + xpGain
        var newLevel = s.level
        var newStatPts = s.statPoints
        var xpReq = PlayerStats.xpRequiredForLevel(newLevel)
        var leveledUp = false

        while (newXp >= xpReq) {
            newXp -= xpReq
            newLevel++
            newStatPts += 3
            xpReq = PlayerStats.xpRequiredForLevel(newLevel)
            leveledUp = true
        }

        val maxHp = PlayerStats.computeMaxHealth(newLevel, s.defenseStat)
        val maxEn = PlayerStats.computeMaxEnergy(newLevel, s.fruitStat)
        s = s.copy(
            level = newLevel,
            xp = newXp,
            xpToNext = xpReq,
            beli = s.beli + beliGain,
            statPoints = newStatPts,
            maxHealth = maxHp,
            health = if (leveledUp) maxHp else min(maxHp, s.health),
            maxEnergy = maxEn,
            energy = if (leveledUp) maxEn else min(maxEn, s.energy)
        )
        worldState.updateStats(s)
        if (leveledUp) {
            showBanner("LEVEL UP! You reached Level $newLevel (+3 Stat Points)!", isLevelUp = true)
        }
    }

    fun openModal(modal: ActiveModal) {
        _activeModal.value = modal
    }

    fun closeModal() {
        _activeModal.value = ActiveModal.None
    }

    fun interactNearby() {
        val npc = worldState.getNearbyNpc()
        if (npc != null) {
            _activeModal.value = ActiveModal.NpcDialog(npc)
            return
        }
        if (worldState.toggleBoardBoat()) {
            val msg = if (worldState.isSailing) "Set sail! Use joystick/WASD to steer." else "Disembarked safely."
            showBanner(msg, false)
        }
    }

    fun acceptQuest(quest: QuestDefinition) {
        if (worldState.stats.level < quest.minLevel) {
            showBanner("Requires Level ${quest.minLevel}!", false)
            return
        }
        worldState.updateQuest(ActiveQuestState(quest.id, 0))
        showBanner("Quest Accepted: ${quest.title}", false)
        saveAsync()
    }

    fun abandonQuest() {
        worldState.updateQuest(null)
        showBanner("Quest abandoned.", false)
        saveAsync()
    }

    fun claimQuestReward() {
        val active = worldState.activeQuest ?: return
        val def = GameCatalog.questById(active.questId) ?: return
        if (active.progress < def.targetCount) return
        worldState.updateQuest(null)
        grantRewards(def.rewardXp, def.rewardBeli)
        showBanner("Quest Completed! +${def.rewardXp} XP, +${def.rewardBeli} Beli!", isLevelUp = true)
        saveAsync()
    }

    fun buyOrEquipFruit(fruit: FruitItem) {
        val inv = worldState.inventory
        if (inv.ownedFruitIds.contains(fruit.id)) {
            val next = inv.copy(equippedFruitId = if (inv.equippedFruitId == fruit.id) null else fruit.id)
            worldState.updateInventory(next)
            showBanner(
                if (next.equippedFruitId != null) "Equipped ${fruit.name}!" else "Unequipped ${fruit.name}.",
                false
            )
            saveAsync()
        } else {
            val s = worldState.stats
            if (s.beli < fruit.priceBeli) {
                showBanner("Need ${fruit.priceBeli - s.beli} more Beli!", false)
                return
            }
            worldState.updateStats(s.copy(beli = s.beli - fruit.priceBeli))
            worldState.updateInventory(
                inv.copy(
                    ownedFruitIds = inv.ownedFruitIds + fruit.id,
                    equippedFruitId = fruit.id
                )
            )
            showBanner("Obtained & Equipped ${fruit.name}!", true)
            saveAsync()
        }
    }

    fun buyOrEquipSword(sword: SwordItem) {
        val inv = worldState.inventory
        if (inv.ownedSwordIds.contains(sword.id)) {
            val next = inv.copy(equippedSwordId = if (inv.equippedSwordId == sword.id) null else sword.id)
            worldState.updateInventory(next)
            showBanner(
                if (next.equippedSwordId != null) "Equipped ${sword.name}!" else "Sheathed ${sword.name}.",
                false
            )
            saveAsync()
        } else {
            val s = worldState.stats
            if (s.beli < sword.priceBeli) {
                showBanner("Need ${sword.priceBeli - s.beli} more Beli!", false)
                return
            }
            worldState.updateStats(s.copy(beli = s.beli - sword.priceBeli))
            worldState.updateInventory(
                inv.copy(
                    ownedSwordIds = inv.ownedSwordIds + sword.id,
                    equippedSwordId = sword.id
                )
            )
            showBanner("Purchased & Equipped ${sword.name}!", true)
            saveAsync()
        }
    }

    fun buyOrEquipStyle(style: FightingStyleItem) {
        val inv = worldState.inventory
        if (inv.ownedStyleIds.contains(style.id)) {
            worldState.updateInventory(inv.copy(equippedStyleId = style.id))
            showBanner("Switched to ${style.name}!", false)
            saveAsync()
        } else {
            val s = worldState.stats
            if (s.beli < style.priceBeli) {
                showBanner("Need ${style.priceBeli - s.beli} more Beli!", false)
                return
            }
            worldState.updateStats(s.copy(beli = s.beli - style.priceBeli))
            worldState.updateInventory(
                inv.copy(
                    ownedStyleIds = inv.ownedStyleIds + style.id,
                    equippedStyleId = style.id
                )
            )
            showBanner("Mastered ${style.name}!", true)
            saveAsync()
        }
    }

    fun buyOrSpawnBoat(boat: BoatItem) {
        val inv = worldState.inventory
        if (inv.ownedBoatIds.contains(boat.id)) {
            worldState.spawnActiveBoatAtDock(boat.id)
            showBanner("${boat.name} launched at the Wooden Dock!", false)
            saveAsync()
        } else {
            val s = worldState.stats
            if (s.beli < boat.priceBeli) {
                showBanner("Need ${boat.priceBeli - s.beli} more Beli!", false)
                return
            }
            worldState.updateStats(s.copy(beli = s.beli - boat.priceBeli))
            worldState.updateInventory(inv.copy(ownedBoatIds = inv.ownedBoatIds + boat.id, activeBoatId = boat.id))
            worldState.spawnActiveBoatAtDock(boat.id)
            showBanner("Purchased & Launched ${boat.name}!", true)
            saveAsync()
        }
    }

    fun allocateStat(kind: StatKind, amount: Int) {
        val s = worldState.stats
        val spend = amount.coerceAtMost(s.statPoints)
        if (spend <= 0) return

        val next = when (kind) {
            StatKind.MELEE -> s.copy(statPoints = s.statPoints - spend, meleeStat = s.meleeStat + spend)
            StatKind.DEFENSE -> {
                val newDef = s.defenseStat + spend
                val newMaxHp = PlayerStats.computeMaxHealth(s.level, newDef)
                val hpDiff = newMaxHp - s.maxHealth
                s.copy(
                    statPoints = s.statPoints - spend,
                    defenseStat = newDef,
                    maxHealth = newMaxHp,
                    health = min(newMaxHp, s.health + hpDiff)
                )
            }
            StatKind.SWORD -> s.copy(statPoints = s.statPoints - spend, swordStat = s.swordStat + spend)
            StatKind.FRUIT -> {
                val newFruit = s.fruitStat + spend
                val newMaxEn = PlayerStats.computeMaxEnergy(s.level, newFruit)
                val enDiff = newMaxEn - s.maxEnergy
                s.copy(
                    statPoints = s.statPoints - spend,
                    fruitStat = newFruit,
                    maxEnergy = newMaxEn,
                    energy = min(newMaxEn, s.energy + enDiff)
                )
            }
        }
        worldState.updateStats(next)
        saveAsync()
    }

    fun updateCustomization(newCust: CharacterCustomization) {
        worldState.updateCustomization(newCust)
        saveAsync()
    }

    fun updateSettings(newSettings: GameSettings) {
        worldState.updateSettings(newSettings)
        saveAsync()
    }

    fun unstuckPlayer() {
        worldState.unstuckToSpawn()
        closeModal()
        showBanner("Returned to Central Spawn Plaza.", false)
    }

    fun saveGameNow() {
        viewModelScope.launch {
            val ok = persistCurrentState()
            showBanner(
                if (ok) "Progress saved to Cloud & Device!" else "Saved locally (cloud sync pending).",
                false
            )
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            localRepo.resetSave(currentUserId)
            val fresh = cloudRepo.resetCloudState(currentUserId, displayName).getOrElse {
                localRepo.loadOrCreate(currentUserId)
            }
            worldState.applyLoadedState(
                loadedStats = fresh.stats,
                loadedInv = fresh.inventory,
                loadedCust = fresh.customization,
                loadedSettings = fresh.settings,
                loadedQuest = fresh.activeQuest,
                x = fresh.posX,
                y = fresh.posY,
                z = fresh.posZ,
                yaw = fresh.yawDeg
            )
            closeModal()
            showBanner("Started a fresh pirate adventure!", false)
        }
    }

    fun onAppBackgrounded() {
        saveAsync()
    }

    private fun saveAsync() {
        viewModelScope.launch {
            persistCurrentState()
        }
    }

    private suspend fun persistCurrentState(): Boolean {
        if (!_isLoaded.value) return false
        return try {
            localRepo.saveState(
                userId = currentUserId,
                stats = worldState.stats,
                inventory = worldState.inventory,
                customization = worldState.customization,
                settings = worldState.settings,
                activeQuest = worldState.activeQuest,
                posX = worldState.playerX,
                posY = worldState.playerY,
                posZ = worldState.playerZ,
                yawDeg = worldState.playerYawDeg
            )
            val res = cloudRepo.saveCloudState(
                userId = currentUserId,
                displayName = displayName,
                stats = worldState.stats,
                inventory = worldState.inventory,
                customization = worldState.customization,
                settings = worldState.settings,
                activeQuest = worldState.activeQuest,
                posX = worldState.playerX,
                posY = worldState.playerY,
                posZ = worldState.playerZ,
                yawDeg = worldState.playerYawDeg
            )
            if (res.isSuccess) {
                _cloudSyncStatus.value = "Synced to Cloud ($displayName)"
                true
            } else {
                _cloudSyncStatus.value = "Saved Locally (Cloud Retry Pending)"
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("GameVM", "Save error: ${e.message}")
            false
        }
    }

    private fun showBanner(message: String, isLevelUp: Boolean) {
        val id = bannerCounter++
        val alert = BannerAlert(id, message, isLevelUp)
        _bannerAlert.value = alert
        viewModelScope.launch {
            delay(if (isLevelUp) 3400L else 2400L)
            if (_bannerAlert.value?.id == id) {
                _bannerAlert.value = null
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        worldState.listener = null
    }
}
