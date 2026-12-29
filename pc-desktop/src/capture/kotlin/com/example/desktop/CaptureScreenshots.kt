package com.example.desktop

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import com.example.audio.NoOpPcmAudioSinkFactory
import com.example.audio.SoundEngine
import com.example.data.PlayerRecords
import com.example.game.ArenaCanvas
import com.example.game.GameCatalog
import com.example.game.GameEngine
import com.example.game.GameScreen
import com.example.game.HeroType
import com.example.game.PlaygroundMinimap
import com.example.game.WeaponType
import com.example.ui.DraftOverlay
import com.example.ui.EndRunOverlay
import com.example.ui.GameHud
import com.example.ui.ShopScreen
import com.example.ui.TitleScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.MyApplicationTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private fun renderToPng(file: File, nanoTime: Long, content: @androidx.compose.runtime.Composable () -> Unit) {
    val scene = ImageComposeScene(width = 1280, height = 720, density = Density(1f), content = content)
    try {
        // Render twice so layout, text measurement, and animations settle crisply.
        scene.render(nanoTime)
        val image = scene.render(nanoTime + 16_666_666L)
        val bytes = image.encodeToData(EncodedImageFormat.PNG)?.bytes
            ?: error("Failed to encode PNG for ${file.name}")
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        println("SAVED_SCREENSHOT ${file.absolutePath} (${bytes.size} bytes)")
    } finally {
        scene.close()
    }
}

fun main(args: Array<String>) {
    val outDir = File(args.firstOrNull() ?: error("Output directory argument required"))
    outDir.mkdirs()

    val displayFont = DesktopResources.loadDisplayFont()
    val bodyFont = DesktopResources.loadBodyFont()
    val bannerPainter = DesktopResources.loadPainter("images/img_nexi_banner.jpg")

    val soundEngine = SoundEngine(sinkFactory = NoOpPcmAudioSinkFactory)
    val engine = GameEngine(
        soundEngine = soundEngine,
        onRunEnded = { _, _, _, _ -> },
        onCrateBroken = { _ -> },
        onTrophyUnlocked = { _, _ -> },
    )
    val sampleRecords = PlayerRecords(
        bestWave = 8,
        bestKills = 412,
        bestCombo = 47,
        silver = 380,
        cratesBroken = 24,
        metaHp = 2,
        metaDmg = 2,
        metaSpd = 1,
        metaGold = 1,
        trophies = setOf("first_blood", "wave5", "crate10"),
        soundEnabled = true,
        musicEnabled = true,
        difficultyId = "normal",
    )
    engine.applyRecords(sampleRecords)

    // 1. Title Screen (1280x720 desktop widescreen)
    renderToPng(File(outDir, "title_screen.png"), 1_000_000_000L) {
        val hud by engine.hudState.collectAsState()
        MyApplicationTheme(displayFont = displayFont, bodyFont = bodyFont) {
            TitleScreen(
                selectedHero = hud.hero,
                difficulty = hud.difficulty,
                records = sampleRecords,
                soundEnabled = hud.soundEnabled,
                musicEnabled = hud.musicEnabled,
                onSelectHero = {},
                onSelectDifficulty = {},
                onBuyMetaUpgrade = {},
                onPlay = {},
                onToggleSound = {},
                onToggleMusic = {},
                bannerPainter = bannerPainter,
                isDesktopMode = true,
            )
        }
    }

    // Step real gameplay so arena, enemies, gems, weapons, XP, and combat texts are live.
    engine.startNewRun(HeroType.entries.first())
    engine.upgradeOrAddWeapon(WeaponType.SLINGSHOT)
    engine.upgradeOrAddWeapon(WeaponType.AURA)
    engine.upgradeOrAddPassive("might")
    engine.upgradeOrAddPassive("haste")
    engine.gold = 95
    engine.setAimDirection(1.0f, -0.35f)
    repeat(320) { step ->
        val angle = step * 0.03f
        engine.setMoveInput(cos(angle) * 0.65f, sin(angle) * 0.45f)
        engine.update(1f / 60f)
        if (engine.screen == GameScreen.LEVEL_UP) {
            engine.chooseDraftCard(0)
        }
    }
    engine.pushHudSnapshot()

    // 2. Active Gameplay HUD
    renderToPng(File(outDir, "gameplay_hud.png"), 2_000_000_000L) {
        val hud by engine.hudState.collectAsState()
        MyApplicationTheme(displayFont = displayFont, bodyFont = bodyFont) {
            ArenaCanvas(
                engine = engine,
                frameTick = 320L,
                mouseAimScreenPos = Offset(860f, 285f),
            )
            GameHud(
                hud = hud,
                joyOrigin = null,
                joyKnob = null,
                minimapContent = { mod -> PlaygroundMinimap(engine = engine, frameTick = 320L, modifier = mod) },
                onPause = {},
                onToggleSound = {},
                onToggleMusic = {},
                onNextTrack = {},
                onDash = {},
                onSlam = {},
                isDesktopMode = true,
                showMinimap = true,
            )
        }
    }

    // 3. Level-Up Draft (showcase Evolution + Weapon Upgrade + Passive synergy!)
    repeat(4) { engine.upgradeOrAddWeapon(WeaponType.BAT) }
    val draftRng = Random(42)
    engine.draftTitle = "LEVEL UP!"
    engine.draftSubtitle = "Level ${engine.level + 1} — choose 1 upgrade"
    engine.draftChoices = GameCatalog.buildLevelUpDraft(
        weapons = engine.weapons,
        ownedPassives = engine.ownedPassives,
        ownedRelicIds = engine.ownedRelics.map { it.id }.toSet(),
        rng = draftRng,
    )
    engine.screen = GameScreen.LEVEL_UP
    engine.pushHudSnapshot()
    renderToPng(File(outDir, "level_up_draft.png"), 3_000_000_000L) {
        val hud by engine.hudState.collectAsState()
        MyApplicationTheme(displayFont = displayFont, bodyFont = bodyFont) {
            ArenaCanvas(engine = engine, frameTick = 321L)
            GameHud(
                hud = hud,
                joyOrigin = null,
                joyKnob = null,
                minimapContent = { mod -> PlaygroundMinimap(engine = engine, frameTick = 321L, modifier = mod) },
                onPause = {},
                onToggleSound = {},
                onToggleMusic = {},
                onNextTrack = {},
                onDash = {},
                onSlam = {},
                isDesktopMode = true,
                showMinimap = true,
            )
            DraftOverlay(
                title = hud.draftTitle,
                subtitle = hud.draftSubtitle,
                choices = hud.draftChoices,
                accent = AmberGold,
                onPick = {},
                rerollsLeft = hud.rerollsLeft,
                onReroll = {},
                isDesktopMode = true,
            )
        }
    }

    // 4. Wave Shop
    engine.gold = 220
    var offerId = 9000
    engine.shopOffers = GameCatalog.generateShopOffers(
        weapons = engine.weapons,
        ownedRelicIds = engine.ownedRelics.map { it.id }.toSet(),
        ownedPassives = engine.ownedPassives,
        itemPurchaseCounts = emptyMap(),
        weaponPurchaseCounts = emptyMap(),
        wave = 3,
        nextOfferId = { offerId++ },
        rng = Random(77),
    )
    engine.screen = GameScreen.SHOP
    engine.pushHudSnapshot()
    renderToPng(File(outDir, "wave_shop.png"), 4_000_000_000L) {
        val hud by engine.hudState.collectAsState()
        MyApplicationTheme(displayFont = displayFont, bodyFont = bodyFont) {
            ArenaCanvas(engine = engine, frameTick = 322L)
            ShopScreen(
                hud = hud,
                onBuy = {},
                onReroll = {},
                onSellWeapon = {},
                onNextWave = {},
                isDesktopMode = true,
            )
        }
    }

    // 5. End-Run Breakdown (bonus verification!)
    engine.evolveWeapon(WeaponType.BAT)
    engine.screen = GameScreen.VICTORY
    engine.pushHudSnapshot()
    renderToPng(File(outDir, "end_run_overlay.png"), 5_000_000_000L) {
        val hud by engine.hudState.collectAsState()
        MyApplicationTheme(displayFont = displayFont, bodyFont = bodyFont) {
            ArenaCanvas(engine = engine, frameTick = 323L)
            EndRunOverlay(
                hud = hud,
                onRetry = {},
                onHome = {},
                onEndless = {},
                isDesktopMode = true,
            )
        }
    }

    soundEngine.release()
}
