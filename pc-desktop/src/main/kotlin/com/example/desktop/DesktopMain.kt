package com.example.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.audio.DesktopPcmAudioSinkFactory
import com.example.audio.SoundEngine
import com.example.data.DesktopRecordsStore
import com.example.data.PlayerRecords
import com.example.game.ArenaCanvas
import com.example.game.DailyAndCodex
import com.example.game.DailyQuestDef
import com.example.game.Difficulty
import com.example.game.GameCatalog
import com.example.game.GameEngine
import com.example.game.GameScreen
import com.example.game.HeroType
import com.example.game.LootBoxReward
import com.example.game.PlaygroundMinimap
import com.example.game.RelicDef
import com.example.game.WeaponType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlin.random.Random
import com.example.ui.DraftOverlay
import com.example.ui.EndRunOverlay
import com.example.ui.GameHud
import com.example.ui.PauseOverlay
import com.example.ui.SettingsDialog
import com.example.ui.ShopScreen
import com.example.ui.TitleScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianVoid
import java.awt.Dimension
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Shared desktop runtime container holding audio, records persistence, and the game engine.
 */
class DesktopGameController {
    val recordsStore = DesktopRecordsStore()
    val audioFactory = DesktopPcmAudioSinkFactory()
    val soundEngine = SoundEngine(sinkFactory = audioFactory)
    val discordPresence = DiscordPresence()
    private val lootRng = Random(System.currentTimeMillis())

    private val _pendingLootReward = MutableStateFlow<LootBoxReward?>(null)
    val pendingLootReward: StateFlow<LootBoxReward?> = _pendingLootReward.asStateFlow()

    val engine: GameEngine = GameEngine(
        soundEngine = soundEngine,
        onRunEnded = { wave, kills, maxCombo, silverEarned ->
            recordsStore.recordRun(wave, kills, maxCombo, silverEarned)
        },
        onCrateBroken = { newTotal ->
            recordsStore.incrementCrates(newTotal)
        },
        onTrophyUnlocked = { id, rewardSilver ->
            recordsStore.unlockTrophy(id, rewardSilver)
        },
        onProgressSync = { kills, elites, crates, synergies, maxFloor, monsterKills ->
            recordsStore.recordRunProgress(
                dayKey = DailyAndCodex.currentDayKey(),
                kills = kills,
                elites = elites,
                crates = crates,
                synergies = synergies,
                maxFloor = maxFloor,
                monsterKills = monsterKills,
            )
        },
    )

    init {
        SoundEngine.defaultSinkFactory = audioFactory
        engine.applyRecords(recordsStore.records.value)
        discordPresence.start()
    }

    fun toggleSound() {
        val next = engine.toggleSound()
        recordsStore.setSoundEnabled(next)
    }

    fun toggleMusic() {
        val next = engine.toggleMusic()
        recordsStore.setMusicEnabled(next)
    }

    fun selectDifficulty(difficulty: Difficulty) {
        engine.selectDifficulty(difficulty)
        recordsStore.setDifficulty(difficulty.id)
    }

    fun buyMetaUpgrade(id: String) {
        val def = GameCatalog.metaUpgrades.firstOrNull { it.id == id } ?: return
        val rec = recordsStore.records.value
        val level = when (id) {
            "hp" -> rec.metaHp
            "dmg" -> rec.metaDmg
            "spd" -> rec.metaSpd
            "gold" -> rec.metaGold
            else -> return
        }
        if (level >= def.maxLevel) return
        val cost = def.baseCost * (level + 1)
        if (rec.silver < cost) return

        val bought = recordsStore.buyMetaUpgrade(id, cost)
        if (bought) {
            soundEngine.play(SoundEngine.Sfx.BUY, 0.65f)
            engine.showToast("${def.name} Lv ${level + 1}!")
        }
    }

    fun currentLootBoxCost(rec: PlayerRecords = recordsStore.records.value): Int {
        val allHeroesUnlocked = HeroType.entries.all { it.name in rec.unlockedHeroes }
        return if (allHeroesUnlocked) GameCatalog.UPGRADE_LOOT_BOX_COST else GameCatalog.LOOT_BOX_COST
    }

    fun openLootBox() {
        val rec = recordsStore.records.value
        val lockedHeroes = HeroType.entries.filter { it.name !in rec.unlockedHeroes }
        val lockedWeapons = WeaponType.entries.filter { it.name !in rec.unlockedWeapons }
        val upgradeableHeroes = HeroType.entries.filter {
            it.name in rec.unlockedHeroes && rec.heroUpgradeLevel(it.name) < GameCatalog.MAX_HERO_STAT_LEVEL
        }

        val cost = currentLootBoxCost(rec)
        if (rec.silver < cost) return

        val reward: LootBoxReward = when {
            lockedHeroes.isNotEmpty() -> {
                val rollHero = lockedWeapons.isEmpty() || lootRng.nextFloat() < 0.55f
                if (rollHero) LootBoxReward.HeroUnlock(lockedHeroes.random(lootRng))
                else LootBoxReward.WeaponUnlock(lockedWeapons.random(lootRng))
            }
            upgradeableHeroes.isNotEmpty() -> {
                val rollWeapon = lockedWeapons.isNotEmpty() && lootRng.nextFloat() < 0.25f
                if (rollWeapon) {
                    LootBoxReward.WeaponUnlock(lockedWeapons.random(lootRng))
                } else {
                    val chosen = upgradeableHeroes.random(lootRng)
                    val newLvl = rec.heroUpgradeLevel(chosen.name) + 1
                    LootBoxReward.HeroUpgrade(
                        hero = chosen,
                        newLevel = newLvl,
                        hpBonusPct = GameCatalog.HERO_UPGRADE_HP_PCT,
                        dmgBonusPct = GameCatalog.HERO_UPGRADE_DMG_PCT,
                        spdBonusPct = GameCatalog.HERO_UPGRADE_SPD_PCT,
                        atkSpdBonusPct = GameCatalog.HERO_UPGRADE_ATK_PCT,
                    )
                }
            }
            lockedWeapons.isNotEmpty() -> LootBoxReward.WeaponUnlock(lockedWeapons.random(lootRng))
            else -> return
        }

        val ok = when (reward) {
            is LootBoxReward.HeroUnlock -> recordsStore.openLootBox(cost = cost, unlockHeroId = reward.hero.name)
            is LootBoxReward.WeaponUnlock -> recordsStore.openLootBox(cost = cost, unlockWeaponId = reward.weapon.name)
            is LootBoxReward.HeroUpgrade -> recordsStore.openLootBox(
                cost = cost,
                upgradeHeroId = reward.hero.name,
                maxStatLevel = GameCatalog.MAX_HERO_STAT_LEVEL,
            )
        }
        if (ok) {
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
            _pendingLootReward.value = reward
        }
    }

    fun clearLootReward() {
        _pendingLootReward.value = null
    }

    fun equipHeroFromLoot(hero: HeroType) {
        engine.selectHero(hero)
        _pendingLootReward.value = null
    }

    fun unlockRelic(relic: RelicDef) {
        val rec = recordsStore.records.value
        if (relic.id in rec.unlockedRelics || rec.silver < relic.unlockCost) return
        if (recordsStore.unlockRelic(relic.id, relic.unlockCost)) {
            soundEngine.play(SoundEngine.Sfx.BUY, 0.68f)
            engine.showToast("UNLOCKED ${relic.name.uppercase()}!")
        }
    }

    fun setControlMode(mode: String) {
        engine.controlMode = mode
        engine.pushHudSnapshot()
        recordsStore.setControlMode(mode)
    }

    fun setScreenShakeEnabled(enabled: Boolean) {
        engine.screenShakeEnabled = enabled
        engine.pushHudSnapshot()
        recordsStore.setScreenShakeEnabled(enabled)
    }

    fun setShowKeyHints(enabled: Boolean) {
        engine.showKeyHints = enabled
        engine.pushHudSnapshot()
        recordsStore.setShowKeyHints(enabled)
    }

    fun setJoystickFixed(fixed: Boolean) {
        engine.joystickFixed = fixed
        engine.pushHudSnapshot()
        recordsStore.setJoystickFixed(fixed)
    }

    fun setAutoAim(enabled: Boolean) {
        engine.autoAim = enabled
        engine.pushHudSnapshot()
        recordsStore.setAutoAim(enabled)
    }

    fun toggleDailyChallenge() {
        engine.toggleDailyChallenge()
    }

    fun claimDailyQuest(quest: DailyQuestDef) {
        val dayKey = DailyAndCodex.currentDayKey()
        if (recordsStore.claimDailyQuest(dayKey, quest.id, quest.metric, quest.target, quest.rewardSilver)) {
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
            engine.showToast("+${quest.rewardSilver} SILVER CLAIMED!")
        }
    }

    fun release() {
        discordPresence.close()
        soundEngine.release()
    }
}

fun main(args: Array<String>) {
    val autoCloseSeconds = args.firstOrNull { it.startsWith("--smoke-seconds=") }
        ?.substringAfter('=')
        ?.toLongOrNull()

    application {
        val windowIcon = remember { DesktopResources.loadPainter("images/nexi_app_icon.png") }
        var controller by remember { mutableStateOf<DesktopGameController?>(null) }
        var displayFont by remember { mutableStateOf<FontFamily>(FontFamily.SansSerif) }
        var bodyFont by remember { mutableStateOf<FontFamily>(FontFamily.SansSerif) }
        var bannerPainter by remember { mutableStateOf<Painter?>(null) }
        var loadProgress by remember { mutableFloatStateOf(0.08f) }
        var loadStage by remember { mutableStateOf("Starting Nexi's Playground...") }
        var showLoadingScreen by remember { mutableStateOf(true) }

        val windowState = rememberWindowState(
            width = 1280.dp,
            height = 720.dp,
            position = WindowPosition(Alignment.Center),
        )

        var showMinimap by remember { mutableStateOf(true) }
        var showPauseSettingsDialog by remember { mutableStateOf(false) }
        var mouseAimPos by remember { mutableStateOf<Offset?>(null) }
        val pressedMoveKeys = remember { mutableSetOf<Key>() }
        val heldActionKeys = remember { mutableSetOf<Key>() }

        LaunchedEffect(Unit) {
            loadStage = "Loading fonts & arena artwork..."
            loadProgress = 0.28f
            val loadedDisplay = withContext(Dispatchers.IO) { DesktopResources.loadDisplayFont() }
            val loadedBody = withContext(Dispatchers.IO) { DesktopResources.loadBodyFont() }
            val loadedBanner = withContext(Dispatchers.IO) { DesktopResources.loadPainter("images/img_nexi_banner.jpg") }
            displayFont = loadedDisplay
            bodyFont = loadedBody
            bannerPainter = loadedBanner

            loadStage = "Loading heroes, weapons & saved progress..."
            loadProgress = 0.64f
            val createdController = withContext(Dispatchers.Default) { DesktopGameController() }
            controller = createdController

            loadStage = "Warming up audio & Discord Rich Presence..."
            loadProgress = 0.92f
            delay(320L)

            loadStage = "Ready!"
            loadProgress = 1.0f
            delay(260L)
            showLoadingScreen = false
        }

        fun pushMoveVector() {
            val active = controller ?: return
            var mx = 0f
            var mz = 0f
            if (Key.W in pressedMoveKeys || Key.DirectionUp in pressedMoveKeys) mz -= 1f
            if (Key.S in pressedMoveKeys || Key.DirectionDown in pressedMoveKeys) mz += 1f
            if (Key.A in pressedMoveKeys || Key.DirectionLeft in pressedMoveKeys) mx -= 1f
            if (Key.D in pressedMoveKeys || Key.DirectionRight in pressedMoveKeys) mx += 1f
            val len = hypot(mx, mz)
            if (len > 1f) {
                mx /= len
                mz /= len
            }
            active.engine.moveInputX = mx
            active.engine.moveInputZ = mz
        }

        fun clearAllInputs() {
            pressedMoveKeys.clear()
            heldActionKeys.clear()
            mouseAimPos = null
            controller?.engine?.apply {
                moveInputX = 0f
                moveInputZ = 0f
                manualAimHeld = false
                mouseAimActive = false
            }
        }

        fun toggleFullscreen() {
            windowState.placement = if (windowState.placement == WindowPlacement.Fullscreen) {
                WindowPlacement.Floating
            } else {
                WindowPlacement.Fullscreen
            }
        }

        fun handlePreviewKey(event: KeyEvent): Boolean {
            if (event.type == KeyEventType.KeyDown && event.key == Key.F11) {
                if (heldActionKeys.add(Key.F11)) {
                    toggleFullscreen()
                }
                return true
            }
            val active = controller ?: return false
            if (showLoadingScreen) return false
            val hud = active.engine.hudState.value
            val key = event.key

            if (event.type == KeyEventType.KeyUp) {
                heldActionKeys.remove(key)
                if (pressedMoveKeys.remove(key)) {
                    pushMoveVector()
                    return true
                }
                return false
            }

            if (event.type != KeyEventType.KeyDown) return false

            val isMoveKey = key == Key.W || key == Key.A || key == Key.S || key == Key.D ||
                key == Key.DirectionUp || key == Key.DirectionDown ||
                key == Key.DirectionLeft || key == Key.DirectionRight

            if (isMoveKey) {
                if (hud.screen == GameScreen.PLAYING) {
                    if (pressedMoveKeys.add(key)) {
                        pushMoveVector()
                    }
                    return true
                }
                return false
            }

            // Suppress OS key-repeat so discrete actions fire exactly once per physical key press.
            if (!heldActionKeys.add(key)) {
                return key == Key.Tab || key == Key.F11
            }

            return when (key) {
                Key.F11 -> {
                    toggleFullscreen()
                    true
                }
                Key.M -> {
                    active.toggleMusic()
                    true
                }
                Key.N -> {
                    active.engine.skipMusicTrack()
                    true
                }
                Key.K -> {
                    if (hud.screen == GameScreen.PLAYING) {
                        val next = active.engine.toggleAutoAim()
                        active.recordsStore.setAutoAim(next)
                        true
                    } else {
                        false
                    }
                }
                Key.Equals, Key.NumPadAdd -> {
                    if (hud.screen == GameScreen.PLAYING) {
                        active.engine.adjustCameraZoom(-0.85f)
                        true
                    } else {
                        false
                    }
                }
                Key.Minus, Key.NumPadSubtract -> {
                    if (hud.screen == GameScreen.PLAYING) {
                        active.engine.adjustCameraZoom(0.85f)
                        true
                    } else {
                        false
                    }
                }
                Key.Tab -> {
                    if (hud.screen != GameScreen.TITLE) {
                        showMinimap = !showMinimap
                        true
                    } else {
                        false
                    }
                }
                Key.Escape -> when {
                    showPauseSettingsDialog -> {
                        showPauseSettingsDialog = false
                        true
                    }
                    hud.screen == GameScreen.PLAYING -> {
                        active.engine.pauseGame()
                        true
                    }
                    hud.screen == GameScreen.PAUSED -> {
                        active.engine.resumeGame()
                        true
                    }
                    hud.screen == GameScreen.GAME_OVER || hud.screen == GameScreen.VICTORY -> {
                        active.engine.returnToTitle()
                        true
                    }
                    else -> false
                }
                Key.P -> when (hud.screen) {
                    GameScreen.PLAYING -> {
                        active.engine.pauseGame()
                        true
                    }
                    GameScreen.PAUSED -> {
                        showPauseSettingsDialog = false
                        active.engine.resumeGame()
                        true
                    }
                    else -> false
                }
                Key.Spacebar -> when (hud.screen) {
                    GameScreen.PLAYING -> {
                        active.engine.triggerDash()
                        true
                    }
                    GameScreen.SHOP -> {
                        active.engine.startNextWaveFromShop()
                        true
                    }
                    GameScreen.PAUSED -> {
                        showPauseSettingsDialog = false
                        active.engine.resumeGame()
                        true
                    }
                    GameScreen.GAME_OVER, GameScreen.VICTORY -> {
                        active.engine.startNewRun(hud.hero)
                        true
                    }
                    else -> false
                }
                Key.ShiftLeft, Key.ShiftRight -> {
                    if (hud.screen == GameScreen.PLAYING) {
                        active.engine.triggerDash()
                        true
                    } else {
                        false
                    }
                }
                Key.E, Key.Q, Key.F -> {
                    if (hud.screen == GameScreen.PLAYING) {
                        active.engine.triggerSlam()
                        true
                    } else {
                        false
                    }
                }
                Key.One, Key.NumPad1 -> when (hud.screen) {
                    GameScreen.LEVEL_UP, GameScreen.SHRINE_BLESSING -> {
                        hud.draftChoices.getOrNull(0)?.let { active.engine.selectDraftCard(it) }
                        true
                    }
                    GameScreen.SHOP -> {
                        hud.shopOffers.getOrNull(0)?.let { active.engine.buyShopOffer(it.id) }
                        true
                    }
                    else -> false
                }
                Key.Two, Key.NumPad2 -> when (hud.screen) {
                    GameScreen.LEVEL_UP, GameScreen.SHRINE_BLESSING -> {
                        hud.draftChoices.getOrNull(1)?.let { active.engine.selectDraftCard(it) }
                        true
                    }
                    GameScreen.SHOP -> {
                        hud.shopOffers.getOrNull(1)?.let { active.engine.buyShopOffer(it.id) }
                        true
                    }
                    else -> false
                }
                Key.Three, Key.NumPad3 -> when (hud.screen) {
                    GameScreen.LEVEL_UP, GameScreen.SHRINE_BLESSING -> {
                        hud.draftChoices.getOrNull(2)?.let { active.engine.selectDraftCard(it) }
                        true
                    }
                    GameScreen.SHOP -> {
                        hud.shopOffers.getOrNull(2)?.let { active.engine.buyShopOffer(it.id) }
                        true
                    }
                    else -> false
                }
                Key.Four, Key.NumPad4 -> {
                    if (hud.screen == GameScreen.SHOP) {
                        hud.shopOffers.getOrNull(3)?.let { active.engine.buyShopOffer(it.id) }
                        true
                    } else {
                        false
                    }
                }
                Key.Five, Key.NumPad5 -> {
                    if (hud.screen == GameScreen.SHOP) {
                        hud.shopOffers.getOrNull(4)?.let { active.engine.buyShopOffer(it.id) }
                        true
                    } else {
                        false
                    }
                }
                Key.Six, Key.NumPad6 -> {
                    if (hud.screen == GameScreen.SHOP) {
                        hud.shopOffers.getOrNull(5)?.let { active.engine.buyShopOffer(it.id) }
                        true
                    } else {
                        false
                    }
                }
                Key.R -> when (hud.screen) {
                    GameScreen.SHOP -> {
                        active.engine.rerollShop()
                        true
                    }
                    GameScreen.PAUSED -> {
                        showPauseSettingsDialog = false
                        active.engine.startNewRun(hud.hero)
                        true
                    }
                    GameScreen.GAME_OVER, GameScreen.VICTORY -> {
                        active.engine.startNewRun(hud.hero)
                        true
                    }
                    else -> false
                }
                Key.H -> when (hud.screen) {
                    GameScreen.PAUSED -> {
                        showPauseSettingsDialog = false
                        active.engine.returnToTitle()
                        true
                    }
                    GameScreen.GAME_OVER, GameScreen.VICTORY -> {
                        active.engine.returnToTitle()
                        true
                    }
                    else -> false
                }
                Key.Enter, Key.NumPadEnter -> when (hud.screen) {
                    GameScreen.TITLE -> {
                        active.engine.startNewRun(hud.hero)
                        true
                    }
                    GameScreen.SHOP -> {
                        active.engine.startNextWaveFromShop()
                        true
                    }
                    GameScreen.PAUSED -> {
                        showPauseSettingsDialog = false
                        active.engine.resumeGame()
                        true
                    }
                    GameScreen.GAME_OVER, GameScreen.VICTORY -> {
                        active.engine.startNewRun(hud.hero)
                        true
                    }
                    else -> false
                }
                Key.Zero, Key.NumPad0 -> {
                    if (hud.screen == GameScreen.PLAYING) {
                        active.engine.resetCameraZoom()
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }

        if (autoCloseSeconds != null && autoCloseSeconds > 0L) {
            LaunchedEffect(autoCloseSeconds) {
                delay(autoCloseSeconds * 1000L)
                val active = controller
                println("NEXI_DESKTOP_SMOKE_OK savePath=${active?.recordsStore?.savePath} track=${active?.soundEngine?.currentTrackName}")
                active?.release()
                exitApplication()
            }
        }

        DisposableEffect(Unit) {
            onDispose { controller?.release() }
        }

        Window(
            onCloseRequest = {
                controller?.release()
                exitApplication()
            },
            state = windowState,
            title = "Nexi's Playground",
            icon = windowIcon,
            resizable = true,
            onPreviewKeyEvent = ::handlePreviewKey,
        ) {
            // Enforce comfortable minimum window size and reset all inputs on focus loss.
            DisposableEffect(window) {
                window.minimumSize = Dimension(960, 540)
                val focusListener = object : WindowFocusListener {
                    override fun windowGainedFocus(e: WindowEvent?) = Unit
                    override fun windowLostFocus(e: WindowEvent?) {
                        clearAllInputs()
                    }
                }
                window.addWindowFocusListener(focusListener)
                onDispose { window.removeWindowFocusListener(focusListener) }
            }

            MyApplicationTheme(
                displayFont = displayFont,
                bodyFont = bodyFont,
            ) {
                Box(modifier = Modifier.fillMaxSize().background(NightPlum)) {
                    val activeController = controller
                    if (activeController != null) {
                        NexisDesktopContent(
                            controller = activeController,
                            showMinimap = showMinimap,
                            isFullscreen = windowState.placement == WindowPlacement.Fullscreen,
                            onToggleFullscreen = ::toggleFullscreen,
                            showPauseSettingsDialog = showPauseSettingsDialog,
                            onShowPauseSettingsDialogChange = { showPauseSettingsDialog = it },
                            mouseAimPos = mouseAimPos,
                            onMouseAimChanged = { mouseAimPos = it },
                            onClearMoveKeys = {
                                pressedMoveKeys.clear()
                                activeController.engine.moveInputX = 0f
                                activeController.engine.moveInputZ = 0f
                                activeController.engine.manualAimHeld = false
                                activeController.engine.mouseAimActive = false
                                mouseAimPos = null
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = showLoadingScreen || activeController == null,
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(380)),
                    ) {
                        DesktopLoadingScreen(
                            iconPainter = windowIcon,
                            bannerPainter = bannerPainter,
                            progress = loadProgress,
                            stageText = loadStage,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopLoadingScreen(
    iconPainter: Painter?,
    bannerPainter: Painter?,
    progress: Float,
    stageText: String,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
    )
    val transition = rememberInfiniteTransition()
    val spinDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
    )
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ObsidianVoid, NightPlum, Color(0xFF140D28)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bannerPainter != null) {
            Image(
                painter = bannerPainter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.16f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x99120A24), Color(0xEE090612)),
                            radius = 900f,
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(138.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                NexiCyan.copy(alpha = 0.28f * pulse),
                                Color.Transparent,
                            ),
                        ),
                        radius = size.minDimension * 0.52f,
                    )
                    rotate(spinDeg) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    NexiCyan,
                                    AmberGold,
                                    Color.Transparent,
                                    NexiCyan,
                                ),
                            ),
                            startAngle = 0f,
                            sweepAngle = 250f,
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                if (iconPainter != null) {
                    Image(
                        painter = iconPainter,
                        contentDescription = "Nexi's Playground",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(22.dp)),
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = GlassDeep,
                        border = BorderStroke(1.5.dp, NexiCyan),
                        modifier = Modifier.size(96.dp),
                    ) {}
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "NEXI'S PLAYGROUND",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp,
                    color = Color.White,
                ),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "ROGUELITE ARENA SURVIVAL",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = AmberGold,
                ),
            )

            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GlassDeep,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stageText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = CreamMuted,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Text(
                            text = "${(animatedProgress * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = NexiCyan,
                                fontWeight = FontWeight.Black,
                            ),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF1A1432))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(999.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(NexiCyan, Color(0xFF818CF8), AmberGold),
                                    ),
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NexisDesktopContent(
    controller: DesktopGameController,
    showMinimap: Boolean,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    showPauseSettingsDialog: Boolean,
    onShowPauseSettingsDialogChange: (Boolean) -> Unit,
    mouseAimPos: Offset?,
    onMouseAimChanged: (Offset?) -> Unit,
    onClearMoveKeys: () -> Unit,
) {
    val engine = controller.engine
    val hud by engine.hudState.collectAsState()
    val records by controller.recordsStore.records.collectAsState()
    val pendingLootReward by controller.pendingLootReward.collectAsState()
    val discordStatus by controller.discordPresence.status.collectAsState()
    val discordAppId by controller.discordPresence.clientId.collectAsState()

    val frameTickState = remember { mutableLongStateOf(0L) }

    LaunchedEffect(records) {
        engine.applyRecords(records)
    }

    LaunchedEffect(hud.screen, hud.hero, hud.difficulty, hud.wave, hud.level, hud.kills, hud.gold, hud.bossName, hud.floorThemeName) {
        controller.discordPresence.updateFromHud(hud)
    }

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

    LaunchedEffect(hud.screen) {
        if (hud.screen != GameScreen.PLAYING) {
            onClearMoveKeys()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum)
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
            },
    ) {
        if (hud.screen != GameScreen.TITLE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(hud.screen) {
                        if (hud.screen != GameScreen.PLAYING) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val pos = event.changes.firstOrNull()?.position
                                when (event.type) {
                                    PointerEventType.Move, PointerEventType.Enter -> {
                                        if (pos != null) onMouseAimChanged(pos)
                                        engine.manualAimHeld = event.buttons.isPrimaryPressed
                                    }
                                    PointerEventType.Exit -> {
                                        onMouseAimChanged(null)
                                        engine.manualAimHeld = false
                                    }
                                    PointerEventType.Press -> {
                                        if (pos != null) onMouseAimChanged(pos)
                                        engine.manualAimHeld = event.buttons.isPrimaryPressed
                                        if (event.buttons.isSecondaryPressed) {
                                            engine.triggerSlam()
                                            event.changes.forEach { it.consume() }
                                        }
                                        if (event.buttons.isTertiaryPressed) {
                                            engine.resetCameraZoom()
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                    PointerEventType.Release -> {
                                        engine.manualAimHeld = event.buttons.isPrimaryPressed
                                        if (pos != null) onMouseAimChanged(pos)
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    },
            ) {
                ArenaCanvas(
                    engine = engine,
                    frameTickProvider = { frameTickState.longValue },
                    mouseAimScreenPos = if (hud.screen == GameScreen.PLAYING) mouseAimPos else null,
                )
            }

            GameHud(
                hud = hud,
                joyOrigin = null,
                joyKnob = null,
                minimapContent = { mod ->
                    if (showMinimap) {
                        PlaygroundMinimap(engine = engine, frameTickProvider = { frameTickState.longValue }, modifier = mod)
                    }
                },
                onPause = { engine.pauseGame() },
                onToggleSound = { controller.toggleSound() },
                onToggleMusic = { controller.toggleMusic() },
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
                    lootBoxCost = controller.currentLootBoxCost(records),
                    pendingLootReward = pendingLootReward,
                    soundEnabled = hud.soundEnabled,
                    musicEnabled = hud.musicEnabled,
                    onSelectHero = { engine.selectHero(it) },
                    onOpenLootBox = { controller.openLootBox() },
                    onEquipHeroFromLoot = { controller.equipHeroFromLoot(it) },
                    onClearLootReward = { controller.clearLootReward() },
                    onUnlockRelic = { controller.unlockRelic(it) },
                    onSelectDifficulty = { controller.selectDifficulty(it) },
                    onBuyMetaUpgrade = { controller.buyMetaUpgrade(it) },
                    onPlay = { engine.startNewRun(hud.hero) },
                    onToggleSound = { controller.toggleSound() },
                    onToggleMusic = { controller.toggleMusic() },
                    onSetControlMode = { controller.setControlMode(it) },
                    onSetScreenShake = { controller.setScreenShakeEnabled(it) },
                    onSetShowKeyHints = { controller.setShowKeyHints(it) },
                    onSetJoystickFixed = { controller.setJoystickFixed(it) },
                    onSetAutoAim = { controller.setAutoAim(it) },
                    dailyChallengeEnabled = hud.dailyChallengeActive,
                    onToggleDailyChallenge = { controller.toggleDailyChallenge() },
                    onClaimDailyQuest = { controller.claimDailyQuest(it) },
                    discordStatus = discordStatus,
                    discordAppId = discordAppId,
                    onSaveDiscordAppId = { controller.discordPresence.saveClientId(it) },
                    isFullscreen = isFullscreen,
                    onToggleFullscreen = onToggleFullscreen,
                )
            }

            GameScreen.LEVEL_UP -> {
                DraftOverlay(
                    title = hud.draftTitle,
                    subtitle = hud.draftSubtitle,
                    choices = hud.draftChoices,
                    accent = AmberGold,
                    onPick = { engine.selectDraftCard(it) },
                    showKeyHints = hud.controlMode == "pc" || hud.showKeyHints,
                )
            }

            GameScreen.SHRINE_BLESSING -> {
                DraftOverlay(
                    title = hud.draftTitle,
                    subtitle = hud.draftSubtitle,
                    choices = hud.draftChoices,
                    accent = NexiCyan,
                    onPick = { engine.selectDraftCard(it) },
                    showKeyHints = hud.controlMode == "pc" || hud.showKeyHints,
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
                    onOpenSettings = { onShowPauseSettingsDialogChange(true) },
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
                onSetControlMode = { controller.setControlMode(it) },
                onSetScreenShake = { controller.setScreenShakeEnabled(it) },
                onSetShowKeyHints = { controller.setShowKeyHints(it) },
                onSetJoystickFixed = { controller.setJoystickFixed(it) },
                onSetAutoAim = { controller.setAutoAim(it) },
                onToggleSound = { controller.toggleSound() },
                onToggleMusic = { controller.toggleMusic() },
                onSelectDifficulty = { controller.selectDifficulty(it) },
                discordStatus = discordStatus,
                discordAppId = discordAppId,
                onSaveDiscordAppId = { controller.discordPresence.saveClientId(it) },
                isFullscreen = isFullscreen,
                onToggleFullscreen = onToggleFullscreen,
                onDismiss = { onShowPauseSettingsDialogChange(false) },
            )
        }
    }
}
