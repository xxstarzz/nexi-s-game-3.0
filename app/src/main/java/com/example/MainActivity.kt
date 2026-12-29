package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.ArenaCanvas
import com.example.game.GameScreen
import com.example.game.GameViewModel
import com.example.game.PlaygroundMinimap
import com.example.ui.DraftOverlay
import com.example.ui.EndRunOverlay
import com.example.ui.GameHud
import com.example.ui.PauseOverlay
import com.example.ui.SettingsDialog
import com.example.ui.ShopScreen
import com.example.ui.TitleScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NightPlum
import kotlin.math.hypot

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()
    private val pressedKeys = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                NexisPlaygroundApp(vm)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event?.repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                    if (vm.hudState.value.screen == GameScreen.PLAYING) {
                        vm.engine.triggerDash()
                        return true
                    }
                }
                KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_F, KeyEvent.KEYCODE_ENTER -> {
                    if (vm.hudState.value.screen == GameScreen.PLAYING) {
                        vm.engine.triggerSlam()
                        return true
                    }
                }
                KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_P -> {
                    when (vm.hudState.value.screen) {
                        GameScreen.PLAYING -> {
                            vm.engine.pauseGame()
                            return true
                        }
                        GameScreen.PAUSED -> {
                            vm.engine.resumeGame()
                            return true
                        }
                        else -> {}
                    }
                }
            }
        }

        if (isMovementKey(keyCode)) {
            pressedKeys.add(keyCode)
            updateKeyboardMovement()
            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (isMovementKey(keyCode)) {
            pressedKeys.remove(keyCode)
            updateKeyboardMovement()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun isMovementKey(k: Int): Boolean = when (k) {
        KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D,
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> true
        else -> false
    }

    private fun updateKeyboardMovement() {
        if (vm.hudState.value.screen != GameScreen.PLAYING) {
            vm.engine.moveInputX = 0f
            vm.engine.moveInputZ = 0f
            return
        }
        var x = 0f
        var z = 0f
        if (KeyEvent.KEYCODE_A in pressedKeys || KeyEvent.KEYCODE_DPAD_LEFT in pressedKeys) x -= 1f
        if (KeyEvent.KEYCODE_D in pressedKeys || KeyEvent.KEYCODE_DPAD_RIGHT in pressedKeys) x += 1f
        if (KeyEvent.KEYCODE_W in pressedKeys || KeyEvent.KEYCODE_DPAD_UP in pressedKeys) z -= 1f
        if (KeyEvent.KEYCODE_S in pressedKeys || KeyEvent.KEYCODE_DPAD_DOWN in pressedKeys) z += 1f

        if (x != 0f && z != 0f) {
            val inv = 0.70710678f
            vm.engine.moveInputX = x * inv
            vm.engine.moveInputZ = z * inv
        } else {
            vm.engine.moveInputX = x
            vm.engine.moveInputZ = z
        }
    }
}

@Composable
private fun NexisPlaygroundApp(vm: GameViewModel = viewModel()) {
    val engine = vm.engine
    val hud by vm.hudState.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val pendingLootReward by vm.pendingLootReward.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val maxStickPx = with(density) { 54.dp.toPx() }

    val frameTickState = remember { mutableLongStateOf(0L) }
    var joyOrigin by remember { mutableStateOf<Offset?>(null) }
    var joyKnob by remember { mutableStateOf<Offset?>(null) }
    var showPauseSettingsDialog by remember { mutableStateOf(false) }

    // Pause automatically when app moves to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                engine.pauseGame()
                engine.soundEngine.isPlayingMusic = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back button behavior per screen
    BackHandler(enabled = hud.screen != GameScreen.TITLE) {
        when (hud.screen) {
            GameScreen.PLAYING -> engine.pauseGame()
            GameScreen.PAUSED -> engine.resumeGame()
            else -> engine.returnToTitle()
        }
    }

    // Fixed-step frame loop (reads/writes frameTickState ONLY in Canvas draw phase -> zero 60fps recomposition!)
    LaunchedEffect(engine) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                engine.update(dt)
                if (engine.screen == GameScreen.PLAYING) {
                    frameTickState.longValue++
                }
            }
        }
    }

    // Clear joystick when leaving active play
    LaunchedEffect(hud.screen) {
        if (hud.screen != GameScreen.PLAYING) {
            joyOrigin = null
            joyKnob = null
            engine.moveInputX = 0f
            engine.moveInputZ = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum),
    ) {
        if (hud.screen != GameScreen.TITLE) {
            // World Canvas + floating virtual thumbstick layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(hud.screen) {
                        if (hud.screen != GameScreen.PLAYING) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Scroll) {
                                    val dy = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                    if (dy != 0f) {
                                        engine.adjustCameraZoom(dy)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                    }
                    .pointerInput(hud.screen) {
                        if (hud.screen != GameScreen.PLAYING) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // Reserve bottom-right corner for Dash / Signature Ability buttons
                            val isButtonZone = down.position.x > size.width - 190.dp.toPx() &&
                                down.position.y > size.height - 155.dp.toPx()
                            if (isButtonZone) return@awaitEachGesture

                            val origin = down.position
                            joyOrigin = origin
                            joyKnob = origin
                            engine.moveInputX = 0f
                            engine.moveInputZ = 0f

                            try {
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change != null && change.pressed) {
                                        val dx = change.position.x - origin.x
                                        val dz = change.position.y - origin.y
                                        val dist = hypot(dx, dz)
                                        val clamped = dist.coerceAtMost(maxStickPx)
                                        if (dist > 0.5f) {
                                            val ux = dx / dist
                                            val uz = dz / dist
                                            joyKnob = Offset(origin.x + ux * clamped, origin.y + uz * clamped)
                                            val norm = clamped / maxStickPx
                                            engine.moveInputX = ux * norm
                                            engine.moveInputZ = uz * norm
                                        }
                                        change.consume()
                                    } else {
                                        break
                                    }
                                } while (true)
                            } finally {
                                joyOrigin = null
                                joyKnob = null
                                engine.moveInputX = 0f
                                engine.moveInputZ = 0f
                            }
                        }
                    },
            ) {
                ArenaCanvas(engine = engine, frameTickProvider = { frameTickState.longValue })
            }

            GameHud(
                hud = hud,
                joyOrigin = joyOrigin,
                joyKnob = joyKnob,
                minimapContent = { mod -> PlaygroundMinimap(engine = engine, frameTickProvider = { frameTickState.longValue }, modifier = mod) },
                onPause = { engine.pauseGame() },
                onToggleSound = { vm.toggleSound() },
                onToggleMusic = { vm.toggleMusic() },
                onNextTrack = { engine.skipMusicTrack() },
                onDash = { engine.triggerDash() },
                onSlam = { engine.triggerSlam() },
            )
        }

        when (hud.screen) {
            GameScreen.TITLE -> {
                TitleScreen(
                    selectedHero = hud.hero,
                    difficulty = hud.difficulty,
                    records = records,
                    lootBoxCost = vm.currentLootBoxCost(records),
                    pendingLootReward = pendingLootReward,
                    soundEnabled = hud.soundEnabled,
                    musicEnabled = hud.musicEnabled,
                    onSelectHero = { engine.selectHero(it) },
                    onOpenLootBox = { vm.openLootBox() },
                    onEquipHeroFromLoot = { vm.equipHeroFromLoot(it) },
                    onClearLootReward = { vm.clearLootReward() },
                    onUnlockRelic = { vm.unlockRelic(it) },
                    onSelectDifficulty = { vm.selectDifficulty(it) },
                    onBuyMetaUpgrade = { vm.buyMetaUpgrade(it) },
                    onPlay = { engine.startNewRun(hud.hero) },
                    onToggleSound = { vm.toggleSound() },
                    onToggleMusic = { vm.toggleMusic() },
                    onSetControlMode = { vm.setControlMode(it) },
                    onSetScreenShake = { vm.setScreenShakeEnabled(it) },
                    onSetShowKeyHints = { vm.setShowKeyHints(it) },
                    onSetJoystickFixed = { vm.setJoystickFixed(it) },
                    onSetAutoAim = { vm.setAutoAim(it) },
                    dailyChallengeEnabled = hud.dailyChallengeActive,
                    onToggleDailyChallenge = { vm.toggleDailyChallenge() },
                    onClaimDailyQuest = { vm.claimDailyQuest(it) },
                )
            }

            GameScreen.LEVEL_UP -> {
                DraftOverlay(
                    title = hud.draftTitle,
                    subtitle = hud.draftSubtitle,
                    choices = hud.draftChoices,
                    accent = AmberGold,
                    onPick = { engine.selectDraftCard(it) },
                )
            }

            GameScreen.SHRINE_BLESSING -> {
                DraftOverlay(
                    title = hud.draftTitle,
                    subtitle = hud.draftSubtitle,
                    choices = hud.draftChoices,
                    accent = NexiCyan,
                    onPick = { engine.selectDraftCard(it) },
                )
            }

            GameScreen.SHOP -> {
                ShopScreen(
                    hud = hud,
                    onBuy = { engine.buyShopOffer(it) },
                    onReroll = { engine.rerollShop() },
                    onSellWeapon = { engine.sellWeapon(it) },
                    onNextWave = { engine.startNextWaveFromShop() },
                )
            }

            GameScreen.PAUSED -> {
                PauseOverlay(
                    hud = hud,
                    onResume = { engine.resumeGame() },
                    onRestart = { engine.startNewRun(hud.hero) },
                    onHome = { engine.returnToTitle() },
                    onOpenSettings = { showPauseSettingsDialog = true },
                )
            }

            GameScreen.GAME_OVER, GameScreen.VICTORY -> {
                EndRunOverlay(
                    hud = hud,
                    onRetry = { engine.startNewRun(hud.hero) },
                    onHome = { engine.returnToTitle() },
                )
            }

            GameScreen.PLAYING -> Unit
        }

        if (showPauseSettingsDialog) {
            SettingsDialog(
                controlMode = records.controlMode,
                screenShakeEnabled = records.screenShakeEnabled,
                showKeyHints = records.showKeyHints,
                joystickFixed = records.joystickFixed,
                autoAim = records.autoAim,
                soundEnabled = hud.soundEnabled,
                musicEnabled = hud.musicEnabled,
                difficulty = hud.difficulty,
                onSetControlMode = { vm.setControlMode(it) },
                onSetScreenShake = { vm.setScreenShakeEnabled(it) },
                onSetShowKeyHints = { vm.setShowKeyHints(it) },
                onSetJoystickFixed = { vm.setJoystickFixed(it) },
                onSetAutoAim = { vm.setAutoAim(it) },
                onToggleSound = { vm.toggleSound() },
                onToggleMusic = { vm.toggleMusic() },
                onSelectDifficulty = { vm.selectDifficulty(it) },
                onDismiss = { showPauseSettingsDialog = false }
            )
        }
    }
}
