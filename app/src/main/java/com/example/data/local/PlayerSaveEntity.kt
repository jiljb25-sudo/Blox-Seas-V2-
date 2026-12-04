package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_save")
data class PlayerSaveEntity(
    @PrimaryKey val userId: String = "default",
    val level: Int = 1,
    val xp: Int = 0,
    val beli: Int = 2500,
    val health: Float = 120f,
    val energy: Float = 100f,
    val statPoints: Int = 0,
    val meleeStat: Int = 1,
    val defenseStat: Int = 1,
    val swordStat: Int = 1,
    val fruitStat: Int = 1,
    val ownedFruitsCsv: String = "",
    val equippedFruitId: String? = null,
    val ownedSwordsCsv: String = "",
    val equippedSwordId: String? = null,
    val ownedStylesCsv: String = "style_brawler",
    val equippedStyleId: String = "style_brawler",
    val ownedBoatsCsv: String = "",
    val activeBoatId: String? = null,
    val activeQuestId: String? = null,
    val activeQuestProgress: Int = 0,
    val posX: Float = 0f,
    val posY: Float = 3.6f,
    val posZ: Float = 3.5f,
    val yawDeg: Float = 180f,
    val skinColorArgb: Int = 0xFFF3C6A5.toInt(),
    val hairStyleName: String = "STRAW_HAT",
    val hairColorArgb: Int = 0xFF1F2430.toInt(),
    val coatColorArgb: Int = 0xFFD9383A.toInt(),
    val pantsColorArgb: Int = 0xFF284B70.toInt(),
    val graphicsQualityName: String = "HIGH",
    val cameraSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val showFps: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
