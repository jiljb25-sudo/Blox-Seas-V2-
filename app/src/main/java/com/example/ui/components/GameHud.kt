package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveModal
import com.example.data.GameCatalog
import com.example.data.GameHudSnapshot
import com.example.ui.BannerAlert
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.DarkGlass
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.OceanElevated
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.PirateGold
import com.example.ui.theme.SkyEnergy
import com.example.ui.theme.TropicalCyan
import com.example.ui.theme.XpViolet
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun GameHud(
    snapshot: GameHudSnapshot,
    banner: BannerAlert?,
    onJoystickMove: (Float, Float, Boolean) -> Unit,
    onJump: () -> Unit,
    onAttack: () -> Unit,
    onSkill: () -> Unit,
    onDash: () -> Unit,
    onInteract: () -> Unit,
    onZoomDelta: (Float) -> Unit,
    onOpenModal: (ActiveModal) -> Unit
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 760.dp

        // 1. 3D-Projected World Markers (Enemy Health Bars, NPC Badges, Floating Damage)
        Box(modifier = Modifier.fillMaxSize()) {
            for (marker in snapshot.markers) {
                val xPx = marker.screenX.roundToInt()
                val yPx = marker.screenY.roundToInt()
                if (marker.isNpc) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(xPx - 78, yPx - 28) }
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xB80B1D2E))
                            .border(1.dp, Color(marker.accentArgb).copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = marker.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(marker.accentArgb),
                            maxLines = 1
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset { IntOffset(xPx - 56, yPx - 36) }
                    ) {
                        Text(
                            text = "Lv.${marker.level} ${marker.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (marker.isBoss) 11.sp else 10.sp),
                            color = if (marker.isBoss) PirateGold else ParchmentCream,
                            modifier = Modifier
                                .background(Color(0x990B1D2E), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val barW = if (marker.isBoss) 118.dp else 82.dp
                        Box(
                            modifier = Modifier
                                .width(barW)
                                .height(if (marker.isBoss) 8.dp else 6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xCC111827))
                                .border(0.8.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(marker.healthRatio)
                                    .height(if (marker.isBoss) 8.dp else 6.dp)
                                    .background(
                                        if (marker.isBoss) PirateGold else CoralCrimson
                                    )
                            )
                        }
                    }
                }
            }

            for (dmg in snapshot.damageMarkers) {
                Text(
                    text = dmg.text,
                    style = if (dmg.isCrit) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
                    color = when {
                        dmg.isHealOrReward -> PirateGold
                        dmg.isCrit -> Color(0xFFFFD166)
                        else -> Color.White
                    },
                    modifier = Modifier
                        .offset { IntOffset(dmg.screenX.roundToInt() - 32, dmg.screenY.roundToInt() - 16) }
                        .alpha(dmg.alpha)
                )
            }
        }

        // 2. First-Person Crosshair when zoomed all the way in
        if (snapshot.isFirstPerson) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(10.dp)
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            )
        }

        // 3. Safe-area padded HUD Controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // TOP-LEFT: Level, Health, Energy, XP, Beli
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .widthIn(max = if (isCompact) 248.dp else 290.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DarkGlass)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(PirateGold, Color(0xFFFF8800))))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "LV ${snapshot.stats.level}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF0B1D2E),
                                modifier = Modifier.testTag("level_badge")
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$ ${formatBeli(snapshot.stats.beli)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = PirateGold,
                            modifier = Modifier.testTag("beli_counter")
                        )
                    }
                    if (snapshot.stats.statPoints > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(TropicalCyan)
                                .clickable { onOpenModal(ActiveModal.Stats) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "+${snapshot.stats.statPoints} PTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0B1D2E)
                            )
                        }
                    }
                }

                RpgBarRow(
                    label = "HP",
                    valueText = "${snapshot.stats.health.toInt()}/${snapshot.stats.maxHealth.toInt()}",
                    fraction = (snapshot.stats.health / snapshot.stats.maxHealth).coerceIn(0f, 1f),
                    barColor = EmeraldHealth,
                    barTag = "health_bar"
                )
                RpgBarRow(
                    label = "EN",
                    valueText = "${snapshot.stats.energy.toInt()}/${snapshot.stats.maxEnergy.toInt()}",
                    fraction = (snapshot.stats.energy / snapshot.stats.maxEnergy).coerceIn(0f, 1f),
                    barColor = SkyEnergy,
                    barTag = "energy_bar"
                )
                RpgBarRow(
                    label = "XP",
                    valueText = "${snapshot.stats.xp}/${snapshot.stats.xpToNext}",
                    fraction = (snapshot.stats.xp.toFloat() / snapshot.stats.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f),
                    barColor = XpViolet,
                    barTag = "xp_bar"
                )
            }

            // TOP-CENTER: Zone, Mode & FPS indicator + Level-Up/Toast Banner
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(DarkGlass)
                        .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = snapshot.zoneName,
                        style = MaterialTheme.typography.labelMedium,
                        color = ParchmentCream
                    )
                    val modeText = when {
                        snapshot.isFirstPerson -> "1P VIEW"
                        snapshot.isSailing -> "SAILING"
                        snapshot.isSwimming -> "SWIM"
                        else -> null
                    }
                    if (modeText != null) {
                        Text(
                            text = "• $modeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = TropicalCyan
                        )
                    }
                    if (snapshot.settings.showFps) {
                        Text(
                            text = "• ${snapshot.fps} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = PirateGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                AnimatedVisibility(
                    visible = banner != null,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 }
                ) {
                    if (banner != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (banner.isLevelUp) PirateGold else OceanElevated,
                            shadowElevation = 8.dp
                        ) {
                            Text(
                                text = banner.message,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (banner.isLevelUp) Color(0xFF0B1D2E) else ParchmentCream,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // TOP-RIGHT: Menu Buttons (Inventory, Stats, Customize, Settings) + Camera Zoom
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudMenuButton(
                        icon = Icons.Default.AutoAwesome,
                        label = if (isCompact) "" else "Oracle",
                        tag = "oracle_button",
                        onClick = { onOpenModal(ActiveModal.Oracle) }
                    )
                    HudMenuButton(
                        icon = Icons.Default.Backpack,
                        label = if (isCompact) "" else "Bag",
                        tag = "inventory_button",
                        onClick = { onOpenModal(ActiveModal.Inventory) }
                    )
                    HudMenuButton(
                        icon = Icons.Default.Shield,
                        label = if (isCompact) "" else "Stats",
                        badgeCount = snapshot.stats.statPoints,
                        tag = "stats_button",
                        onClick = { onOpenModal(ActiveModal.Stats) }
                    )
                    HudMenuButton(
                        icon = Icons.Default.Face,
                        label = if (isCompact) "" else "Look",
                        tag = "customize_button",
                        onClick = { onOpenModal(ActiveModal.Customize) }
                    )
                    HudMenuButton(
                        icon = Icons.Default.Settings,
                        label = if (isCompact) "" else "Opts",
                        tag = "settings_button",
                        onClick = { onOpenModal(ActiveModal.Settings) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallIconPill(
                        icon = Icons.Default.ZoomIn,
                        contentDesc = "Zoom In Camera",
                        tag = "zoom_in_button",
                        onClick = { onZoomDelta(-2.2f) }
                    )
                    SmallIconPill(
                        icon = Icons.Default.ZoomOut,
                        contentDesc = "Zoom Out Camera",
                        tag = "zoom_out_button",
                        onClick = { onZoomDelta(2.2f) }
                    )
                }
            }

            // LEFT-MIDDLE: Quest Tracker Card
            var questCollapsed by remember { mutableStateOf(false) }
            val activeQuest = snapshot.activeQuest
            val questDef = activeQuest?.let { GameCatalog.questById(it.questId) }
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(y = (-8).dp)
                    .widthIn(max = if (isCompact) 185.dp else 230.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkGlass)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .clickable { questCollapsed = !questCollapsed }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("quest_tracker")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = "Quest Tracker",
                        tint = PirateGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = questDef?.title ?: "No Active Quest",
                        style = MaterialTheme.typography.labelMedium,
                        color = PirateGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!questCollapsed) {
                    Spacer(modifier = Modifier.height(3.dp))
                    if (questDef != null && activeQuest != null) {
                        val done = activeQuest.progress >= questDef.targetCount
                        Text(
                            text = if (done) "Complete! Talk to Commander Marco" else "Defeat ${questDef.targetArchetype.displayName}: ${activeQuest.progress}/${questDef.targetCount}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = if (done) EmeraldHealth else ParchmentCream
                        )
                        Text(
                            text = "Reward: +${questDef.rewardXp} XP • +${questDef.rewardBeli} Beli",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TropicalCyan
                        )
                    } else {
                        Text(
                            text = "Talk to Commander Marco at the Central Plaza.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            // BOTTOM-LEFT: Virtual Movement Joystick
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = 6.dp),
                sizeDp = if (isCompact) 124 else 142,
                onMove = onJoystickMove
            )

            // BOTTOM-RIGHT: Combat, Skill, Dash, Jump & Contextual Interact Cluster
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 6.dp)
            ) {
                // Contextual Talk / Board Boat prompt
                val nearbyNpc = snapshot.nearbyNpc
                if (nearbyNpc != null) {
                    ActionPillButton(
                        icon = Icons.Default.Person,
                        text = "Talk: ${nearbyNpc.name}",
                        accentColor = PirateGold,
                        tag = "interact_npc_button",
                        onClick = onInteract
                    )
                } else if (snapshot.canBoardBoat) {
                    ActionPillButton(
                        icon = Icons.Default.DirectionsBoat,
                        text = if (snapshot.isSailing) "Disembark Boat" else "Board Boat",
                        accentColor = TropicalCyan,
                        tag = "board_boat_button",
                        onClick = onInteract
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Skill [Z]
                    CombatCircleButton(
                        label = snapshot.skillName.split(" ").first(),
                        subLabel = "[Z] ${snapshot.skillEnergyCost.toInt()}EN",
                        icon = Icons.Default.Bolt,
                        color = XpViolet,
                        sizeDp = 58,
                        cooldownFraction = snapshot.skillCooldownFraction,
                        tag = "skill_button",
                        onClick = onSkill
                    )

                    // Dash
                    CombatCircleButton(
                        label = "DASH",
                        subLabel = "12EN",
                        icon = Icons.Default.KeyboardArrowUp,
                        color = SkyEnergy,
                        sizeDp = 52,
                        cooldownFraction = 0f,
                        tag = "dash_button",
                        onClick = onDash
                    )

                    // Primary Attack
                    CombatCircleButton(
                        label = if (snapshot.inventory.equippedSwordId != null) "SLASH" else "PUNCH",
                        subLabel = "COMBAT",
                        icon = Icons.Default.SportsMma,
                        color = CoralCrimson,
                        sizeDp = 70,
                        cooldownFraction = 0f,
                        tag = "attack_button",
                        onClick = onAttack
                    )

                    // Jump
                    CombatCircleButton(
                        label = "JUMP",
                        subLabel = if (snapshot.isSwimming) "SURFACE" else "SPACE",
                        icon = Icons.Default.KeyboardArrowUp,
                        color = EmeraldHealth,
                        sizeDp = 62,
                        cooldownFraction = 0f,
                        tag = "jump_button",
                        onClick = onJump
                    )
                }
            }
        }
    }
}

@Composable
private fun RpgBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color,
    barTag: String
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCBD5E1),
            modifier = Modifier.width(22.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(13.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xAA07111C))
                .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(7.dp))
                .testTag(barTag)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(13.dp)
                    .background(
                        Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.85f), barColor))
                    )
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun HudMenuButton(
    icon: ImageVector,
    label: String,
    badgeCount: Int = 0,
    tag: String,
    onClick: () -> Unit
) {
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkGlass)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.ifEmpty { tag },
                tint = PirateGold,
                modifier = Modifier.size(19.dp)
            )
            if (label.isNotEmpty()) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ParchmentCream
                )
            }
        }
        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(TropicalCyan)
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else "$badgeCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color(0xFF0B1D2E)
                )
            }
        }
    }
}

@Composable
private fun SmallIconPill(
    icon: ImageVector,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .background(DarkGlass)
            .border(1.dp, GlassBorder, CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(imageVector = icon, contentDescription = contentDesc, tint = ParchmentCream, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ActionPillButton(
    icon: ImageVector,
    text: String,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .background(accentColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(tag)
    ) {
        Icon(imageVector = icon, contentDescription = text, tint = Color(0xFF0B1D2E), modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFF0B1D2E),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CombatCircleButton(
    label: String,
    subLabel: String,
    icon: ImageVector,
    color: Color,
    sizeDp: Int,
    cooldownFraction: Float,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(DarkGlass)
            .border(2.dp, color, CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        if (cooldownFraction > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = color.copy(alpha = 0.42f),
                    startAngle = -90f,
                    sweepAngle = 360f * cooldownFraction,
                    useCenter = true
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size((sizeDp * 0.34f).dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = ParchmentCream,
                maxLines = 1
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    sizeDp: Int,
    onMove: (Float, Float, Boolean) -> Unit
) {
    val radiusPx = with(LocalDensity.current) { (sizeDp * 0.38f).dp.toPx() }
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .testTag("virtual_joystick")
            .pointerInput(radiusPx) {
                detectDragGestures(
                    onDragStart = {},
                    onDragEnd = {
                        knobX = 0f
                        knobY = 0f
                        onMove(0f, 0f, false)
                    },
                    onDragCancel = {
                        knobX = 0f
                        knobY = 0f
                        onMove(0f, 0f, false)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val rawX = knobX + dragAmount.x
                        val rawY = knobY + dragAmount.y
                        val dist = sqrt(rawX * rawX + rawY * rawY)
                        if (dist > radiusPx) {
                            val scale = radiusPx / dist
                            knobX = rawX * scale
                            knobY = rawY * scale
                        } else {
                            knobX = rawX
                            knobY = rawY
                        }
                        val nx = (knobX / radiusPx).coerceIn(-1f, 1f)
                        val ny = (knobY / radiusPx).coerceIn(-1f, 1f)
                        val sprint = (dist / radiusPx) > 0.85f
                        onMove(nx, ny, sprint)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.45f
            // Outer base ring
            drawCircle(color = Color(0x660B1D2E), radius = outerR, center = center)
            drawCircle(color = Color(0x88FFFFFF), radius = outerR, center = center, style = Stroke(width = 2.dp.toPx()))
            // Sprint threshold ring
            drawCircle(
                color = TropicalCyan.copy(alpha = 0.25f),
                radius = outerR * 0.82f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Movable thumb knob
            val knobCenter = Offset(center.x + knobX, center.y + knobY)
            drawCircle(color = PirateGold.copy(alpha = 0.88f), radius = outerR * 0.36f, center = knobCenter)
            drawCircle(color = Color.White, radius = outerR * 0.36f, center = knobCenter, style = Stroke(width = 1.8.dp.toPx()))
        }
    }
}

fun formatBeli(amount: Int): String = String.format("%,d", amount)
