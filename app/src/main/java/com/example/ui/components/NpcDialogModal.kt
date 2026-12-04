package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActiveQuestState
import com.example.data.BoatItem
import com.example.data.FightingStyleItem
import com.example.data.FruitItem
import com.example.data.GameCatalog
import com.example.data.GameHudSnapshot
import com.example.data.NpcDefinition
import com.example.data.NpcType
import com.example.data.SwordItem
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.OceanElevated
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.PirateGold
import com.example.ui.theme.TropicalCyan

@Composable
fun NpcDialogModal(
    npc: NpcDefinition,
    snapshot: GameHudSnapshot,
    onDismiss: () -> Unit,
    onAcceptQuest: (com.example.data.QuestDefinition) -> Unit,
    onAbandonQuest: () -> Unit,
    onClaimQuest: () -> Unit,
    onBuyOrEquipFruit: (FruitItem) -> Unit,
    onBuyOrEquipSword: (SwordItem) -> Unit,
    onBuyOrEquipStyle: (FightingStyleItem) -> Unit,
    onBuyOrSpawnBoat: (BoatItem) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = OceanSurface,
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .widthIn(max = 660.dp)
                .border(1.5.dp, Color(npc.accentColorArgb).copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .testTag("npc_dialog_modal")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(npc.coatColorArgb))
                                .border(2.dp, Color(npc.accentColorArgb), CircleShape)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = npc.name, tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = npc.name, style = MaterialTheme.typography.titleLarge, color = ParchmentCream)
                            Text(text = npc.roleTitle, style = MaterialTheme.typography.labelMedium, color = Color(npc.accentColorArgb))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(OceanAbyss)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "$ ${formatBeli(snapshot.stats.beli)} Beli",
                                style = MaterialTheme.typography.labelMedium,
                                color = PirateGold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_npc_dialog")) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = ParchmentCream)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "\"${npc.greeting}\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFCBD5E1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OceanAbyss.copy(alpha = 0.7f))
                        .padding(12.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Role-specific interactive content
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(220.dp)
                ) {
                    when (npc.type) {
                        NpcType.QUEST_GIVER -> {
                            items(GameCatalog.quests) { quest ->
                                val active = snapshot.activeQuest
                                val isThisActive = active?.questId == quest.id
                                val isCompleted = isThisActive && active!!.progress >= quest.targetCount
                                val meetsLevel = snapshot.stats.level >= quest.minLevel
                                DialogItemCard(
                                    title = quest.title,
                                    subtitle = "Min Lv.${quest.minLevel} • Reward: +${quest.rewardXp} XP, +${quest.rewardBeli} Beli",
                                    description = quest.description,
                                    accentColor = PirateGold
                                ) {
                                    when {
                                        isCompleted -> Button(
                                            onClick = onClaimQuest,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldHealth, contentColor = OceanAbyss),
                                            modifier = Modifier.testTag("claim_quest_${quest.id}")
                                        ) { Text("Claim") }
                                        isThisActive -> OutlinedButton(
                                            onClick = onAbandonQuest,
                                            modifier = Modifier.testTag("abandon_quest_${quest.id}")
                                        ) { Text("${active!!.progress}/${quest.targetCount} • Cancel", color = CoralCrimson) }
                                        else -> Button(
                                            onClick = { onAcceptQuest(quest) },
                                            enabled = meetsLevel && active == null,
                                            colors = ButtonDefaults.buttonColors(containerColor = PirateGold, contentColor = OceanAbyss),
                                            modifier = Modifier.testTag("accept_quest_${quest.id}")
                                        ) { Text(if (!meetsLevel) "Lv.${quest.minLevel}" else if (active != null) "Busy" else "Accept") }
                                    }
                                }
                            }
                        }

                        NpcType.FRUIT_DEALER -> {
                            items(GameCatalog.fruits) { fruit ->
                                val owned = snapshot.inventory.ownedFruitIds.contains(fruit.id)
                                val equipped = snapshot.inventory.equippedFruitId == fruit.id
                                DialogItemCard(
                                    title = fruit.name,
                                    subtitle = "Skill: ${fruit.skillName} • Power ${fruit.basePower} • ${fruit.energyCost.toInt()} EN",
                                    description = fruit.description,
                                    accentColor = Color(fruit.elementColorArgb)
                                ) {
                                    ShopActionButton(
                                        owned = owned,
                                        equipped = equipped,
                                        priceBeli = fruit.priceBeli,
                                        canAfford = snapshot.stats.beli >= fruit.priceBeli,
                                        ownedActionLabel = if (equipped) "Unequip" else "Equip",
                                        tag = "buy_fruit_${fruit.id}",
                                        onClick = { onBuyOrEquipFruit(fruit) }
                                    )
                                }
                            }
                        }

                        NpcType.SWORD_DEALER -> {
                            items(GameCatalog.swords) { sword ->
                                val owned = snapshot.inventory.ownedSwordIds.contains(sword.id)
                                val equipped = snapshot.inventory.equippedSwordId == sword.id
                                DialogItemCard(
                                    title = sword.name,
                                    subtitle = "+${sword.bonusDamage} Sword DMG • +${sword.rangeBonus}m Reach",
                                    description = sword.description,
                                    accentColor = Color(sword.bladeColorArgb)
                                ) {
                                    ShopActionButton(
                                        owned = owned,
                                        equipped = equipped,
                                        priceBeli = sword.priceBeli,
                                        canAfford = snapshot.stats.beli >= sword.priceBeli,
                                        ownedActionLabel = if (equipped) "Sheathe" else "Equip",
                                        tag = "buy_sword_${sword.id}",
                                        onClick = { onBuyOrEquipSword(sword) }
                                    )
                                }
                            }
                        }

                        NpcType.FIGHTING_TEACHER -> {
                            items(GameCatalog.fightingStyles) { style ->
                                val owned = snapshot.inventory.ownedStyleIds.contains(style.id)
                                val equipped = snapshot.inventory.equippedStyleId == style.id
                                DialogItemCard(
                                    title = style.name,
                                    subtitle = "${style.damageMultiplier}x DMG • ${style.speedMultiplier}x Attack Speed",
                                    description = style.description,
                                    accentColor = Color(style.auraColorArgb)
                                ) {
                                    ShopActionButton(
                                        owned = owned,
                                        equipped = equipped,
                                        priceBeli = style.priceBeli,
                                        canAfford = snapshot.stats.beli >= style.priceBeli,
                                        ownedActionLabel = if (equipped) "Active" else "Equip",
                                        tag = "buy_style_${style.id}",
                                        onClick = { onBuyOrEquipStyle(style) }
                                    )
                                }
                            }
                        }

                        NpcType.BOAT_DEALER -> {
                            items(GameCatalog.boats) { boat ->
                                val owned = snapshot.inventory.ownedBoatIds.contains(boat.id)
                                val active = snapshot.inventory.activeBoatId == boat.id
                                DialogItemCard(
                                    title = boat.name,
                                    subtitle = "Top Speed: ${boat.speed.toInt()} knots",
                                    description = boat.description,
                                    accentColor = TropicalCyan
                                ) {
                                    ShopActionButton(
                                        owned = owned,
                                        equipped = active,
                                        priceBeli = boat.priceBeli,
                                        canAfford = snapshot.stats.beli >= boat.priceBeli,
                                        ownedActionLabel = "Spawn at Dock",
                                        tag = "buy_boat_${boat.id}",
                                        onClick = { onBuyOrSpawnBoat(boat) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogItemCard(
    title: String,
    subtitle: String,
    description: String,
    accentColor: Color,
    action: @Composable () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(OceanElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = ParchmentCream)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = accentColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
        }
        action()
    }
}

@Composable
private fun ShopActionButton(
    owned: Boolean,
    equipped: Boolean,
    priceBeli: Int,
    canAfford: Boolean,
    ownedActionLabel: String,
    tag: String,
    onClick: () -> Unit
) {
    if (owned) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (equipped) EmeraldHealth else TropicalCyan,
                contentColor = OceanAbyss
            ),
            modifier = Modifier.testTag(tag)
        ) {
            Text(ownedActionLabel)
        }
    } else {
        Button(
            onClick = onClick,
            enabled = canAfford,
            colors = ButtonDefaults.buttonColors(
                containerColor = PirateGold,
                contentColor = OceanAbyss
            ),
            modifier = Modifier.testTag(tag)
        ) {
            Text("$ ${formatBeli(priceBeli)}")
        }
    }
}
