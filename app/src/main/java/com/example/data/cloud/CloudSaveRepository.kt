package com.example.data.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.ActiveQuestState
import com.example.data.CharacterCustomization
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.HairStyle
import com.example.data.PlayerInventory
import com.example.data.PlayerStats
import com.example.data.local.LoadedSaveData
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudPlayerSave(
    val userId: String = "",
    val displayName: String = "Pirate Rookie",
    val level: Long = 1L,
    val xp: Long = 0L,
    val beli: Long = 2500L,
    val health: Double = 120.0,
    val energy: Double = 100.0,
    val statPoints: Long = 0L,
    val meleeStat: Long = 1L,
    val defenseStat: Long = 1L,
    val swordStat: Long = 1L,
    val fruitStat: Long = 1L,
    val ownedFruits: List<String> = emptyList(),
    val equippedFruitId: String? = null,
    val ownedSwords: List<String> = emptyList(),
    val equippedSwordId: String? = null,
    val ownedStyles: List<String> = listOf("style_brawler"),
    val equippedStyleId: String = "style_brawler",
    val ownedBoats: List<String> = emptyList(),
    val activeBoatId: String? = null,
    val activeQuestId: String? = null,
    val activeQuestProgress: Long = 0L,
    val posX: Double = 0.0,
    val posY: Double = 3.6,
    val posZ: Double = 3.5,
    val yawDeg: Double = 180.0,
    val skinColorArgb: Long = 0xFFF3C6A5.toInt().toLong(),
    val hairStyleName: String = HairStyle.STRAW_HAT.name,
    val hairColorArgb: Long = 0xFF1F2430.toInt().toLong(),
    val coatColorArgb: Long = 0xFFD9383A.toInt().toLong(),
    val pantsColorArgb: Long = 0xFF284B70.toInt().toLong(),
    val graphicsQualityName: String = GraphicsQuality.HIGH.name,
    val cameraSensitivity: Double = 1.0,
    val invertY: Boolean = false,
    val showFps: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudSaveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud saves.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    fun observePlayerSave(userId: String): Flow<CloudPlayerSave?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("players").document(uid)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CloudPlayerSave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun loadOrCreateSave(
        userId: String,
        displayName: String,
        localSeed: LoadedSaveData? = null
    ): Result<LoadedSaveData> {
        val path = "players/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("players").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val cloud = snap.toObject(CloudPlayerSave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: CloudPlayerSave(userId = uid, displayName = safeDisplayName(displayName))
                Result.success(cloudToDomain(cloud))
            } else {
                val safeName = safeDisplayName(displayName)
                val seed = localSeed ?: LoadedSaveData(
                    stats = PlayerStats(),
                    inventory = PlayerInventory(),
                    customization = CharacterCustomization(),
                    settings = GameSettings(),
                    activeQuest = null,
                    posX = 0f,
                    posY = 3.6f,
                    posZ = 3.5f,
                    yawDeg = 180f
                )
                val payload = buildCreatePayload(
                    uid = uid,
                    displayName = safeName,
                    stats = seed.stats,
                    inventory = seed.inventory,
                    customization = seed.customization,
                    settings = seed.settings,
                    activeQuest = seed.activeQuest,
                    posX = seed.posX,
                    posY = seed.posY,
                    posZ = seed.posZ,
                    yawDeg = seed.yawDeg
                )
                docRef.set(payload).await()
                Result.success(seed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveCloudState(
        userId: String,
        displayName: String,
        stats: PlayerStats,
        inventory: PlayerInventory,
        customization: CharacterCustomization,
        settings: GameSettings,
        activeQuest: ActiveQuestState?,
        posX: Float,
        posY: Float,
        posZ: Float,
        yawDeg: Float
    ): Result<Unit> {
        val path = "players/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("players").document(uid)
            val updateMap = buildUpdatePayload(
                displayName = safeDisplayName(displayName),
                stats = stats,
                inventory = inventory,
                customization = customization,
                settings = settings,
                activeQuest = activeQuest,
                posX = posX,
                posY = posY,
                posZ = posZ,
                yawDeg = yawDeg
            )
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetCloudState(userId: String, displayName: String): Result<LoadedSaveData> {
        val freshStats = PlayerStats()
        val freshInv = PlayerInventory()
        val freshCust = CharacterCustomization()
        val freshSettings = GameSettings()
        val result = saveCloudState(
            userId = userId,
            displayName = displayName,
            stats = freshStats,
            inventory = freshInv,
            customization = freshCust,
            settings = freshSettings,
            activeQuest = null,
            posX = 0f,
            posY = 3.6f,
            posZ = 3.5f,
            yawDeg = 180f
        )
        return result.map {
            LoadedSaveData(
                stats = freshStats,
                inventory = freshInv,
                customization = freshCust,
                settings = freshSettings,
                activeQuest = null,
                posX = 0f,
                posY = 3.6f,
                posZ = 3.5f,
                yawDeg = 180f
            )
        }
    }

    private fun safeDisplayName(raw: String): String =
        raw.trim().ifEmpty { "Pirate Rookie" }.take(40)

    private fun buildCreatePayload(
        uid: String,
        displayName: String,
        stats: PlayerStats,
        inventory: PlayerInventory,
        customization: CharacterCustomization,
        settings: GameSettings,
        activeQuest: ActiveQuestState?,
        posX: Float,
        posY: Float,
        posZ: Float,
        yawDeg: Float
    ): Map<String, Any> {
        val base = mutableMapOf<String, Any?>(
            "userId" to uid,
            "displayName" to displayName,
            "level" to stats.level.coerceIn(1, 5000).toLong(),
            "xp" to stats.xp.coerceAtLeast(0).toLong(),
            "beli" to stats.beli.coerceAtLeast(0).toLong(),
            "health" to stats.health.coerceAtLeast(0f).toDouble(),
            "energy" to stats.energy.coerceAtLeast(0f).toDouble(),
            "statPoints" to stats.statPoints.coerceAtLeast(0).toLong(),
            "meleeStat" to stats.meleeStat.coerceAtLeast(1).toLong(),
            "defenseStat" to stats.defenseStat.coerceAtLeast(1).toLong(),
            "swordStat" to stats.swordStat.coerceAtLeast(1).toLong(),
            "fruitStat" to stats.fruitStat.coerceAtLeast(1).toLong(),
            "ownedFruits" to inventory.ownedFruitIds.take(20),
            "equippedFruitId" to inventory.equippedFruitId?.take(64),
            "ownedSwords" to inventory.ownedSwordIds.take(20),
            "equippedSwordId" to inventory.equippedSwordId?.take(64),
            "ownedStyles" to inventory.ownedStyleIds.ifEmpty { setOf("style_brawler") }.take(20),
            "equippedStyleId" to inventory.equippedStyleId.ifBlank { "style_brawler" }.take(64),
            "ownedBoats" to inventory.ownedBoatIds.take(20),
            "activeBoatId" to inventory.activeBoatId?.take(64),
            "activeQuestId" to activeQuest?.questId?.take(64),
            "activeQuestProgress" to (activeQuest?.progress ?: 0).coerceAtLeast(0).toLong(),
            "posX" to posX.coerceIn(-490f, 490f).toDouble(),
            "posY" to posY.coerceIn(-45f, 195f).toDouble(),
            "posZ" to posZ.coerceIn(-490f, 490f).toDouble(),
            "yawDeg" to (yawDeg % 360f).toDouble(),
            "skinColorArgb" to customization.skinColorArgb.toLong(),
            "hairStyleName" to customization.hairStyle.name.take(32),
            "hairColorArgb" to customization.hairColorArgb.toLong(),
            "coatColorArgb" to customization.coatColorArgb.toLong(),
            "pantsColorArgb" to customization.pantsColorArgb.toLong(),
            "graphicsQualityName" to settings.graphicsQuality.name,
            "cameraSensitivity" to settings.cameraSensitivity.coerceIn(0.2f, 3.0f).toDouble(),
            "invertY" to settings.invertY,
            "showFps" to settings.showFps,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }

    private fun buildUpdatePayload(
        displayName: String,
        stats: PlayerStats,
        inventory: PlayerInventory,
        customization: CharacterCustomization,
        settings: GameSettings,
        activeQuest: ActiveQuestState?,
        posX: Float,
        posY: Float,
        posZ: Float,
        yawDeg: Float
    ): Map<String, Any> {
        return mapOf(
            "displayName" to displayName,
            "level" to stats.level.coerceIn(1, 5000).toLong(),
            "xp" to stats.xp.coerceAtLeast(0).toLong(),
            "beli" to stats.beli.coerceAtLeast(0).toLong(),
            "health" to stats.health.coerceAtLeast(0f).toDouble(),
            "energy" to stats.energy.coerceAtLeast(0f).toDouble(),
            "statPoints" to stats.statPoints.coerceAtLeast(0).toLong(),
            "meleeStat" to stats.meleeStat.coerceAtLeast(1).toLong(),
            "defenseStat" to stats.defenseStat.coerceAtLeast(1).toLong(),
            "swordStat" to stats.swordStat.coerceAtLeast(1).toLong(),
            "fruitStat" to stats.fruitStat.coerceAtLeast(1).toLong(),
            "ownedFruits" to inventory.ownedFruitIds.take(20),
            "equippedFruitId" to (inventory.equippedFruitId?.take(64) ?: FieldValue.delete()),
            "ownedSwords" to inventory.ownedSwordIds.take(20),
            "equippedSwordId" to (inventory.equippedSwordId?.take(64) ?: FieldValue.delete()),
            "ownedStyles" to inventory.ownedStyleIds.ifEmpty { setOf("style_brawler") }.take(20),
            "equippedStyleId" to inventory.equippedStyleId.ifBlank { "style_brawler" }.take(64),
            "ownedBoats" to inventory.ownedBoatIds.take(20),
            "activeBoatId" to (inventory.activeBoatId?.take(64) ?: FieldValue.delete()),
            "activeQuestId" to (activeQuest?.questId?.take(64) ?: FieldValue.delete()),
            "activeQuestProgress" to (activeQuest?.progress ?: 0).coerceAtLeast(0).toLong(),
            "posX" to posX.coerceIn(-490f, 490f).toDouble(),
            "posY" to posY.coerceIn(-45f, 195f).toDouble(),
            "posZ" to posZ.coerceIn(-490f, 490f).toDouble(),
            "yawDeg" to (yawDeg % 360f).toDouble(),
            "skinColorArgb" to customization.skinColorArgb.toLong(),
            "hairStyleName" to customization.hairStyle.name.take(32),
            "hairColorArgb" to customization.hairColorArgb.toLong(),
            "coatColorArgb" to customization.coatColorArgb.toLong(),
            "pantsColorArgb" to customization.pantsColorArgb.toLong(),
            "graphicsQualityName" to settings.graphicsQuality.name,
            "cameraSensitivity" to settings.cameraSensitivity.coerceIn(0.2f, 3.0f).toDouble(),
            "invertY" to settings.invertY,
            "showFps" to settings.showFps,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun cloudToDomain(c: CloudPlayerSave): LoadedSaveData {
        val lv = c.level.toInt().coerceAtLeast(1)
        val defStat = c.defenseStat.toInt().coerceAtLeast(1)
        val fruitStat = c.fruitStat.toInt().coerceAtLeast(1)
        val maxHp = PlayerStats.computeMaxHealth(lv, defStat)
        val maxEn = PlayerStats.computeMaxEnergy(lv, fruitStat)
        val xpToNext = PlayerStats.xpRequiredForLevel(lv)

        val stats = PlayerStats(
            level = lv,
            xp = c.xp.toInt().coerceAtLeast(0),
            xpToNext = xpToNext,
            beli = c.beli.toInt().coerceAtLeast(0),
            health = c.health.toFloat().coerceIn(1f, maxHp),
            maxHealth = maxHp,
            energy = c.energy.toFloat().coerceIn(0f, maxEn),
            maxEnergy = maxEn,
            statPoints = c.statPoints.toInt().coerceAtLeast(0),
            meleeStat = c.meleeStat.toInt().coerceAtLeast(1),
            defenseStat = defStat,
            swordStat = c.swordStat.toInt().coerceAtLeast(1),
            fruitStat = fruitStat
        )
        val styles = c.ownedStyles.toSet().ifEmpty { setOf("style_brawler") }
        val inventory = PlayerInventory(
            ownedFruitIds = c.ownedFruits.toSet(),
            equippedFruitId = c.equippedFruitId,
            ownedSwordIds = c.ownedSwords.toSet(),
            equippedSwordId = c.equippedSwordId,
            ownedStyleIds = styles,
            equippedStyleId = c.equippedStyleId.ifBlank { "style_brawler" },
            ownedBoatIds = c.ownedBoats.toSet(),
            activeBoatId = c.activeBoatId
        )
        val customization = CharacterCustomization(
            skinColorArgb = c.skinColorArgb.toInt(),
            hairStyle = HairStyle.entries.firstOrNull { it.name == c.hairStyleName } ?: HairStyle.STRAW_HAT,
            hairColorArgb = c.hairColorArgb.toInt(),
            coatColorArgb = c.coatColorArgb.toInt(),
            pantsColorArgb = c.pantsColorArgb.toInt()
        )
        val settings = GameSettings(
            graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == c.graphicsQualityName } ?: GraphicsQuality.HIGH,
            cameraSensitivity = c.cameraSensitivity.toFloat().coerceIn(0.4f, 2.2f),
            invertY = c.invertY,
            showFps = c.showFps
        )
        val quest = c.activeQuestId?.takeIf { it.isNotBlank() }?.let { qid ->
            ActiveQuestState(questId = qid, progress = c.activeQuestProgress.toInt().coerceAtLeast(0))
        }
        return LoadedSaveData(
            stats = stats,
            inventory = inventory,
            customization = customization,
            settings = settings,
            activeQuest = quest,
            posX = c.posX.toFloat(),
            posY = c.posY.toFloat(),
            posZ = c.posZ.toFloat(),
            yawDeg = c.yawDeg.toFloat()
        )
    }
}
