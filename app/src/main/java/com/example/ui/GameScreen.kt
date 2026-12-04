package com.example.ui

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.PirateOracleViewModel
import com.example.data.ActiveModal
import com.example.engine.PirateRenderer
import com.example.ui.components.CustomizeModal
import com.example.ui.components.GameHud
import com.example.ui.components.InventoryModal
import com.example.ui.components.NpcDialogModal
import com.example.ui.components.OracleModal
import com.example.ui.components.SettingsModal
import com.example.ui.components.StatsModal
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.PirateGold
import com.example.ui.theme.TropicalCyan

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onSignOut: () -> Unit
) {
    val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
    val snapshot by viewModel.hudSnapshot.collectAsStateWithLifecycle()
    val activeModal by viewModel.activeModal.collectAsStateWithLifecycle()
    val banner by viewModel.bannerAlert.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val oracleViewModel: PirateOracleViewModel = viewModel()
    val oracleMessages by oracleViewModel.messages.collectAsStateWithLifecycle()
    val oracleChatState by oracleViewModel.chatState.collectAsStateWithLifecycle()
    val oraclePlanState by oracleViewModel.planState.collectAsStateWithLifecycle()

    if (!isLoaded) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(OceanAbyss)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = PirateGold)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Charting the First Sea...",
                    style = MaterialTheme.typography.titleMedium,
                    color = TropicalCyan
                )
            }
        }
        return
    }

    val focusRequester = remember { FocusRequester() }
    val pressedKeys = remember { mutableSetOf<Key>() }
    val glViewRef = remember { mutableStateOf<GLSurfaceView?>(null) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    fun updateKeyboardMove() {
        var mx = 0f
        var my = 0f
        if (pressedKeys.contains(Key.A) || pressedKeys.contains(Key.DirectionLeft)) mx -= 1f
        if (pressedKeys.contains(Key.D) || pressedKeys.contains(Key.DirectionRight)) mx += 1f
        if (pressedKeys.contains(Key.W) || pressedKeys.contains(Key.DirectionUp)) my -= 1f
        if (pressedKeys.contains(Key.S) || pressedKeys.contains(Key.DirectionDown)) my += 1f
        val sprint = pressedKeys.contains(Key.ShiftLeft) || pressedKeys.contains(Key.ShiftRight)
        viewModel.worldState.inputMoveX = mx
        viewModel.worldState.inputMoveY = my
        viewModel.worldState.inputSprint = sprint
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewRef.value?.onPause()
        }
    }

    BackHandler(enabled = activeModal != ActiveModal.None) {
        viewModel.closeModal()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (activeModal != ActiveModal.None) {
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                        viewModel.closeModal()
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }
                when (ev.type) {
                    KeyEventType.KeyDown -> {
                        pressedKeys.add(ev.key)
                        when (ev.key) {
                            Key.W, Key.A, Key.S, Key.D,
                            Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
                            Key.ShiftLeft, Key.ShiftRight -> {
                                updateKeyboardMove()
                                true
                            }
                            Key.Spacebar -> {
                                viewModel.worldState.requestJump()
                                true
                            }
                            Key.F -> {
                                viewModel.worldState.requestAttack()
                                true
                            }
                            Key.Z -> {
                                viewModel.worldState.requestSkill()
                                true
                            }
                            Key.Q -> {
                                viewModel.worldState.requestDash()
                                true
                            }
                            Key.E -> {
                                viewModel.interactNearby()
                                true
                            }
                            Key.I -> {
                                viewModel.openModal(ActiveModal.Inventory)
                                true
                            }
                            else -> false
                        }
                    }
                    KeyEventType.KeyUp -> {
                        pressedKeys.remove(ev.key)
                        when (ev.key) {
                            Key.W, Key.A, Key.S, Key.D,
                            Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
                            Key.ShiftLeft, Key.ShiftRight -> {
                                updateKeyboardMove()
                                true
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
            }
    ) {
        // 1. Real-time 3D OpenGL ES Viewport
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    preserveEGLContextOnPause = true
                    setRenderer(PirateRenderer(viewModel.worldState))
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef.value = this
                }
            },
            modifier = Modifier
                .fillMaxSize()
                // Touch Drag & Pinch-to-Zoom for Roblox-style camera
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (activeModal == ActiveModal.None) {
                            viewModel.worldState.rotateCamera(pan.x, pan.y)
                            if (zoom != 1f && zoom > 0.1f) {
                                viewModel.worldState.zoomCamera((1f - zoom) * 9.5f)
                            }
                        }
                    }
                }
                // PC Mouse Scroll Wheel Zoom
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll && activeModal == ActiveModal.None) {
                                val scrollDelta = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                if (scrollDelta != 0f) {
                                    viewModel.worldState.zoomCamera(scrollDelta * 1.4f)
                                }
                            }
                        }
                    }
                }
        )

        // 2. Responsive RPG HUD
        GameHud(
            snapshot = snapshot,
            banner = banner,
            onJoystickMove = { mx, my, sprint ->
                viewModel.worldState.inputMoveX = mx
                viewModel.worldState.inputMoveY = my
                viewModel.worldState.inputSprint = sprint
            },
            onJump = { viewModel.worldState.requestJump() },
            onAttack = { viewModel.worldState.requestAttack() },
            onSkill = { viewModel.worldState.requestSkill() },
            onDash = { viewModel.worldState.requestDash() },
            onInteract = { viewModel.interactNearby() },
            onZoomDelta = { delta -> viewModel.worldState.zoomCamera(delta) },
            onOpenModal = { modal -> viewModel.openModal(modal) }
        )

        // 3. Interactive NPC & RPG Modals
        when (val modal = activeModal) {
            is ActiveModal.NpcDialog -> NpcDialogModal(
                npc = modal.npc,
                snapshot = snapshot,
                onDismiss = { viewModel.closeModal() },
                onAcceptQuest = { viewModel.acceptQuest(it) },
                onAbandonQuest = { viewModel.abandonQuest() },
                onClaimQuest = { viewModel.claimQuestReward() },
                onBuyOrEquipFruit = { viewModel.buyOrEquipFruit(it) },
                onBuyOrEquipSword = { viewModel.buyOrEquipSword(it) },
                onBuyOrEquipStyle = { viewModel.buyOrEquipStyle(it) },
                onBuyOrSpawnBoat = { viewModel.buyOrSpawnBoat(it) }
            )
            ActiveModal.Inventory -> InventoryModal(
                snapshot = snapshot,
                onDismiss = { viewModel.closeModal() },
                onEquipFruit = { viewModel.buyOrEquipFruit(it) },
                onEquipSword = { viewModel.buyOrEquipSword(it) },
                onEquipStyle = { viewModel.buyOrEquipStyle(it) },
                onSpawnBoat = { viewModel.buyOrSpawnBoat(it) }
            )
            ActiveModal.Stats -> StatsModal(
                snapshot = snapshot,
                onDismiss = { viewModel.closeModal() },
                onAllocate = { kind, amt -> viewModel.allocateStat(kind, amt) }
            )
            ActiveModal.Customize -> CustomizeModal(
                customization = snapshot.customization,
                onDismiss = { viewModel.closeModal() },
                onUpdate = { viewModel.updateCustomization(it) }
            )
            ActiveModal.Settings -> SettingsModal(
                settings = snapshot.settings,
                cloudSyncStatus = cloudSyncStatus,
                onDismiss = { viewModel.closeModal() },
                onUpdateSettings = { viewModel.updateSettings(it) },
                onSaveNow = { viewModel.saveGameNow() },
                onUnstuck = { viewModel.unstuckPlayer() },
                onResetSave = { viewModel.resetProgress() },
                onSignOut = {
                    viewModel.closeModal()
                    onSignOut()
                }
            )
            ActiveModal.Oracle -> OracleModal(
                snapshot = snapshot,
                messages = oracleMessages,
                chatState = oracleChatState,
                planState = oraclePlanState,
                onAskOracle = { question -> oracleViewModel.askOracle(question, snapshot) },
                onGeneratePlan = { oracleViewModel.generateStrategyPlan(snapshot) },
                onClearChatError = { oracleViewModel.clearChatError() },
                onDismiss = { viewModel.closeModal() }
            )
            ActiveModal.None -> Unit
        }
    }
}
