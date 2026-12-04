package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BoatItem
import com.example.data.CharacterCustomization
import com.example.data.FightingStyleItem
import com.example.data.FruitItem
import com.example.data.GameCatalog
import com.example.data.GameHudSnapshot
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.HairStyle
import com.example.data.SwordItem
import com.example.ui.StatKind
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.OceanElevated
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.PirateGold
import com.example.ui.theme.SkyEnergy
import com.example.ui.theme.TropicalCyan
import com.example.ui.theme.XpViolet

@Composable
fun InventoryModal(
    snapshot: GameHudSnapshot,
    onDismiss: () -> Unit,
    onEquipFruit: (FruitItem) -> Unit,
    onEquipSword: (SwordItem) -> Unit,
    onEquipStyle: (FightingStyleItem) -> Unit,
    onSpawnBoat: (BoatItem) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Fruits", "Swords", "Styles", "Boats")

    ModalShell(title = "Pirate Inventory", subtitle = "$ ${formatBeli(snapshot.stats.beli)} Beli", onDismiss = onDismiss, tag = "inventory_modal") {
        TabRow(selectedTabIndex = tab, containerColor = OceanAbyss, contentColor = PirateGold) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(210.dp)) {
            when (tab) {
                0 -> {
                    val owned = GameCatalog.fruits.filter { snapshot.inventory.ownedFruitIds.contains(it.id) }
                    if (owned.isEmpty()) {
                        item { EmptyInventoryNotice("No Blox Fruits owned yet. Visit Zephyr the Mystic in Starter Village!") }
                    } else {
                        items(owned) { f ->
                            val eq = snapshot.inventory.equippedFruitId == f.id
                            InventoryRow(f.name, "Skill: ${f.skillName} (${f.basePower} DMG)", Color(f.elementColorArgb), if (eq) "Equipped" else "Equip", eq) { onEquipFruit(f) }
                        }
                    }
                }
                1 -> {
                    val owned = GameCatalog.swords.filter { snapshot.inventory.ownedSwordIds.contains(it.id) }
                    if (owned.isEmpty()) {
                        item { EmptyInventoryNotice("No Swords owned yet. Visit Master Kenji at the Sword Dojo!") }
                    } else {
                        items(owned) { s ->
                            val eq = snapshot.inventory.equippedSwordId == s.id
                            InventoryRow(s.name, "+${s.bonusDamage} Sword DMG • +${s.rangeBonus}m Reach", Color(s.bladeColorArgb), if (eq) "Equipped" else "Equip", eq) { onEquipSword(s) }
                        }
                    }
                }
                2 -> {
                    val owned = GameCatalog.fightingStyles.filter { snapshot.inventory.ownedStyleIds.contains(it.id) }
                    items(owned) { st ->
                        val eq = snapshot.inventory.equippedStyleId == st.id
                        InventoryRow(st.name, "${st.damageMultiplier}x DMG • ${st.speedMultiplier}x Speed", Color(st.auraColorArgb), if (eq) "Active" else "Equip", eq) { onEquipStyle(st) }
                    }
                }
                3 -> {
                    val owned = GameCatalog.boats.filter { snapshot.inventory.ownedBoatIds.contains(it.id) }
                    if (owned.isEmpty()) {
                        item { EmptyInventoryNotice("No Boats owned yet. Visit Shipwright Taro at the Wooden Docks!") }
                    } else {
                        items(owned) { b ->
                            val eq = snapshot.inventory.activeBoatId == b.id
                            InventoryRow(b.name, "Speed ${b.speed.toInt()} knots", TropicalCyan, "Launch at Dock", eq) { onSpawnBoat(b) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsModal(
    snapshot: GameHudSnapshot,
    onDismiss: () -> Unit,
    onAllocate: (StatKind, Int) -> Unit
) {
    val s = snapshot.stats
    ModalShell(
        title = "Character Stats",
        subtitle = "Available Points: ${s.statPoints}",
        onDismiss = onDismiss,
        tag = "stats_modal"
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).height(235.dp)
        ) {
            StatAllocRow("Melee", "Boosts punch & fighting style damage", s.meleeStat, CoralCrimson, s.statPoints, onAllocate = { onAllocate(StatKind.MELEE, it) })
            StatAllocRow("Defense", "Max HP: ${s.maxHealth.toInt()} & damage reduction", s.defenseStat, EmeraldHealth, s.statPoints, onAllocate = { onAllocate(StatKind.DEFENSE, it) })
            StatAllocRow("Sword", "Boosts equipped sword slash damage", s.swordStat, PirateGold, s.statPoints, onAllocate = { onAllocate(StatKind.SWORD, it) })
            StatAllocRow("Blox Fruit", "Boosts Fruit power & Max Energy (${s.maxEnergy.toInt()})", s.fruitStat, XpViolet, s.statPoints, onAllocate = { onAllocate(StatKind.FRUIT, it) })
        }
    }
}

@Composable
fun CustomizeModal(
    customization: CharacterCustomization,
    onDismiss: () -> Unit,
    onUpdate: (CharacterCustomization) -> Unit
) {
    ModalShell(title = "Customize Pirate", subtitle = "Instant 3D Character Update", onDismiss = onDismiss, tag = "customize_modal") {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).height(240.dp)
        ) {
            Text("Hat / Hair Style", style = MaterialTheme.typography.labelMedium, color = PirateGold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                HairStyle.entries.forEach { style ->
                    val selected = customization.hairStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) PirateGold else OceanElevated)
                            .border(1.dp, if (selected) Color.White else GlassBorder, RoundedCornerShape(10.dp))
                            .clickable { onUpdate(customization.copy(hairStyle = style)) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = style.label.split(" ").last(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) OceanAbyss else ParchmentCream,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            ColorSwatchRow(
                title = "Skin Tone",
                options = GameCatalog.skinToneOptions,
                selectedArgb = customization.skinColorArgb,
                onSelect = { onUpdate(customization.copy(skinColorArgb = it)) }
            )
            ColorSwatchRow(
                title = "Hair Color",
                options = GameCatalog.hairColorOptions,
                selectedArgb = customization.hairColorArgb,
                onSelect = { onUpdate(customization.copy(hairColorArgb = it)) }
            )
            ColorSwatchRow(
                title = "Pirate Coat",
                options = GameCatalog.coatColorOptions,
                selectedArgb = customization.coatColorArgb,
                onSelect = { onUpdate(customization.copy(coatColorArgb = it)) }
            )
        }
    }
}

@Composable
fun SettingsModal(
    settings: GameSettings,
    cloudSyncStatus: String,
    onDismiss: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit,
    onSaveNow: () -> Unit,
    onUnstuck: () -> Unit,
    onResetSave: () -> Unit,
    onSignOut: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    ModalShell(title = "Game Settings", subtitle = cloudSyncStatus, onDismiss = onDismiss, tag = "settings_modal") {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).height(245.dp)
        ) {
            Text("Graphics Quality", style = MaterialTheme.typography.labelMedium, color = PirateGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GraphicsQuality.entries.forEach { q ->
                    val selected = settings.graphicsQuality == q
                    OutlinedButton(
                        onClick = { onUpdateSettings(settings.copy(graphicsQuality = q)) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) TropicalCyan else OceanElevated,
                            contentColor = if (selected) OceanAbyss else ParchmentCream
                        )
                    ) {
                        Text(q.name, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Camera Sensitivity (${String.format("%.1fx", settings.cameraSensitivity)})", style = MaterialTheme.typography.bodyMedium, color = ParchmentCream, modifier = Modifier.weight(1f))
                Slider(
                    value = settings.cameraSensitivity,
                    onValueChange = { onUpdateSettings(settings.copy(cameraSensitivity = it)) },
                    valueRange = 0.4f..2.2f,
                    colors = SliderDefaults.colors(thumbColor = PirateGold, activeTrackColor = PirateGold),
                    modifier = Modifier.width(170.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Show FPS Counter", style = MaterialTheme.typography.bodyMedium, color = ParchmentCream)
                Switch(checked = settings.showFps, onCheckedChange = { onUpdateSettings(settings.copy(showFps = it)) })
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Invert Camera Y-Axis", style = MaterialTheme.typography.bodyMedium, color = ParchmentCream)
                Switch(checked = settings.invertY, onCheckedChange = { onUpdateSettings(settings.copy(invertY = it)) })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveNow,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldHealth, contentColor = OceanAbyss),
                    modifier = Modifier.weight(1f).testTag("save_now_button")
                ) { Text("Save Game") }

                Button(
                    onClick = onUnstuck,
                    colors = ButtonDefaults.buttonColors(containerColor = SkyEnergy, contentColor = OceanAbyss),
                    modifier = Modifier.weight(1f).testTag("unstuck_button")
                ) { Text("Return to Spawn") }
            }

            if (!confirmReset) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset Save Data", color = CoralCrimson)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.weight(1f).testTag("sign_out_button")
                    ) {
                        Text("Sign Out", color = PirateGold)
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onResetSave,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) { Text("Confirm Reset") }
                    OutlinedButton(onClick = { confirmReset = false }, modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = ParchmentCream)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalShell(
    title: String,
    subtitle: String,
    tag: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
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
                .fillMaxWidth(0.80f)
                .widthIn(max = 600.dp)
                .border(1.5.dp, GlassBorder, RoundedCornerShape(20.dp))
                .testTag(tag)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(text = title, style = MaterialTheme.typography.titleLarge, color = PirateGold)
                        Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = TropicalCyan)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ParchmentCream)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
private fun InventoryRow(
    name: String,
    info: String,
    accent: Color,
    btnText: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OceanElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = MaterialTheme.typography.titleMedium, color = ParchmentCream)
            Text(text = info, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (active) EmeraldHealth else PirateGold,
                contentColor = OceanAbyss
            )
        ) { Text(btnText) }
    }
}

@Composable
private fun EmptyInventoryNotice(msg: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OceanElevated)
            .padding(24.dp)
    ) {
        Text(text = msg, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFCBD5E1))
    }
}

@Composable
private fun StatAllocRow(
    title: String,
    desc: String,
    currentVal: Int,
    accent: Color,
    availablePoints: Int,
    onAllocate: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OceanElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = "$title  •  Lv $currentVal", style = MaterialTheme.typography.titleMedium, color = accent)
            Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = { onAllocate(1) },
                enabled = availablePoints >= 1,
                colors = ButtonDefaults.buttonColors(containerColor = PirateGold, contentColor = OceanAbyss)
            ) { Text("+1") }
            Button(
                onClick = { onAllocate(5) },
                enabled = availablePoints >= 5,
                colors = ButtonDefaults.buttonColors(containerColor = TropicalCyan, contentColor = OceanAbyss)
            ) { Text("+5") }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    options: List<Pair<String, Int>>,
    selectedArgb: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = PirateGold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { (label, argb) ->
                val selected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else GlassBorder, CircleShape)
                        .clickable { onSelect(argb) }
                )
            }
        }
    }
}
