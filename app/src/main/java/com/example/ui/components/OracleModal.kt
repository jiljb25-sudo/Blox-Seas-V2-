package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ai.OracleChatUiState
import com.example.ai.OracleMessage
import com.example.ai.PirateStrategyPlan
import com.example.ai.StrategyPlanUiState
import com.example.data.GameHudSnapshot
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.OceanElevated
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.PirateGold
import com.example.ui.theme.TropicalCyan
import com.example.ui.theme.XpViolet

@Composable
fun OracleModal(
    snapshot: GameHudSnapshot,
    messages: List<OracleMessage>,
    chatState: OracleChatUiState,
    planState: StrategyPlanUiState,
    onAskOracle: (String) -> Unit,
    onGeneratePlan: () -> Unit,
    onClearChatError: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Ask First Mate", "Build Plan")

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
                .border(1.5.dp, GlassBorder, RoundedCornerShape(20.dp))
                .testTag("oracle_modal")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Log Pose Oracle",
                            tint = TropicalCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Log Pose Oracle",
                                style = MaterialTheme.typography.titleLarge,
                                color = PirateGold
                            )
                            Text(
                                text = "Lv.${snapshot.stats.level} • $${formatBeli(snapshot.stats.beli)} Beli • ${snapshot.zoneName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TropicalCyan
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Oracle", tint = ParchmentCream)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TabRow(selectedTabIndex = selectedTab, containerColor = OceanAbyss, contentColor = PirateGold) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (selectedTab == 0) {
                    OracleChatTab(
                        messages = messages,
                        chatState = chatState,
                        onAskOracle = onAskOracle,
                        onClearError = onClearChatError
                    )
                } else {
                    OraclePlanTab(
                        planState = planState,
                        onGeneratePlan = onGeneratePlan
                    )
                }
            }
        }
    }
}

@Composable
private fun OracleChatTab(
    messages: List<OracleMessage>,
    chatState: OracleChatUiState,
    onAskOracle: (String) -> Unit,
    onClearError: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = chatState is OracleChatUiState.Loading || chatState is OracleChatUiState.Streaming

    val quickPrompts = remember {
        listOf(
            "Where should I level up next?",
            "Best upgrade for my Beli?",
            "How do I beat Captain Ironjaw?",
            "How should I spend my stats?"
        )
    }

    LaunchedEffect(messages.size, chatState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Quick question chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            quickPrompts.forEach { prompt ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(OceanElevated)
                        .border(1.dp, TropicalCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable(enabled = !isBusy) { onAskOracle(prompt) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelSmall,
                        color = TropicalCyan
                    )
                }
            }
        }

        // Chat transcript
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(OceanAbyss.copy(alpha = 0.72f))
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            if (messages.isEmpty() && chatState is OracleChatUiState.Idle) {
                item {
                    Text(
                        text = "Ahoy! Ask your Log Pose First Mate anything about Starter Island quests, Blox Fruits, swords, boats, or boss tactics.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                ChatBubble(isUser = msg.isUser, text = msg.text)
            }
            if (chatState is OracleChatUiState.Streaming) {
                item {
                    ChatBubble(isUser = false, text = chatState.partialText)
                }
            } else if (chatState is OracleChatUiState.Loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = TropicalCyan,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Reading the Log Pose...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TropicalCyan
                        )
                    }
                }
            }
        }

        if (chatState is OracleChatUiState.Error) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CoralCrimson.copy(alpha = 0.16f))
                    .border(1.dp, CoralCrimson.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = chatState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoralCrimson,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Dismiss",
                    style = MaterialTheme.typography.labelMedium,
                    color = PirateGold,
                    modifier = Modifier
                        .clickable { onClearError() }
                        .padding(start = 8.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask about fruits, quests, stats...", style = MaterialTheme.typography.bodyMedium) },
                singleLine = true,
                enabled = !isBusy,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TropicalCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = ParchmentCream,
                    unfocusedTextColor = ParchmentCream
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("oracle_input")
            )
            Button(
                onClick = {
                    val q = inputText
                    inputText = ""
                    onAskOracle(q)
                },
                enabled = !isBusy && inputText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PirateGold, contentColor = OceanAbyss),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("oracle_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask Oracle", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, text: String) {
    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isUser) PirateGold.copy(alpha = 0.22f) else OceanElevated)
                .border(
                    1.dp,
                    if (isUser) PirateGold.copy(alpha = 0.55f) else GlassBorder,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = ParchmentCream
            )
        }
    }
}

@Composable
private fun OraclePlanTab(
    planState: StrategyPlanUiState,
    onGeneratePlan: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Button(
            onClick = onGeneratePlan,
            enabled = planState !is StrategyPlanUiState.Loading,
            colors = ButtonDefaults.buttonColors(containerColor = XpViolet, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("generate_strategy_button")
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (planState is StrategyPlanUiState.Loading) "Charting Strategy..." else "Generate Pirate Build & Quest Plan",
                style = MaterialTheme.typography.titleMedium
            )
        }

        when (planState) {
            StrategyPlanUiState.Idle -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OceanElevated)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Tap the button above to analyze your live Level, Beli, equipped gear, and active quest into a tailored Starter Island progression plan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
            StrategyPlanUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    CircularProgressIndicator(color = TropicalCyan)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Analyzing stats & First Sea routes...", color = TropicalCyan)
                }
            }
            is StrategyPlanUiState.Error -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CoralCrimson.copy(alpha = 0.16f))
                        .border(1.dp, CoralCrimson, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(text = planState.message, style = MaterialTheme.typography.bodyMedium, color = CoralCrimson)
                }
            }
            is StrategyPlanUiState.Success -> {
                StrategyPlanCard(planState.plan)
            }
        }
    }
}

@Composable
private fun StrategyPlanCard(plan: PirateStrategyPlan) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OceanElevated)
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        PlanRow("Focus", plan.recommendedFocus, PirateGold)
        PlanRow("Next Target", plan.nextNpcTarget, TropicalCyan)
        PlanRow("Best Buy", plan.recommendedPurchase, EmeraldHealth)
        PlanRow("Stat Tip", plan.statAllocationTip, XpViolet)
        if (plan.combatTips.isNotEmpty()) {
            Text("Combat Tactics", style = MaterialTheme.typography.labelMedium, color = PirateGold)
            plan.combatTips.forEach { tip ->
                Text("• $tip", style = MaterialTheme.typography.bodyMedium, color = ParchmentCream)
            }
        }
    }
}

@Composable
private fun PlanRow(label: String, value: String, accent: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = ParchmentCream)
    }
}
