package com.example.game

import com.example.audio.SoundEngine
import com.example.data.PlayerRecords
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core randomly generated world simulation for Nexi's Playground:
 * procedural rooms & walls, biomes, jump pads, teleporters, shrines,
 * dual Dash/Slam abilities, shield charges, 31 monsters, bosses, trophies & silver meta.
 */
enum class HeroAction { NONE, MELEE, SHOOT, CAST, ABILITY }

class GameEngine(
    internal val soundEngine: SoundEngine,
    private val onRunEnded: (wave: Int, kills: Int, maxCombo: Int, silverEarned: Int) -> Unit,
    private val onCrateBroken: (newTotal: Int) -> Unit,
    private val onTrophyUnlocked: (id: String, rewardSilver: Int) -> Unit,
    private val onProgressSync: (kills: Int, elites: Int, crates: Int, synergies: Int, maxFloor: Int, monsterKills: Map<String, Int>) -> Unit = { _, _, _, _, _, _ -> },
) {
    val rng = Random(System.currentTimeMillis())

    var screen: GameScreen = GameScreen.TITLE
    var hero: HeroType = HeroType.NEXI
    var difficulty: Difficulty = Difficulty.NORMAL
    var records: PlayerRecords = PlayerRecords()
    var stats: PlayerStats = hero.bonusStats

    // Player physics state (world units -50..50)
    var playerX = 0f
    var playerZ = 0f
    var playerVx = 0f
    var playerVz = 0f
    var playerFacing = 0f // atan2(vx, vz)
    val playerR = 0.72f
    var playerHp = 110f
    var shield = 0
    var shieldTimer = 0f
    var hurtTimer = 0f
    var playerStunTimer = 0f
    var jumpTimer = 0f
    val jumpDur = 0.44f
    var jumpY = 0f
    var jumpPadCd = 0f
    var tpCd = 0f
    var walkPhase = 0f
    var playerMoveBlend = 0f
    var playerAttackTimer = 0f
    var playerAttackAngle = 0f
    var playerSlamAnim = 0f
    var heroAction: HeroAction = HeroAction.NONE
    var heroActionAccentHex: Long = 0xFF2CE8F5L
    var heroSwingSign: Float = 1f
    var heroRecoilAnim: Float = 0f
    var heroCastAnim: Float = 0f
    var dailyChallengeEnabled: Boolean = false
    var activeDailyModifier: DailyModifier? = null
    internal var currentDamageSourceKey: String? = null
    internal val weaponDamageDealt: MutableMap<String, Float> = HashMap()
    internal val runMonsterKills: MutableMap<String, Int> = HashMap()
    var synergyCount: Int = 0
    var elitesDefeatedThisRun: Int = 0
    var cratesBrokenThisRun: Int = 0
    private var stepDustTimer = 0f

    // Dual abilities: Hero Signature Ability & DASH
    var slamCd = 0f
    var dashCd = 0f
    val dashBaseCd = 2.2f
    var dashTimer = 0f
    val dashDur = 0.17f
    var dashDirX = 0f
    var dashDirZ = 1f
    var speedBoostTimer = 0f

    // Camera & juice
    var camX = 0f
    var camZ = 0f
    var cameraZoom = 1.0f
    var targetCameraZoom = 1.0f
    var shakeMag = 0f
    var hitstopTimer = 0f
    var worldTime = 0f

    // Input vector from virtual joystick or PC keyboard (-1..1)
    var moveInputX = 0f
    var moveInputZ = 0f

    // Platform & control settings
    var controlMode = "mobile" // "mobile" or "pc"
    var screenShakeEnabled = true
    var showKeyHints = true
    var joystickFixed = false
    var autoAim = true

    // PC mouse cursor aiming state (updated from ArenaCanvas + desktop pointer events)
    var mouseAimActive = false
    var mouseAimAngle = 0f
    var manualAimHeld = false

    // Wave / Tower Floor & progression
    var wave = 1
    var waveTime = 60f
    var waveSpawnWindowTimer = 0f
    var runElapsedTime = 0f
    var spawnTimer = 0.25f
    var bossSpawned = false
    var eliteWaveSpawned = false
    var midEventTriggered = false

    // Tower Floor structure: Center Spawn Portal at (0, 0)
    val centerPortal = CenterPortal()
    var stageWave = 1
    var stageWavesCleared = 0
    var stageWaveIntermission = 0f
    var floorCleared = false
    var floorAscendGraceTimer = 0f
    var currentFloorTheme: FloorTheme = PlaygroundWorld.floorTheme(1)
    private var portalLockNoticeCd = 0f
    private var waveShopPending = false

    fun isBossFloorLocked(): Boolean {
        if (wave % 5 != 0) return false
        if (!bossSpawned) return true
        return enemies.any { it.isBoss && !it.dead }
    }

    /** Middle portal stays sealed until all 5 waves on the current floor are cleared (and any floor boss defeated). */
    fun isPortalLocked(): Boolean =
        stageWavesCleared < PlaygroundWorld.WAVES_PER_STAGE || isBossFloorLocked()

    // Temporary world power-up timers
    var frenzyTimer = 0f
    var giantTimer = 0f
    var globalFreezeTimer = 0f

    // Relic passive/active runtime state
    val ownedRelics = ArrayList<RelicDef>()
    var phoenixUsed = false
    var stormRelicTimer = 2.0f
    var meteorRelicTimer = 3.0f
    var gravityRelicTimer = 4.0f
    var venomRelicCd = 0f
    var prismRelicCd = 0f
    var chaliceKillCounter = 0

    // 2.5D Teleportation animation state (linked teleporters & center portal floor warps)
    val teleportBeams = ArrayList<TeleportBeamEffect>()
    var tpAnimPhase = 0 // 0 = idle, 1 = departing (beam-out), 2 = arriving (beam-in)
    var tpAnimTimer = 0f
    var tpAnimDuration = 0.65f
    var tpAnimColorHex = 0xFF2CE8F5L
    private var tpTargetX = 0f
    private var tpTargetZ = 0f
    private var tpPendingAscendShop = false
    internal val collisionOut = PlaygroundWorld.Vec2Out()

    fun hasRelic(id: String): Boolean = ownedRelics.any { it.id == id }

    fun grantRelic(relic: RelicDef): Boolean {
        if (hasRelic(relic.id)) return false
        ownedRelics.add(relic)
        when (relic.id) {
            "clover" -> stats = stats.copy(luck = stats.luck + 0.18f)
            "chalice" -> stats = stats.copy(lifeSteal = (stats.lifeSteal + 0.03f).coerceAtMost(0.18f))
            "overclock" -> stats = stats.copy(slamCdMult = stats.slamCdMult * 0.88f, dashCdMult = stats.dashCdMult * 0.88f)
            "blood_fang" -> stats = stats.copy(critDmg = stats.critDmg + 0.25f)
            "wind_anklet" -> stats = stats.copy(dashCdMult = stats.dashCdMult * 0.86f)
            "aegis_core" -> {
                stats = stats.copy(maxShield = stats.maxShield + 1)
                shield += 1
            }
            "medkit" -> {
                stats = stats.copy(maxHp = stats.maxHp + 25f, hpRegen = stats.hpRegen + 1.5f)
                playerHp = min(stats.maxHp, playerHp + 25f)
            }
            "golden_dice" -> stats = stats.copy(luck = stats.luck + 0.25f)
            "sun_dial" -> stats = stats.copy(slamCdMult = stats.slamCdMult * 0.90f)
            else -> Unit
        }
        if (ownedRelics.size >= 4) tryUnlockTrophy("relics")
        soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
        rings.add(ShockRing(playerX, playerZ, 4.4f, relic.colorHex, 0.38f, 0.38f))
        spawnParticles(playerX, 1.2f, playerZ, relic.colorHex, 14)
        showToast("RELIC: ${relic.name}!")
        pushHudSnapshot()
        return true
    }

    fun currentWaveProgress(): Float {
        val dur = GameCatalog.stageSubWaveDuration(wave, stageWave).coerceAtLeast(1f)
        return (1f - (waveTime / dur)).coerceIn(0f, 1f)
    }

    fun currentThreatMultiplier(): Float {
        val waveIdx = (wave - 1).coerceAtLeast(0)
        return 1f + waveIdx * 0.25f + (runElapsedTime / 90f) * 0.25f + currentWaveProgress() * 0.20f
    }

    fun maxActiveEnemies(): Int = (70 + wave * 12).coerceAtMost(180)

    fun currentBiomeName(): String = PlaygroundWorld.currentBiomeName(playerX, playerZ)

    fun effectiveDmgMult(): Float {
        var m = stats.dmgMult
        when (currentBiomeName()) {
            "Lava Foundry" -> m += 0.14f
            "Void Rift" -> m += 0.16f
        }
        if (hasRelic("titan_knuckle")) m += 0.10f
        if (giantTimer > 0f) m += 0.30f
        return m
    }

    fun effectiveAtkSpd(): Float {
        var a = stats.atkSpd
        if (currentBiomeName() == "Neon Arcade") a += 0.14f
        if (hasRelic("overclock")) a += 0.08f
        if (hasRelic("war_drum")) a += 0.06f
        if (frenzyTimer > 0f) a *= 1.45f
        return a.coerceAtMost(2.65f)
    }

    fun effectiveMoveSpeed(): Float {
        var s = stats.speed
        when (currentBiomeName()) {
            "Ember Vault" -> s *= 1.12f
            "Solar Dunes" -> s *= 1.10f
        }
        if (hasRelic("wind_anklet")) s *= 1.12f
        if (frenzyTimer > 0f) s *= 1.18f
        return s
    }

    fun effectiveCritChance(): Float {
        var c = stats.critChance
        when (currentBiomeName()) {
            "Crystal Cavern" -> c += 0.12f
            "Void Rift" -> c += 0.08f
        }
        if (hasRelic("clover")) c += 0.07f
        return c.coerceAtMost(0.65f)
    }

    fun effectiveAoe(): Float {
        var a = stats.aoe
        if (hasRelic("titan_knuckle")) a *= 1.12f
        if (giantTimer > 0f) a *= 1.28f
        return a.coerceAtMost(1.85f)
    }

    fun effectiveKnockback(): Float {
        var k = stats.knockbackMult
        if (currentBiomeName() == "North Citadel") k += 0.15f
        if (hasRelic("titan_knuckle")) k *= 1.22f
        if (giantTimer > 0f) k *= 1.35f
        return k
    }

    fun effectiveArmor(): Float {
        var a = stats.armor
        when (currentBiomeName()) {
            "North Citadel" -> a += 0.12f
            "Emerald Sanctum" -> a += 0.08f
        }
        if (hasRelic("thorns")) a += 0.05f
        return a.coerceAtMost(0.58f)
    }

    fun effectiveMagnet(): Float {
        var m = stats.magnet
        if (currentBiomeName() == "Ember Vault") m *= 1.12f
        if (hasRelic("idol")) m *= 1.50f
        if (hasRelic("scholar_tome")) m *= 1.12f
        return m
    }

    fun effectiveXpMult(): Float =
        stats.xpMult +
            (when (currentBiomeName()) {
                "Desert Oasis" -> 0.20f
                "Starlight Spire" -> 0.25f
                else -> 0f
            }) +
            (if (hasRelic("golden_crown")) 0.25f else 0f) +
            (if (hasRelic("scholar_tome")) 0.20f else 0f)

    fun effectiveGoldMult(): Float =
        stats.goldMult +
            (when (currentBiomeName()) {
                "Desert Oasis" -> 0.20f
                "Solar Dunes" -> 0.25f
                else -> 0f
            }) +
            (if (hasRelic("idol")) 0.15f else 0f) +
            (if (hasRelic("golden_crown")) 0.25f else 0f)

    fun effectiveCdMult(): Float = when (currentBiomeName()) {
        "Neon Arcade" -> 0.90f
        "Starlight Spire" -> 0.88f
        else -> 1f
    }

    var xp = 0f
    var xpToNext = 46f
    var level = 1
    var pendingLevels = 0
    var pendingShrine = false
    var gold = 0
    var kills = 0
    var wavePendingSpawns = 0
    var combo = 0
    var maxCombo = 0
    var comboTimer = 0f
    var rerollCost = 5
    var silverBonusThisRun = 0
    var silverEarnedLastRun = 0
    var newRecord = false
    var runRecorded = false

    // Toast notification
    var toastMessage: String? = null
    var toastTimer = 0f

    // Entities
    val weapons = ArrayList<WeaponInstance>()
    val enemies = ArrayList<Enemy>()
    val projectiles = ArrayList<Projectile>()
    val gems = ArrayList<Gem>()
    val pickups = ArrayList<WorldPickup>()
    val crates = ArrayList<Crate>()
    val rings = ArrayList<ShockRing>()
    val dangerZones = ArrayList<DangerZone>()
    val bolts = ArrayList<LightningBolt>()
    val particles = ArrayList<Particle>()
    val texts = ArrayList<FloatingText>()
    var shrine: Shrine? = null

    var draftTitle = "LEVEL UP!"
    var draftSubtitle = "Choose 1 upgrade"
    var draftChoices: List<UpgradeCard> = emptyList()
    var shopOffers: List<ShopOffer> = emptyList()
    val shopItemPurchases = mutableMapOf<String, Int>()
    val weaponPurchases = mutableMapOf<WeaponType, Int>()

    private var nextId = 1
    private var hudSyncTimer = 0f
    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    fun allocId(): Int = nextId++

    fun applyRecords(rec: PlayerRecords) {
        records = rec
        difficulty = Difficulty.fromId(rec.difficultyId)
        soundEngine.enabled = rec.soundEnabled
        soundEngine.musicEnabled = rec.musicEnabled
        controlMode = rec.controlMode
        screenShakeEnabled = rec.screenShakeEnabled
        showKeyHints = rec.showKeyHints
        joystickFixed = rec.joystickFixed
        autoAim = rec.autoAim
        pushHudSnapshot()
    }

    fun selectHero(h: HeroType) {
        if (h.name !in records.unlockedHeroes) {
            showToast("Unlock ${h.displayName} from Loot Boxes!")
            soundEngine.play(SoundEngine.Sfx.CLICK, 0.4f)
            return
        }
        hero = h
        soundEngine.play(SoundEngine.Sfx.PICKUP, 0.45f)
        pushHudSnapshot()
    }

    fun selectDifficulty(diff: Difficulty) {
        difficulty = diff
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.45f)
        pushHudSnapshot()
    }

    fun toggleSound(): Boolean {
        val next = !soundEngine.enabled
        soundEngine.enabled = next
        if (next) soundEngine.play(SoundEngine.Sfx.CLICK, 0.45f)
        pushHudSnapshot()
        return next
    }

    fun toggleMusic(): Boolean {
        val next = !soundEngine.musicEnabled
        soundEngine.musicEnabled = next
        pushHudSnapshot()
        return next
    }

    fun skipMusicTrack() {
        if (!soundEngine.musicEnabled) return
        val name = soundEngine.skipToNextTrack()
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.4f)
        showToast("♫ $name")
    }

    fun toggleAutoAim(): Boolean {
        autoAim = !autoAim
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.45f)
        showToast(if (autoAim) "AIM: SMART AUTO (LMB OVERRIDES)" else "AIM: FULL MOUSE CURSOR")
        pushHudSnapshot()
        return autoAim
    }

    fun showToast(msg: String) {
        toastMessage = msg
        toastTimer = 2.0f
        pushHudSnapshot()
    }

    fun adjustCameraZoom(scrollDeltaY: Float) {
        if (scrollDeltaY == 0f) return
        val steps = kotlin.math.abs(scrollDeltaY).coerceIn(0.25f, 2.0f)
        val factor = 1f + 0.12f * steps
        targetCameraZoom = if (scrollDeltaY < 0f) {
            (targetCameraZoom * factor).coerceIn(0.55f, 1.85f)
        } else {
            (targetCameraZoom / factor).coerceIn(0.55f, 1.85f)
        }
    }

    fun resetCameraZoom() {
        targetCameraZoom = 1.0f
        showToast("CAMERA ZOOM 1.0x")
    }

    fun tryUnlockTrophy(id: String) {
        if (id in records.trophies) return
        val def = GameCatalog.trophies.firstOrNull { it.id == id } ?: return
        records = records.copy(
            trophies = records.trophies + id,
            silver = records.silver + def.rewardSilver,
        )
        onTrophyUnlocked(id, def.rewardSilver)
        soundEngine.play(SoundEngine.Sfx.SHRINE, 0.65f)
        showToast("TROPHY: ${def.name}! +${def.rewardSilver} Silver")
    }

    fun startNewRun(selectedHero: HeroType = hero) {
        hero = if (selectedHero.name in records.unlockedHeroes) selectedHero else HeroType.NEXI
        val base = GameCatalog.heroUpgradedStats(hero, records.heroUpgradeLevel(hero.name))
        val mod = if (dailyChallengeEnabled) DailyAndCodex.dailyModifierForDay() else null
        activeDailyModifier = mod
        val hpModMult = if (mod == DailyModifier.GLASS_CANNON) 0.75f else 1f
        val dmgModMult = if (mod == DailyModifier.GLASS_CANNON) 1.45f else 1f
        val spdModMult = if (mod == DailyModifier.DOUBLE_SPEED) 1.35f else 1f
        val cdModMult = if (mod == DailyModifier.TURBO_COOLDOWNS) 0.65f else 1f
        stats = base.copy(
            maxHp = base.maxHp * (1f + records.metaHp * 0.08f) * hpModMult,
            speed = base.speed * (1f + records.metaSpd * 0.05f) * spdModMult,
            dmgMult = (base.dmgMult + records.metaDmg * 0.06f) * dmgModMult,
            goldMult = base.goldMult + records.metaGold * 0.10f,
            slamCdMult = (base.slamCdMult * cdModMult).coerceAtLeast(0.35f),
            dashCdMult = (base.dashCdMult * cdModMult).coerceAtLeast(0.35f),
        )
        weaponDamageDealt.clear()
        runMonsterKills.clear()
        synergyCount = 0
        elitesDefeatedThisRun = 0
        cratesBrokenThisRun = 0
        currentDamageSourceKey = null
        playerHp = stats.maxHp
        shield = stats.maxShield
        shieldTimer = 0f
        playerX = 0f
        playerZ = 0f
        playerVx = 0f
        playerVz = 0f
        camX = 0f
        camZ = 0f
        hurtTimer = 0.8f
        jumpTimer = 0f
        jumpY = 0f
        jumpPadCd = 0f
        tpCd = 0f
        slamCd = 0f
        dashCd = 0f
        dashTimer = 0f
        speedBoostTimer = 0f
        playerMoveBlend = 0f
        playerAttackTimer = 0f
        playerSlamAnim = 0f
        heroAction = HeroAction.NONE
        heroRecoilAnim = 0f
        heroCastAnim = 0f
        heroSwingSign = 1f
        stepDustTimer = 0f
        frenzyTimer = 0f
        giantTimer = 0f
        globalFreezeTimer = 0f
        shakeMag = 0f
        hitstopTimer = 0f
        wave = 1
        stageWave = 1
        stageWavesCleared = 0
        stageWaveIntermission = 0f
        waveShopPending = false
        playerStunTimer = 0f
        runElapsedTime = 0f
        xp = 0f
        xpToNext = 46f
        level = 1
        pendingLevels = 0
        pendingShrine = false
        gold = 0
        kills = 0
        combo = 0
        maxCombo = 0
        comboTimer = 0f
        rerollCost = 5
        silverBonusThisRun = 0
        silverEarnedLastRun = 0
        newRecord = false
        runRecorded = false
        moveInputX = 0f
        moveInputZ = 0f
        manualAimHeld = false
        draftChoices = emptyList()
        shopOffers = emptyList()
        shopItemPurchases.clear()
        weaponPurchases.clear()

        weapons.clear()
        weapons.add(WeaponInstance(allocId(), hero.startingWeapon, Rarity.COMMON))
        ownedRelics.clear()
        phoenixUsed = false
        stormRelicTimer = 2.5f
        meteorRelicTimer = 3.5f
        gravityRelicTimer = 4.5f
        venomRelicCd = 0f
        prismRelicCd = 0f
        chaliceKillCounter = 0
        startWave(1)
    }

    private fun startWave(waveNum: Int, carryOver: Boolean = false) {
        wave = waveNum
        currentFloorTheme = PlaygroundWorld.floorTheme(waveNum)
        stageWave = 1
        stageWavesCleared = 0
        stageWaveIntermission = 0f
        waveTime = GameCatalog.stageSubWaveDuration(waveNum, stageWave)
        val newQuota = GameCatalog.stageSubWaveSpawnCount(waveNum, stageWave)
        val totalWaveIdx = (GameCatalog.cumulativeWaveNumber(waveNum, stageWave) - 1).coerceAtLeast(0)
        waveSpawnWindowTimer = (12f + totalWaveIdx * 1.2f).coerceAtMost(28f)
        spawnTimer = 0.20f
        bossSpawned = false
        eliteWaveSpawned = false
        midEventTriggered = false
        soundEngine.onWaveStarted(waveNum)
        soundEngine.isPlayingMusic = true

        if (carryOver) {
            // Keep surviving enemies, projectiles, gems, pickups, crates, and shrine from the floor
            wavePendingSpawns += newQuota
            if (crates.size < 12) spawnAdditionalCrates(8)
        } else {
            wavePendingSpawns = newQuota
            floorCleared = false
            floorAscendGraceTimer = 1.65f
            portalLockNoticeCd = 0f
            centerPortal.open = false
            centerPortal.charge = 0f

            // Generate a fresh random world layout for this floor!
            PlaygroundWorld.generateFloorLayout(waveNum, rng)

            // Spawn the hero just south of the Center Spawn Portal on the new themed floor
            playerX = 0f
            playerZ = 5.4f
            playerVx = 0f
            playerVz = 0f
            camX = playerX
            camZ = playerZ
            hurtTimer = max(hurtTimer, 1.45f)

            enemies.clear()
            projectiles.clear()
            gems.clear()
            pickups.clear()
            rings.clear()
            dangerZones.clear()
            bolts.clear()
            particles.clear()
            texts.clear()
            teleportBeams.clear()
            spawnWaveCrates()
            spawnShrine()

            // Extended arrival dimensional teleport animation at the Center Spawn Portal & hero landing spot
            tpAnimPhase = 2
            tpAnimDuration = 1.15f
            tpAnimTimer = 1.15f
            tpAnimColorHex = currentFloorTheme.accentHex
            tpPendingAscendShop = false
            teleportBeams.add(TeleportBeamEffect(0f, 0f, currentFloorTheme.accentHex, 1.38f, 1.38f, isArrival = true))
            teleportBeams.add(TeleportBeamEffect(playerX, playerZ, currentFloorTheme.accentHex, 1.25f, 1.25f, isArrival = true))
            rings.add(ShockRing(0f, 0f, 9.2f, currentFloorTheme.accentHex, 1.25f, 1.25f))
            rings.add(ShockRing(playerX, playerZ, 5.8f, currentFloorTheme.moteHex, 1.05f, 1.05f))
            spawnParticles(0f, 1.1f, 0f, currentFloorTheme.accentHex, 20)
            spawnParticles(playerX, 1.0f, playerZ, currentFloorTheme.moteHex, 18)
        }

        // Gentle opening scout so the full floor trickles out smoothly across 30 seconds
        val alive = enemies.count { !it.dead }
        val roomLeft = (maxActiveEnemies() - alive).coerceAtLeast(0)
        if (wavePendingSpawns > 0 && roomLeft > 0) {
            spawnEnemy(GameCatalog.pickEnemyDef(waveNum, rng))
            wavePendingSpawns--
        }

        if (hasRelic("war_drum")) {
            frenzyTimer = max(frenzyTimer, 2.0f)
            rings.add(ShockRing(playerX, playerZ, 5.2f, 0xFFF59E0BL, 0.35f, 0.35f))
        }

        val hitDamageMilestone = !carryOver && waveNum > 1
        val mobDmgMult = PlaygroundWorld.mobDamageTierMultiplier(waveNum)
        if (hitDamageMilestone) {
            rings.add(ShockRing(playerX, playerZ, 10f, 0xFFFF4D6DL, 0.65f, 0.65f))
            shakeMag = max(shakeMag, 0.45f)
            addText(playerX, 2.6f, playerZ, "MOB DMG x${"%.2f".format(mobDmgMult)}!", 0xFFFF4D6DL, 19f)
        }

        screen = GameScreen.PLAYING
        soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.50f)
        when {
            hitDamageMilestone -> showToast("FLOOR $wave • ${PlaygroundWorld.layoutName.uppercase()} • MOB DMG x${"%.2f".format(mobDmgMult)}!")
            wave % 5 == 0 -> showToast("BOSS FLOOR $wave • ${PlaygroundWorld.layoutName.uppercase()}!")
            else -> showToast("FLOOR $wave • ${PlaygroundWorld.layoutName.uppercase()} — CLEAR 5 WAVES!")
        }
        pushHudSnapshot()
    }

    /** Starts the next sub-wave (2..5) on the current Tower stage without resetting the floor. */
    private fun beginStageSubWave(subWaveNum: Int) {
        stageWave = subWaveNum.coerceIn(1, PlaygroundWorld.WAVES_PER_STAGE)
        waveTime = GameCatalog.stageSubWaveDuration(wave, stageWave)
        wavePendingSpawns = GameCatalog.stageSubWaveSpawnCount(wave, stageWave)
        val totalWaveIdx = (GameCatalog.cumulativeWaveNumber(wave, stageWave) - 1).coerceAtLeast(0)
        waveSpawnWindowTimer = (12f + totalWaveIdx * 1.2f).coerceAtMost(28f)
        spawnTimer = 0.22f
        eliteWaveSpawned = false
        midEventTriggered = false
        if (crates.size < 10) spawnAdditionalCrates(4)

        val alive = enemies.count { !it.dead }
        val roomLeft = (maxActiveEnemies() - alive).coerceAtLeast(0)
        if (wavePendingSpawns > 0 && roomLeft > 0) {
            spawnEnemy(GameCatalog.pickEnemyDef(wave, rng))
            wavePendingSpawns--
        }

        rings.add(ShockRing(centerPortal.x, centerPortal.z, 6.2f, currentFloorTheme.accentHex, 0.45f, 0.45f))
        soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.40f)
        val msg = when {
            stageWave == PlaygroundWorld.WAVES_PER_STAGE && wave % 5 == 0 ->
                "FLOOR $wave • FINAL WAVE 5/5 — BOSS INCOMING!"
            stageWave == PlaygroundWorld.WAVES_PER_STAGE ->
                "FLOOR $wave • FINAL WAVE 5/5 — UNLOCK PORTAL!"
            else ->
                "FLOOR $wave • WAVE $stageWave/${PlaygroundWorld.WAVES_PER_STAGE}!"
        }
        showToast(msg)
        pushHudSnapshot()
    }

    private fun spawnAdditionalCrates(count: Int) {
        val centers = PlaygroundWorld.roomCenters
        if (centers.isEmpty()) return
        for (i in 0 until count) {
            if (crates.size >= 60) break
            val isChest = i == 0
            val rc = centers.random(rng)
            val cx = rc.x + rng.nextFloat() * 24f - 12f
            val cz = rc.z + rng.nextFloat() * 24f - 12f
            if (!PlaygroundWorld.hitsWall(cx, cz, 1.0f)) {
                crates.add(Crate(allocId(), cx, cz, if (isChest) 28f else 16f, isChest))
            }
        }
    }

    private fun spawnShrine() {
        val centers = PlaygroundWorld.roomCenters
        val rc = if (centers.isNotEmpty()) centers.random(rng) else RoomCenter(28f, -28f)
        shrine = Shrine(rc.x + rng.nextFloat() * 10f - 5f, rc.z + rng.nextFloat() * 10f - 5f)
    }

    private fun spawnWaveCrates() {
        crates.clear()
        val centers = PlaygroundWorld.roomCenters
        if (centers.isEmpty()) return
        for (i in 0 until 24) {
            val isChest = i == 0 || i == 8
            val rc = centers[i % centers.size]
            val cx = rc.x + rng.nextFloat() * 24f - 12f
            val cz = rc.z + rng.nextFloat() * 24f - 12f
            if (!PlaygroundWorld.hitsWall(cx, cz, 1.0f)) {
                crates.add(Crate(allocId(), cx, cz, if (isChest) 28f else 16f, isChest))
            }
        }
    }

    fun triggerDash() {
        if (screen != GameScreen.PLAYING || dashCd > 0f || playerStunTimer > 0f) return
        val mag = hypot(moveInputX, moveInputZ)
        if (mag > 0.1f) {
            dashDirX = moveInputX / mag
            dashDirZ = moveInputZ / mag
        } else if (mouseAimActive && (!autoAim || manualAimHeld)) {
            dashDirX = sin(mouseAimAngle)
            dashDirZ = cos(mouseAimAngle)
        } else {
            dashDirX = sin(playerFacing)
            dashDirZ = cos(playerFacing)
        }
        dashTimer = dashDur
        dashCd = dashBaseCd * stats.dashCdMult * effectiveCdMult()
        hurtTimer = max(hurtTimer, 0.24f)
        soundEngine.play(SoundEngine.Sfx.DASH, 0.6f)
        spawnParticles(playerX, 0.8f, playerZ, 0xFF38BDF8L, 8)
        if (hasRelic("hourglass")) {
            val r = 6.2f * effectiveAoe()
            rings.add(ShockRing(playerX, playerZ, r, 0xFFA78BFAL, 0.34f, 0.34f))
            enemies.forEach { e ->
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= r + e.def.radius) {
                    e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 1.0f else 2.1f)
                }
            }
        }
        if (hasRelic("ember_boots")) {
            val r = 4.2f * effectiveAoe()
            val dmg = (18f + wave * 4f) * effectiveDmgMult()
            rings.add(ShockRing(playerX, playerZ, r, 0xFFF97316L, 0.36f, 0.36f))
            spawnParticles(playerX, 0.7f, playerZ, 0xFFFB923CL, 14)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.45f)
            enemies.toList().forEach { e ->
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= r + e.def.radius) {
                    hitEnemy(e, dmg, 9f, atan2(e.x - playerX, e.z - playerZ))
                }
            }
        }
    }

    fun triggerSlam() {
        if (screen != GameScreen.PLAYING || slamCd > 0f || playerStunTimer > 0f) return
        slamCd = hero.abilityCd * stats.slamCdMult * effectiveCdMult()
        playerSlamAnim = 1f
        val aimHeading = if (mouseAimActive && (!autoAim || manualAimHeld)) mouseAimAngle else playerFacing
        triggerHeroAction(HeroAction.ABILITY, aimHeading, 1.0f, hero.abilityColorHex)
        val aoe = effectiveAoe()
        val dmgMult = effectiveDmgMult()
        val kbMult = effectiveKnockback()
        val prevSrc = currentDamageSourceKey
        currentDamageSourceKey = "ABILITY_${hero.name}"
        try {
            executeHeroAbility()
        } finally {
            currentDamageSourceKey = prevSrc
        }
        if (hasRelic("sun_dial")) {
            val sunRange = 5.5f * aoe
            val sunDmg = (20f + wave * 6f) * dmgMult
            rings.add(ShockRing(playerX, playerZ, sunRange, 0xFFFBBF24L, 0.46f, 0.46f))
            spawnParticles(playerX, 1.0f, playerZ, 0xFFFDE047L, 14)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= sunRange + e.def.radius) {
                    hitEnemy(e, sunDmg, 11f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                }
            }
        }
    }

    fun pauseGame() {
        if (screen == GameScreen.PLAYING) {
            moveInputX = 0f
            moveInputZ = 0f
            manualAimHeld = false
            soundEngine.isPlayingMusic = false
            screen = GameScreen.PAUSED
            pushHudSnapshot()
        }
    }

    fun resumeGame() {
        if (screen == GameScreen.PAUSED) {
            soundEngine.isPlayingMusic = true
            screen = GameScreen.PLAYING
            pushHudSnapshot()
        }
    }

    fun returnToTitle() {
        moveInputX = 0f
        moveInputZ = 0f
        manualAimHeld = false
        mouseAimActive = false
        soundEngine.isPlayingMusic = false
        screen = GameScreen.TITLE
        pushHudSnapshot()
    }

    fun selectDraftCard(card: UpgradeCard) {
        if (screen != GameScreen.LEVEL_UP && screen != GameScreen.SHRINE_BLESSING) return
        val wasShrine = screen == GameScreen.SHRINE_BLESSING
        val prevMax = stats.maxHp
        val (newStats, newShield) = card.apply(stats, shield)
        stats = newStats
        shield = newShield.coerceAtMost(stats.maxShield)
        val hpGain = (stats.maxHp - prevMax).coerceAtLeast(0f)
        playerHp = if (card.id == "s_aegis") stats.maxHp else min(stats.maxHp, playerHp + hpGain)
        if (wasShrine) pendingShrine = false else pendingLevels = (pendingLevels - 1).coerceAtLeast(0)
        soundEngine.play(if (wasShrine) SoundEngine.Sfx.SHRINE else SoundEngine.Sfx.BUY, 0.65f)
        when {
            pendingLevels > 0 -> openLevelUp()
            pendingShrine -> openShrineBlessing()
            else -> {
                draftChoices = emptyList()
                soundEngine.isPlayingMusic = true
                screen = GameScreen.PLAYING
                pushHudSnapshot()
            }
        }
    }

    internal fun openLevelUp() {
        moveInputX = 0f
        moveInputZ = 0f
        draftTitle = "LEVEL UP!"
        draftSubtitle = "Level $level — choose 1 tome upgrade"
        draftChoices = GameCatalog.levelUpgrades.shuffled(rng).take(3)
        screen = GameScreen.LEVEL_UP
        pushHudSnapshot()
    }

    internal fun openShrineBlessing() {
        moveInputX = 0f
        moveInputZ = 0f
        draftTitle = "SHRINE BLESSING!"
        draftSubtitle = "Choose 1 room blessing"
        draftChoices = GameCatalog.shrineBoons.shuffled(rng).take(3)
        screen = GameScreen.SHRINE_BLESSING
        pushHudSnapshot()
    }

    private fun openShop() {
        moveInputX = 0f
        moveInputZ = 0f
        soundEngine.isShopMode = true
        soundEngine.isPlayingMusic = true
        if (wave >= 10) tryUnlockTrophy("wave10")
        rerollCost = 5 + wave * 2
        shopOffers = GameCatalog.generateShopOffers(
            weapons = weapons,
            ownedRelicIds = ownedRelics.map { it.id }.toSet(),
            unlockedWeaponIds = records.unlockedWeapons,
            unlockedRelicIds = records.unlockedRelics,
            itemPurchaseCounts = shopItemPurchases,
            weaponPurchaseCounts = weaponPurchases,
            wave = wave,
            nextOfferId = ::allocId,
            rng = rng,
        )
        screen = GameScreen.SHOP
        soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.55f)
        pushHudSnapshot()
    }

    fun buyShopOffer(offerId: Int) {
        if (screen != GameScreen.SHOP) return
        val idx = shopOffers.indexOfFirst { it.id == offerId && !it.purchased }
        if (idx == -1) return
        val offer = shopOffers[idx]
        if (gold < offer.price) return

        when (offer) {
            is ShopOffer.WeaponOffer -> {
                val mergeIdx = weapons.indexOfFirst {
                    it.type == offer.weaponType && it.rarity == offer.rarity && it.rarity.next() != null
                }
                if (mergeIdx != -1) {
                    val evolvedRarity = weapons[mergeIdx].rarity.next()!!
                    weapons[mergeIdx] = WeaponInstance(allocId(), offer.weaponType, evolvedRarity)
                    gold -= offer.price
                    weaponPurchases[offer.weaponType] = (weaponPurchases[offer.weaponType] ?: 0) + 1
                    if (evolvedRarity == Rarity.AWAKENED) {
                        tryUnlockTrophy("evolve")
                        showToast("EVOLVED: ${offer.weaponType.displayName}!")
                    }
                } else if (weapons.size < GameCatalog.MAX_WEAPONS) {
                    weapons.add(WeaponInstance(allocId(), offer.weaponType, offer.rarity))
                    gold -= offer.price
                    weaponPurchases[offer.weaponType] = (weaponPurchases[offer.weaponType] ?: 0) + 1
                } else return
            }
            is ShopOffer.ItemOffer -> {
                val prevMax = stats.maxHp
                val (newStats, newShield) = offer.item.apply(stats, shield)
                stats = newStats
                shield = newShield.coerceAtMost(stats.maxShield)
                playerHp = min(stats.maxHp, playerHp + (stats.maxHp - prevMax).coerceAtLeast(0f))
                gold -= offer.price
                shopItemPurchases[offer.item.id] = (shopItemPurchases[offer.item.id] ?: 0) + 1
            }
            is ShopOffer.RelicOffer -> {
                if (grantRelic(offer.relic)) {
                    gold -= offer.price
                } else return
            }
        }
        soundEngine.play(SoundEngine.Sfx.BUY, 0.6f)
        shopOffers = shopOffers.mapIndexed { i, o ->
            when {
                i == idx && o is ShopOffer.WeaponOffer -> o.copy(purchased = true)
                i == idx && o is ShopOffer.ItemOffer -> o.copy(purchased = true)
                i == idx && o is ShopOffer.RelicOffer -> o.copy(purchased = true)
                o is ShopOffer.WeaponOffer && !o.purchased -> {
                    val newCount = weaponPurchases[o.weaponType] ?: 0
                    val canMergeNow = weapons.any { it.type == o.weaponType && it.rarity == o.rarity && it.rarity.next() != null }
                    o.copy(
                        canMerge = canMergeNow,
                        purchaseCount = newCount,
                        price = GameCatalog.scaledWeaponPrice(o.weaponType, o.rarity, newCount),
                    )
                }
                o is ShopOffer.ItemOffer && !o.purchased -> {
                    val newCount = shopItemPurchases[o.item.id] ?: 0
                    o.copy(
                        purchaseCount = newCount,
                        price = GameCatalog.scaledItemPrice(o.item, newCount),
                    )
                }
                else -> o
            }
        }
        pushHudSnapshot()
    }

    fun rerollShop() {
        if (screen != GameScreen.SHOP || gold < rerollCost) return
        gold -= rerollCost
        rerollCost += 3
        shopOffers = GameCatalog.generateShopOffers(
            weapons = weapons,
            ownedRelicIds = ownedRelics.map { it.id }.toSet(),
            unlockedWeaponIds = records.unlockedWeapons,
            unlockedRelicIds = records.unlockedRelics,
            itemPurchaseCounts = shopItemPurchases,
            weaponPurchaseCounts = weaponPurchases,
            wave = wave,
            nextOfferId = ::allocId,
            rng = rng,
        )
        soundEngine.play(SoundEngine.Sfx.CLICK, 0.5f)
        pushHudSnapshot()
    }

    fun sellWeapon(weaponId: Int) {
        if (screen != GameScreen.SHOP || weapons.size <= 1) return
        val w = weapons.firstOrNull { it.id == weaponId } ?: return
        weapons.remove(w)
        gold += w.sellValue
        soundEngine.play(SoundEngine.Sfx.PICKUP, 0.55f)
        pushHudSnapshot()
    }

    fun startNextWaveFromShop() {
        if (screen != GameScreen.SHOP) return
        if (floorCleared) {
            soundEngine.isShopMode = false
            // A cleared floor reaches the shop after the portal warp. Continue
            // must actually create the next floor, otherwise the cleared portal
            // immediately opens the same shop again and traps the player here.
            startWave(wave + 1)
        } else {
            screen = GameScreen.PLAYING
            soundEngine.isShopMode = false
            stageWaveIntermission = 0f
            beginStageSubWave((stageWavesCleared + 1).coerceAtMost(PlaygroundWorld.WAVES_PER_STAGE))
        }
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        worldTime += dt

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) {
                toastMessage = null
                pushHudSnapshot()
            }
        }

        if (screen != GameScreen.PLAYING) return
        runElapsedTime += dt

        shakeMag = (shakeMag - dt * 2.6f).coerceAtLeast(0f)
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            return
        }

        if (frenzyTimer > 0f) frenzyTimer = (frenzyTimer - dt).coerceAtLeast(0f)
        if (giantTimer > 0f) giantTimer = (giantTimer - dt).coerceAtLeast(0f)
        if (globalFreezeTimer > 0f) globalFreezeTimer = (globalFreezeTimer - dt).coerceAtLeast(0f)
        if (playerStunTimer > 0f) playerStunTimer = (playerStunTimer - dt).coerceAtLeast(0f)

        val subWaveDur = GameCatalog.stageSubWaveDuration(wave, stageWave)
        if (stageWaveIntermission <= 0f) {
            if (wave % 5 == 0 && stageWave == PlaygroundWorld.WAVES_PER_STAGE && !bossSpawned && waveTime < subWaveDur - 2.0f) {
                bossSpawned = true
                spawnBoss()
            }

            // Guaranteed Elite champion on Wave 3 and Wave 5 of every stage
            if ((stageWave == 3 || stageWave == PlaygroundWorld.WAVES_PER_STAGE) && !eliteWaveSpawned && waveTime <= subWaveDur - 5.5f) {
                eliteWaveSpawned = true
                val eliteDef = GameCatalog.pickEnemyDef(wave, rng)
                spawnEnemy(eliteDef, forceElite = true)
                if (wavePendingSpawns > 0) wavePendingSpawns--
                showToast("ELITE ${eliteDef.name.uppercase()} APPROACHING!")
            }

            // Surprise event on Wave 4 of each stage
            if (stageWave == 4 && !midEventTriggered && waveTime <= subWaveDur - 7.0f) {
                midEventTriggered = true
                triggerMidWaveEvent()
            }
        }

        if (floorAscendGraceTimer > 0f) floorAscendGraceTimer = (floorAscendGraceTimer - dt).coerceAtLeast(0f)
        if (portalLockNoticeCd > 0f) portalLockNoticeCd = (portalLockNoticeCd - dt).coerceAtLeast(0f)

        updatePlayer(dt)
        updateWeapons(dt)
        updateRelics(dt)
        updateEnemies(dt)
        updateDangerZones(dt)
        updateProjectiles(dt)
        updateGemsAndPickups(dt)
        updateShrine(dt)
        if (updateTowerExits(dt)) return
        updateEffects(dt)

        // Brief breather between Waves 1..5 on the same stage
        if (stageWaveIntermission > 0f) {
            stageWaveIntermission = (stageWaveIntermission - dt).coerceAtLeast(0f)
            if (stageWaveIntermission <= 0f && !floorCleared) {
                beginStageSubWave(stageWavesCleared + 1)
            }
        }

        // Staggered sub-wave spawning spread evenly across the wave window
        if (waveSpawnWindowTimer > 0f) waveSpawnWindowTimer = (waveSpawnWindowTimer - dt).coerceAtLeast(0f)
        val aliveCount = enemies.count { !it.dead }
        if (stageWaveIntermission <= 0f && wavePendingSpawns > 0) {
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                val maxEnemies = maxActiveEnemies()
                val roomLeft = (maxEnemies - aliveCount).coerceAtLeast(0)
                val remainingWindow = waveSpawnWindowTimer.coerceAtLeast(0.5f)
                val targetRate = (wavePendingSpawns / remainingWindow).coerceAtLeast(0.65f)
                val packCount = ceil(targetRate * 0.45f).toInt()
                    .coerceIn(1, 6)
                    .coerceAtMost(wavePendingSpawns)
                    .coerceAtMost(roomLeft)
                if (packCount > 0) {
                    repeat(packCount) {
                        spawnEnemy(GameCatalog.pickEnemyDef(wave, rng))
                        wavePendingSpawns--
                    }
                    spawnTimer = (packCount / targetRate).coerceIn(0.18f, 1.15f)
                } else {
                    spawnTimer = 0.25f
                }
            }
        }

        // Sub-wave clear -> advance 1..5 waves; clearing 5/5 unlocks the Center Spawn Portal!
        val remainingAlive = enemies.count { !it.dead }
        val waitingForBoss = wave % 5 == 0 && stageWave == PlaygroundWorld.WAVES_PER_STAGE && !bossSpawned
        if (!floorCleared && stageWaveIntermission <= 0f && wavePendingSpawns <= 0 && remainingAlive == 0 && !waitingForBoss) {
            stageWavesCleared++
            if (stageWavesCleared < PlaygroundWorld.WAVES_PER_STAGE) {
                val waveBonus = 6 + wave * 2 + stageWavesCleared * 2
                gold += waveBonus
                soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.58f)
                rings.add(ShockRing(playerX, playerZ, 6.0f, currentFloorTheme.accentHex, 0.45f, 0.45f))
                rings.add(ShockRing(centerPortal.x, centerPortal.z, 5.2f, currentFloorTheme.accentHex, 0.52f, 0.52f))
                addText(playerX, 2.3f, playerZ, "WAVE $stageWavesCleared/${PlaygroundWorld.WAVES_PER_STAGE} CLEAR! +${waveBonus}G", 0xFF2CE8F5L, 16f)
                stageWaveIntermission = 1.55f
                waveShopPending = true
                showToast("WAVE $stageWavesCleared/${PlaygroundWorld.WAVES_PER_STAGE} CLEAR! NEXT WAVE INCOMING...")
                pushHudSnapshot()
            } else {
                floorCleared = true
                centerPortal.open = true
                waveShopPending = true
                val clearBonus = 18 + wave * 5
                gold += clearBonus
                soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.80f)
                rings.add(ShockRing(centerPortal.x, centerPortal.z, 11.5f, 0xFF2CE8F5L, 0.95f, 0.95f))
                rings.add(ShockRing(centerPortal.x, centerPortal.z, 8.2f, 0xFFFDE047L, 0.78f, 0.78f))
                spawnParticles(centerPortal.x, 1.3f, centerPortal.z, 0xFFFEF08AL, 24)
                addText(playerX, 2.4f, playerZ, "+${clearBonus}G PORTAL OPEN!", 0xFF2CE8F5L, 18f)
                showToast("5/5 WAVES CLEAR! ENTER THE MIDDLE PORTAL!")
                pushHudSnapshot()
            }
        }

        if (!floorCleared && stageWaveIntermission <= 0f) {
            if (waveTime > 0f) waveTime -= dt
            if (waveTime <= 0f) {
                // Time ran out before clearing this wave: spawn a small reinforcement surge
                waveTime = 30f
                val surgeCount = (4 + wave / 2).coerceAtMost(10)
                wavePendingSpawns += surgeCount
                waveSpawnWindowTimer = 12f
                rings.add(ShockRing(centerPortal.x, centerPortal.z, 7.5f, 0xFFFF4D6DL, 0.50f, 0.50f))
                showToast("WAVE $stageWave SURGE (+$surgeCount FOES)! CLEAR TO PROGRESS!")
            }
        }

        if (pendingLevels > 0) {
            openLevelUp()
            return
        }
        if (pendingShrine) {
            openShrineBlessing()
            return
        }

        if (waveShopPending) {
            waveShopPending = false
            openShop()
            return
        }

        // Combo decay
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }

        // Smooth camera follow (slightly zippier right after teleport arrival)
        val camLerp = if (tpAnimPhase == 2) 11.5f else 6.5f
        // A small velocity lead makes movement read as a follow camera instead
        // of a fixed board, while the cap keeps the hero comfortably in frame.
        val lookAheadX = (playerVx * 0.18f * playerMoveBlend).coerceIn(-1.8f, 1.8f)
        val lookAheadZ = (playerVz * 0.18f * playerMoveBlend).coerceIn(-1.8f, 1.8f)
        camX += (playerX + lookAheadX - camX) * (dt * camLerp).coerceAtMost(1f)
        camZ += (playerZ + lookAheadZ - camZ) * (dt * camLerp).coerceAtMost(1f)
        cameraZoom += (targetCameraZoom - cameraZoom) * (dt * 12f).coerceAtMost(1f)

        hudSyncTimer += dt
        if (hudSyncTimer >= 0.10f) {
            hudSyncTimer = 0f
            pushHudSnapshot()
        }
    }

    fun triggerHeroAction(action: HeroAction, angle: Float, duration: Float, accentHex: Long) {
        // Don't let minor auto-attacks overwrite an active signature ability pose
        if (heroAction == HeroAction.ABILITY && playerSlamAnim > 0.35f && action != HeroAction.ABILITY) return
        heroAction = action
        playerAttackAngle = angle
        playerAttackTimer = max(playerAttackTimer, duration)
        heroActionAccentHex = accentHex
        when (action) {
            HeroAction.MELEE -> heroSwingSign = -heroSwingSign
            HeroAction.SHOOT -> heroRecoilAnim = 1f
            HeroAction.CAST, HeroAction.ABILITY -> heroCastAnim = 1f
            HeroAction.NONE -> Unit
        }
    }

    private fun updatePlayer(dt: Float) {
        if (playerAttackTimer > 0f) playerAttackTimer = (playerAttackTimer - dt * 3.8f).coerceAtLeast(0f)
        if (playerSlamAnim > 0f) playerSlamAnim = (playerSlamAnim - dt * 2.6f).coerceAtLeast(0f)
        if (heroRecoilAnim > 0f) heroRecoilAnim = (heroRecoilAnim - dt * 5.6f).coerceAtLeast(0f)
        if (heroCastAnim > 0f) heroCastAnim = (heroCastAnim - dt * 2.8f).coerceAtLeast(0f)
        if (playerAttackTimer <= 0f && playerSlamAnim <= 0f && heroCastAnim <= 0f) {
            heroAction = HeroAction.NONE
        }

        if (playerStunTimer > 0f && tpAnimPhase == 0) {
            dashTimer = 0f
            playerVx *= 0.55f
            playerVz *= 0.55f
            playerMoveBlend = 0f
        } else if (dashTimer > 0f) {
            dashTimer -= dt
            playerVx = dashDirX * 24f
            playerVz = dashDirZ * 24f
            playerMoveBlend = 1f
            walkPhase += dt * 18f
        } else {
            if (speedBoostTimer > 0f) speedBoostTimer -= dt
            val boostMult = if (speedBoostTimer > 0f) 1.42f else 1f
            val mag = hypot(moveInputX, moveInputZ)
            if (mag > 0.08f) {
                val ux = moveInputX / mag
                val uz = moveInputZ / mag
                val clampedMag = mag.coerceAtMost(1f)
                val sp = effectiveMoveSpeed() * boostMult * clampedMag
                playerVx = ux * sp
                playerVz = uz * sp
                playerFacing = atan2(ux, uz)
                walkPhase += dt * 13.5f * clampedMag * boostMult
                playerMoveBlend = (playerMoveBlend + dt * 9f).coerceAtMost(clampedMag)
                stepDustTimer -= dt
                if (stepDustTimer <= 0f && jumpTimer <= 0f) {
                    stepDustTimer = if (boostMult > 1f) 0.13f else 0.19f
                    particles.add(
                        Particle(
                            playerX - ux * 0.35f + (rng.nextFloat() - 0.5f) * 0.35f,
                            0.12f,
                            playerZ - uz * 0.35f + (rng.nextFloat() - 0.5f) * 0.35f,
                            -ux * 1.4f,
                            1.2f + rng.nextFloat() * 1.2f,
                            -uz * 1.4f,
                            0xFFCBD5E1L,
                            0.24f,
                            0.24f,
                        )
                    )
                }
            } else {
                playerVx *= 0.78f
                playerVz *= 0.78f
                playerMoveBlend = (playerMoveBlend - dt * 8f).coerceAtLeast(0f)
            }
        }

        // Active 2.5D Teleportation Animation (Phase 1 = beaming out, Phase 2 = materializing in)
        if (tpAnimPhase == 1) {
            tpAnimTimer -= dt
            playerVx *= 0.72f
            playerVz *= 0.72f
            playerMoveBlend = 0f
            if (rng.nextFloat() < dt * 28f) {
                spawnParticles(playerX, 0.9f, playerZ, tpAnimColorHex, 2)
            }
            if (tpAnimTimer <= 0f) {
                if (tpPendingAscendShop) {
                    tpAnimPhase = 0
                    tpAnimTimer = 0f
                    tpPendingAscendShop = false
                    finishAscendToShop()
                    return
                } else {
                    playerX = tpTargetX
                    playerZ = tpTargetZ
                    playerVx = 0f
                    playerVz = 0f
                    tpAnimPhase = 2
                    tpAnimDuration = 0.65f
                    tpAnimTimer = 0.65f
                    tpCd = 1.45f
                    hurtTimer = max(hurtTimer, 1.05f)
                    teleportBeams.add(TeleportBeamEffect(playerX, playerZ, tpAnimColorHex, 0.90f, 0.90f, isArrival = true))
                    rings.add(ShockRing(playerX, playerZ, 5.6f, tpAnimColorHex, 0.80f, 0.80f))
                    spawnParticles(playerX, 1.1f, playerZ, tpAnimColorHex, 18)
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.55f)
                    showToast("WARPED!")
                }
            }
            if (slamCd > 0f) slamCd -= dt
            if (dashCd > 0f) dashCd -= dt
            if (hurtTimer > 0f) hurtTimer -= dt
            return
        } else if (tpAnimPhase == 2) {
            tpAnimTimer = (tpAnimTimer - dt).coerceAtLeast(0f)
            if (rng.nextFloat() < dt * 16f) {
                spawnParticles(playerX, 0.85f, playerZ, tpAnimColorHex, 1)
            }
            if (tpAnimTimer <= 0f) tpAnimPhase = 0
        }

        collisionOut.x = playerX + playerVx * dt
        collisionOut.z = playerZ + playerVz * dt
        PlaygroundWorld.resolveWallsInPlace(collisionOut, playerR)
        playerX = collisionOut.x
        playerZ = collisionOut.z

        // Jump Pads!
        if (jumpTimer > 0f) {
            jumpTimer -= dt
            val t = 1f - (jumpTimer.coerceAtLeast(0f) / jumpDur)
            jumpY = sin(t * PI.toFloat()) * 2.6f
        } else {
            jumpY = 0f
            jumpPadCd -= dt
            for (jp in PlaygroundWorld.jumpPads) {
                if (hypot(playerX - jp.x, playerZ - jp.z) < 1.55f && jumpPadCd <= 0f) {
                    jumpTimer = jumpDur
                    jumpPadCd = 0.65f
                    hurtTimer = max(hurtTimer, 0.45f)
                    soundEngine.play(SoundEngine.Sfx.BOING, 0.65f)
                    rings.add(ShockRing(jp.x, jp.z, 2.8f, 0xFF22D3EEL, 0.35f, 0.35f))
                }
            }
        }

        // Linked Teleporters (with extended 2.5D beam-out -> beam-in teleportation animation!)
        if (tpCd > 0f) tpCd -= dt
        if (tpAnimPhase == 0 && tpCd <= 0f) {
            for (tp in PlaygroundWorld.teleporters) {
                if (hypot(playerX - tp.fromX, playerZ - tp.fromZ) < 1.65f) {
                    tpAnimPhase = 1
                    tpAnimDuration = 0.65f
                    tpAnimTimer = 0.65f
                    tpAnimColorHex = tp.colorHex
                    tpTargetX = tp.toX
                    tpTargetZ = tp.toZ
                    tpPendingAscendShop = false
                    playerX = tp.fromX
                    playerZ = tp.fromZ
                    playerVx = 0f
                    playerVz = 0f
                    hurtTimer = max(hurtTimer, 1.55f)
                    teleportBeams.add(TeleportBeamEffect(tp.fromX, tp.fromZ, tp.colorHex, 0.95f, 0.95f, isArrival = false))
                    rings.add(ShockRing(tp.fromX, tp.fromZ, 4.8f, tp.colorHex, 0.85f, 0.85f))
                    spawnParticles(tp.fromX, 1.0f, tp.fromZ, tp.colorHex, 16)
                    soundEngine.play(SoundEngine.Sfx.ZAP, 0.65f)
                    break
                }
            }
        }

        if (slamCd > 0f) slamCd -= dt
        if (dashCd > 0f) dashCd -= dt
        if (hurtTimer > 0f) hurtTimer -= dt
        val biomeRegen = when (currentBiomeName()) {
            "Mossy Ruins" -> 1.2f
            "Emerald Sanctum" -> 1.8f
            else -> 0f
        }
        if (stats.hpRegen + biomeRegen > 0f) {
            playerHp = min(stats.maxHp, playerHp + (stats.hpRegen + biomeRegen) * dt)
        }

        // Bubble shield recharge every 14s (10s with Aegis Core relic)
        if (stats.maxShield > 0 && shield < stats.maxShield) {
            shieldTimer += dt
            val rechargeDelay = if (hasRelic("aegis_core")) 10f else 14f
            if (shieldTimer >= rechargeDelay) {
                shieldTimer = 0f
                shield++
                addText(playerX, 2.2f, playerZ, "SHIELD UP!", 0xFF38BDF8L, 16f)
            }
        }
    }

    internal fun bossTeleportPlayer(bossX: Float, bossZ: Float): Boolean {
        if (screen != GameScreen.PLAYING || tpAnimPhase != 0 || hypot(playerX - bossX, playerZ - bossZ) > 16f) return false
        var tx = playerX
        var tz = playerZ
        var found = false
        repeat(28) {
            if (!found) {
                val a = rng.nextFloat() * 2f * PI.toFloat()
                val radius = 6.0f + rng.nextFloat() * 4.0f
                val half = PlaygroundWorld.currentArenaHalf() - 2.5f
                val x = (bossX + sin(a) * radius).coerceIn(-half, half)
                val z = (bossZ + cos(a) * radius).coerceIn(-half, half)
                if (!PlaygroundWorld.hitsWall(x, z, playerR + 0.2f) && hypot(x - bossX, z - bossZ) > 4f) {
                    tx = x; tz = z; found = true
                }
            }
        }
        if (!found) return false
        tpTargetX = tx
        tpTargetZ = tz
        tpAnimColorHex = 0xFFEC4899L
        tpAnimPhase = 1
        tpAnimDuration = 0.42f
        tpAnimTimer = 0.42f
        tpPendingAscendShop = false
        teleportBeams.add(TeleportBeamEffect(playerX, playerZ, tpAnimColorHex, 0.48f, 0.48f, isArrival = false))
        rings.add(ShockRing(playerX, playerZ, 3.8f, tpAnimColorHex, 0.42f, 0.42f))
        showToast("BOSS WARP!")
        return true
    }

    private fun updateTowerExits(dt: Float): Boolean {
        if (floorAscendGraceTimer > 0f) return false
        val bossLocked = isBossFloorLocked()
        val portalLocked = isPortalLocked()

        // Center Spawn Portal at (0, 0) — sole exit, opens once all 5 waves on the floor are cleared
        val distPortal = hypot(playerX - centerPortal.x, playerZ - centerPortal.z)
        if (distPortal <= centerPortal.radius) {
            if (!centerPortal.open || portalLocked) {
                centerPortal.charge = 0f
                if (portalLockNoticeCd <= 0f) {
                    portalLockNoticeCd = 1.6f
                    val wavesLeft = (PlaygroundWorld.WAVES_PER_STAGE - stageWavesCleared).coerceAtLeast(0)
                    val notice = if (wavesLeft == 0 && bossLocked) {
                        "DEFEAT BOSS TO UNLOCK PORTAL!"
                    } else {
                        "PORTAL SEALED • CLEAR $wavesLeft MORE WAVE${if (wavesLeft == 1) "" else "S"}"
                    }
                    addText(centerPortal.x, 2.4f, centerPortal.z, notice, 0xFFFF4D6DL, 14.5f)
                    soundEngine.play(SoundEngine.Sfx.CLICK, 0.5f)
                }
            } else {
                centerPortal.charge += dt / 0.70f
                if (rng.nextFloat() < dt * 22f) {
                    spawnParticles(centerPortal.x, 0.9f, centerPortal.z, 0xFF2CE8F5L, 2)
                }
                if (centerPortal.charge >= 1f) {
                    centerPortal.charge = 1f
                    ascendToNextFloor()
                    return true
                }
            }
        } else {
            centerPortal.charge = (centerPortal.charge - dt * 1.4f).coerceAtLeast(0f)
        }
        return false
    }

    private fun ascendToNextFloor() {
        if (tpAnimPhase == 1 && tpPendingAscendShop) return
        val beamCol = currentFloorTheme.accentHex
        tpAnimPhase = 1
        tpAnimDuration = 1.30f
        tpAnimTimer = 1.30f
        tpAnimColorHex = beamCol
        tpPendingAscendShop = true
        playerX = centerPortal.x
        playerZ = centerPortal.z
        playerVx = 0f
        playerVz = 0f
        hurtTimer = max(hurtTimer, 2.2f)
        soundEngine.play(SoundEngine.Sfx.SHRINE, 0.85f)
        teleportBeams.add(TeleportBeamEffect(centerPortal.x, centerPortal.z, beamCol, 1.50f, 1.50f, isArrival = false))
        rings.add(ShockRing(centerPortal.x, centerPortal.z, 9.8f, beamCol, 1.30f, 1.30f))
        rings.add(ShockRing(centerPortal.x, centerPortal.z, 6.4f, 0xFFFDE047L, 0.95f, 0.95f))
        spawnParticles(centerPortal.x, 1.1f, centerPortal.z, beamCol, 24)
        spawnParticles(centerPortal.x, 0.9f, centerPortal.z, 0xFFFDE047L, 14)
    }

    private fun finishAscendToShop() {
        // Sweep any uncollected gems on a cleared floor so the player never loses loot
        if (floorCleared && gems.isNotEmpty()) {
            for (g in gems) {
                if (g.kind == GemKind.GOLD) {
                    gold += (g.value * effectiveGoldMult()).toInt().coerceAtLeast(1)
                } else {
                    xp += g.value * effectiveXpMult()
                    while (xp >= xpToNext) {
                        xp -= xpToNext
                        level++
                        xpToNext = ceil(xpToNext * 1.24f + 12f)
                        pendingLevels++
                    }
                }
            }
            gems.clear()
        }
        openShop()
    }

    private fun updateShrine(dt: Float) {
        val sh = shrine ?: return
        if (sh.done) return
        if (hypot(sh.x - playerX, sh.z - playerZ) < sh.r) {
            sh.progress += dt * 0.36f
            if (sh.progress >= 1f) {
                sh.progress = 1f
                sh.done = true
                pendingShrine = true
                soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
                rings.add(ShockRing(sh.x, sh.z, 4.8f, 0xFF38BDF8L, 0.5f, 0.5f))
                tryUnlockTrophy("shrine")
            }
        } else {
            sh.progress = (sh.progress - dt * 0.16f).coerceAtLeast(0f)
        }
    }

    internal fun notifyCrateBroken() {
        cratesBrokenThisRun++
        val nextTotal = records.cratesBroken + 1
        records = records.copy(cratesBroken = nextTotal)
        onCrateBroken(nextTotal)
        if (nextTotal >= 10) tryUnlockTrophy("crates")
    }

    fun toggleDailyChallenge(enabled: Boolean = !dailyChallengeEnabled) {
        dailyChallengeEnabled = enabled
        pushHudSnapshot()
    }

    internal fun recordDamage(sourceKey: String?, amount: Float) {
        if (sourceKey == null || amount <= 0f) return
        weaponDamageDealt[sourceKey] = (weaponDamageDealt[sourceKey] ?: 0f) + amount
    }

    private fun buildDamageBreakdown(): List<WeaponDamageEntry> {
        val total = weaponDamageDealt.values.sum()
        if (total <= 0.1f) return emptyList()
        return weaponDamageDealt.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (key, dmg) ->
                val (label, col) = when {
                    key == "SYNERGY" -> "Synergies" to 0xFFFACC15L
                    key.startsWith("ABILITY_") -> "${hero.abilityName}" to hero.abilityColorHex
                    else -> {
                        val wt = runCatching { WeaponType.valueOf(key) }.getOrNull()
                        if (wt != null) wt.displayName to wt.accentHex else key to 0xFF94A3B8L
                    }
                }
                WeaponDamageEntry(key, label, dmg, (dmg / total).coerceIn(0f, 1f), col)
            }
    }

    fun endRun() {
        if (runRecorded) return
        runRecorded = true
        soundEngine.isPlayingMusic = false
        val dailyMult = activeDailyModifier?.silverBonusMult ?: 1f
        silverEarnedLastRun = (((wave * 2 + kills / 12 + level / 2) * difficulty.silverMult) * dailyMult).toInt()
            .coerceAtLeast(if (kills > 0) 1 else 0) + silverBonusThisRun
        if (wave > records.bestWave || kills > records.bestKills) newRecord = true
        records = records.copy(
            bestWave = max(records.bestWave, wave),
            bestKills = max(records.bestKills, kills),
            silver = records.silver + silverEarnedLastRun,
        )
        onRunEnded(wave, kills, maxCombo, silverEarnedLastRun)
        onProgressSync(kills, elitesDefeatedThisRun, cratesBrokenThisRun, synergyCount, wave, runMonsterKills.toMap())
        screen = GameScreen.GAME_OVER
        moveInputX = 0f
        moveInputZ = 0f
        soundEngine.play(SoundEngine.Sfx.GAME_OVER, 0.75f)
        pushHudSnapshot()
    }

    fun pushHudSnapshot() {
        val boss = enemies.firstOrNull { it.isBoss && !it.dead }
        _hudState.value = HudSnapshot(
            screen = screen,
            hero = hero,
            difficulty = difficulty,
            wave = wave,
            waveTimeRemaining = waveTime.coerceAtLeast(0f),
            threatMult = currentThreatMultiplier(),
            biomeName = currentBiomeName(),
            biomePerk = PlaygroundWorld.currentBiomePerk(playerX, playerZ),
            frenzyTimer = frenzyTimer,
            giantTimer = giantTimer,
            freezeTimer = globalFreezeTimer,
            hp = playerHp.coerceAtLeast(0f),
            maxHp = stats.maxHp,
            shield = shield,
            maxShield = stats.maxShield,
            xp = xp,
            xpToNext = xpToNext,
            level = level,
            gold = gold,
            kills = kills,
            monsterKills = runMonsterKills.toMap(),
            enemiesLeft = wavePendingSpawns + enemies.count { !it.dead },
            combo = combo,
            maxCombo = maxCombo,
            comboTimerRatio = (comboTimer / 2.8f).coerceIn(0f, 1f),
            slamCooldownRatio = (slamCd / (hero.abilityCd * stats.slamCdMult)).coerceIn(0f, 1f),
            dashCooldownRatio = (dashCd / (dashBaseCd * stats.dashCdMult)).coerceIn(0f, 1f),
            bossName = boss?.def?.name,
            bossHpRatio = if (boss != null) (boss.hp / boss.maxHp).coerceIn(0f, 1f) else 0f,
            weapons = weapons.toList(),
            relics = ownedRelics.toList(),
            stats = stats,
            draftTitle = draftTitle,
            draftSubtitle = draftSubtitle,
            draftChoices = draftChoices,
            shopOffers = shopOffers,
            rerollCost = rerollCost,
            soundEnabled = soundEngine.enabled,
            musicEnabled = soundEngine.musicEnabled,
            controlMode = controlMode,
            screenShakeEnabled = screenShakeEnabled,
            showKeyHints = showKeyHints,
            joystickFixed = joystickFixed,
            autoAim = autoAim,
            toastMessage = toastMessage,
            silverEarnedLastRun = silverEarnedLastRun,
            newRecord = newRecord,
            floorThemeName = currentFloorTheme.name,
            floorThemeAccentHex = currentFloorTheme.accentHex,
            mobDamageTier = PlaygroundWorld.mobDamageTier(wave),
            mobDamageMult = PlaygroundWorld.mobDamageTierMultiplier(wave),
            portalOpen = centerPortal.open,
            floorCleared = floorCleared,
            bossLocked = isBossFloorLocked(),
            stageWave = stageWave,
            stageWavesCleared = stageWavesCleared,
            wavesPerStage = PlaygroundWorld.WAVES_PER_STAGE,
            portalLocked = isPortalLocked(),
            weaponDamageBreakdown = buildDamageBreakdown(),
            synergyCount = synergyCount,
            dailyChallengeActive = dailyChallengeEnabled,
            dailyModifierName = activeDailyModifier?.label ?: if (dailyChallengeEnabled) DailyAndCodex.dailyModifierForDay().label else null,
            dailySilverMult = activeDailyModifier?.silverBonusMult ?: if (dailyChallengeEnabled) DailyAndCodex.dailyModifierForDay().silverBonusMult else 1f,
        )
    }
}
