package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameCatalog
import com.example.data.GameHudSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PirateOracleVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class OracleMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

sealed interface OracleChatUiState {
    data object Idle : OracleChatUiState
    data object Loading : OracleChatUiState
    data class Streaming(val partialText: String) : OracleChatUiState
    data class Success(val lastReply: String) : OracleChatUiState
    data class Error(val message: String) : OracleChatUiState
}

data class PirateStrategyPlan(
    val recommendedFocus: String,
    val nextNpcTarget: String,
    val recommendedPurchase: String,
    val statAllocationTip: String,
    val combatTips: List<String>
)

sealed interface StrategyPlanUiState {
    data object Idle : StrategyPlanUiState
    data object Loading : StrategyPlanUiState
    data class Success(val plan: PirateStrategyPlan) : StrategyPlanUiState
    data class Error(val message: String) : StrategyPlanUiState
}

class PirateOracleViewModel : ViewModel() {

    private val systemPromptText: String = """
        You are the Log Pose First Mate & Tactical Advisor inside the 3D open-world anime pirate RPG "Blox Seas V2 (First Sea: Starter Island)".
        Keep answers concise, energetic, accurate to the game, and immediately actionable.
        Exact Starter Island world facts you MUST stick to:
        - NPCs: Commander Marco (Quest Giver at Central Plaza), Zephyr the Mystic (Blox Fruit Dealer), Master Kenji (Sword Dealer), Sensei Jin (Fighting Style Teacher), Shipwright Taro (Boat Dealer at Wooden Dock).
        - Enemies: Island Bandit (Lv.1, 85 HP, 45 XP, 95 Beli), Tough Pirate (Lv.3, 165 HP, 95 XP, 210 Beli), Sea Raider (Lv.5, 260 HP, 160 XP, 350 Beli), Boss Captain Ironjaw (Lv.8, 720 HP, 650 XP, 1400 Beli at Summit Peak NW).
        - Fruits: Spin-Spin (1,200 Beli), Chop-Chop (2,000 Beli), Flame-Flame (4,800 Beli), Ice-Ice (7,200 Beli).
        - Swords: Pirate Cutlass (900 Beli), Ronin Katana (2,400 Beli), Golden Sabre (5,500 Beli).
        - Fighting Styles: Brawler Combat (Free), Black Leg Style (1,800 Beli), Tidal Karate (4,200 Beli).
        - Boats: Wooden Dinghy (500 Beli), Corsair Sloop (1,800 Beli), Grand Brigantine (4,800 Beli).
        - Controls: Virtual Joystick/WASD move, Attack/F basic combo, Skill/Z fruit or special move, Dash/Q, Jump/Space, Talk/Board Boat/E.
        Never invent Second Sea or Third Sea islands—Starter Island First Sea only.
    """.trimIndent()

    private val sharedSystemInstruction: Content by lazy {
        content { text(systemPromptText) }
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryChatModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val strategyPlanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "recommendedFocus" to Schema.string(description = "1 short headline of what the player should do next"),
                "nextNpcTarget" to Schema.string(description = "Which NPC or enemy target to go to next"),
                "recommendedPurchase" to Schema.string(description = "Best fruit, sword, style, or boat to save for or buy with current Beli"),
                "statAllocationTip" to Schema.string(description = "Advice on allocating Melee, Defense, Sword, and Blox Fruit stat points"),
                "combatTips" to Schema.array(
                    items = Schema.string(),
                    description = "3 concise, actionable combat or boss tips for Starter Island"
                )
            )
        )
    }

    private fun strategyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = strategyPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = strategyConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = strategyConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val chatHistory = mutableListOf<Content>()
    private var msgCounter = 1L

    private val _messages = MutableStateFlow<List<OracleMessage>>(emptyList())
    val messages: StateFlow<List<OracleMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<OracleChatUiState>(OracleChatUiState.Idle)
    val chatState: StateFlow<OracleChatUiState> = _chatState.asStateFlow()

    private val _planState = MutableStateFlow<StrategyPlanUiState>(StrategyPlanUiState.Idle)
    val planState: StateFlow<StrategyPlanUiState> = _planState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildLiveContextHeader(snapshot: GameHudSnapshot): String {
        val s = snapshot.stats
        val inv = snapshot.inventory
        val fruitName = GameCatalog.fruitById(inv.equippedFruitId)?.name ?: "None"
        val swordName = GameCatalog.swordById(inv.equippedSwordId)?.name ?: "None"
        val styleName = GameCatalog.styleById(inv.equippedStyleId).name
        val boatName = GameCatalog.boatById(inv.activeBoatId)?.name ?: "None"
        val questSummary = snapshot.activeQuest?.let { aq ->
            val q = GameCatalog.questById(aq.questId)
            if (q != null) "${q.title} (${aq.progress}/${q.targetCount})" else aq.questId
        } ?: "None"

        return """
            [LIVE PLAYER STATUS]
            Level: ${s.level} | XP: ${s.xp}/${s.xpToNext} | Beli: ${s.beli} | Unspent Stat Points: ${s.statPoints}
            Stats -> Melee: ${s.meleeStat}, Defense: ${s.defenseStat}, Sword: ${s.swordStat}, Fruit: ${s.fruitStat}
            Equipped -> Fruit: $fruitName, Sword: $swordName, Fighting Style: $styleName, Active Boat: $boatName
            Zone: ${snapshot.zoneName} | Active Quest: $questSummary
        """.trimIndent()
    }

    fun askOracle(question: String, snapshot: GameHudSnapshot) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        if (_chatState.value is OracleChatUiState.Loading || _chatState.value is OracleChatUiState.Streaming) return

        val userMsg = OracleMessage(id = msgCounter++, isUser = true, text = trimmed)
        _messages.value = _messages.value + userMsg
        val promptWithContext = "${buildLiveContextHeader(snapshot)}\n\nPirate Question: $trimmed"

        viewModelScope.launch {
            _chatState.value = OracleChatUiState.Loading
            try {
                val historySnapshot = chatHistory.toList()
                val replyText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                    _chatState.value = OracleChatUiState.Loading
                    val chat = model.startChat(history = historySnapshot)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(promptWithContext).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _chatState.value = OracleChatUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }

                if (replyText.isNotBlank()) {
                    chatHistory.add(content("user") { text(promptWithContext) })
                    chatHistory.add(content("model") { text(replyText) })
                    // Keep last 12 turns (24 Content items) so context remains focused and fast
                    while (chatHistory.size > 24) {
                        chatHistory.removeAt(0)
                    }
                    _messages.value = _messages.value + OracleMessage(
                        id = msgCounter++,
                        isUser = false,
                        text = replyText
                    )
                    _chatState.value = OracleChatUiState.Success(replyText)
                } else {
                    _chatState.value = OracleChatUiState.Error("The Oracle returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Oracle chat timed out after fallback attempt", e)
                _chatState.value = OracleChatUiState.Error("Oracle timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Oracle chat generation failed", e)
                _chatState.value = OracleChatUiState.Error(e.localizedMessage ?: "Failed to reach the Oracle.")
            }
        }
    }

    fun generateStrategyPlan(snapshot: GameHudSnapshot) {
        if (_planState.value is StrategyPlanUiState.Loading) return

        val prompt = """
            ${buildLiveContextHeader(snapshot)}

            Generate a personalized Starter Island tactical progression & combat plan tailored to my current level, Beli, stats, and gear.
        """.trimIndent()

        viewModelScope.launch {
            _planState.value = StrategyPlanUiState.Loading
            try {
                val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    _planState.value = StrategyPlanUiState.Error("Oracle returned an empty strategy plan.")
                    return@launch
                }

                val json = JSONObject(jsonString)
                val tipsArray = json.optJSONArray("combatTips")
                val tips = buildList {
                    if (tipsArray != null) {
                        for (i in 0 until tipsArray.length()) {
                            val item = tipsArray.optString(i).trim()
                            if (item.isNotEmpty()) add(item)
                        }
                    }
                }
                val plan = PirateStrategyPlan(
                    recommendedFocus = json.optString("recommendedFocus", "Level up on Starter Island"),
                    nextNpcTarget = json.optString("nextNpcTarget", "Commander Marco"),
                    recommendedPurchase = json.optString("recommendedPurchase", "Save Beli for your next upgrade"),
                    statAllocationTip = json.optString("statAllocationTip", "Balance Defense with your main damage stat"),
                    combatTips = tips
                )
                _planState.value = StrategyPlanUiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Strategy plan timed out after fallback attempt", e)
                _planState.value = StrategyPlanUiState.Error("Strategy generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate or parse strategy plan", e)
                _planState.value = StrategyPlanUiState.Error(e.localizedMessage ?: "Failed to generate strategy plan.")
            }
        }
    }

    fun clearChatError() {
        if (_chatState.value is OracleChatUiState.Error) {
            _chatState.value = OracleChatUiState.Idle
        }
    }
}
