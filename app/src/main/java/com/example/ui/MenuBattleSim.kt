package com.example.ui

import com.example.game.Enemy
import com.example.game.GameCatalog
import com.example.game.HeroType
import com.example.game.RelicDef
import com.example.game.WeaponType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Upgraded 60fps battle choreography engine for the Start Menu background.
 * Features a 3-hit Thunderblade combo (left slash, right slash, 360° whirlwind finisher),
 * anticipatory Thunder Slam sky-bolt drops with ground scorch decals, sword-tip ribbon trails,
 * enemy spawn rifts & attack telegraphs, dynamic camera zoom/lead, dust puffs, and spark streaks.
 */
internal class MenuBattleSim(
    initialHero: HeroType = HeroType.NEXI,
    private val onShowcaseChanged: (MenuShowcaseEntry, HeroType) -> Unit = { _, _ -> },
) {
    private val rng = Random(System.currentTimeMillis())
    var hero: HeroType = initialHero
        private set
    var showcaseWeapon: WeaponType = initialHero.startingWeapon
        private set
    var currentShowcase: MenuShowcaseEntry = MenuShowcaseEntry.hero(initialHero)
        private set
    private var showcaseTimer = 7.2f
    private var showcaseSwitchQueued = false
    private var showcaseDeck = buildShowcaseDeck().filterNot { it.kind == MenuShowcaseKind.HERO && it.hero == initialHero }.shuffled(rng).toMutableList()

    val arenaHalfX = 11.5f
    val arenaHalfZ = 9.0f

    var worldTime = 0f
    var camX = 0f
    var camZ = 0f
    var camZoom = 1.0f
    var targetZoom = 1.0f
    var shakeMag = 0f
    var flashAlpha = 0f
    var speedLineAlpha = 0f
    var hitstop = 0f

    // Nexi hero state
    var heroX = 0f
    var heroZ = 0.4f
    var heroVx = 0f
    var heroVz = 0f
    var heroFacing = 0f
    var aimAngle = 0f
    var currentBladeAngle = 0f
    var walkPhase = 0f
    var moveBlend = 0f
    var heroJumpY = 0f
    var blinkTimer = 2.6f
    var isBlinking = false

    // Dash state
    var dashTimer = 0f
    var dashCd = 1.5f
    var dashDirX = 1f
    var dashDirZ = 0f
    var ghostSpawnTimer = 0f
    private var stepDustTimer = 0.12f

    // 3-hit combo state
    var slashCd = 0.22f
    var slashAnim = 0f
    var comboStep = 0 // 0=left, 1=right, 2=whirlwind 360 finisher
    private var comboResetTimer = 0f
    var swingSide = 1f
    var spinAnim = 0f

    // Thunder Slam sequence: 0=idle, 1=rising charge telegraph, 2=crashing down recovery
    var slamState = 0
    var slamStateTimer = 0f
    var slamCd = 3.0f
    var slamTargetX = 0f
    var slamTargetZ = 0f
    var slamPillarLife = 0f
    var slamPillarX = 0f
    var slamPillarZ = 0f

    // Live stats shown in fullscreen HUD
    var comboCount = 0
    var koCount = 0
    private var spawnCd = 0.35f
    private var strafeDir = 1f
    private var strafeSwitchTimer = 2.8f

    // Flowing scarf physics chain
    val scarfX = FloatArray(6)
    val scarfZ = FloatArray(6)

    // Sword-tip motion ribbon trail (world-space ring buffer)
    val bladeTrail = ArrayDeque<BladePoint>(10)

    // Entities & VFX
    val enemies = ArrayList<MenuEnemy>(20)
    val projectiles = ArrayList<MenuProjectile>(16)
    val gems = ArrayList<MenuGem>(18)
    val slashes = ArrayList<MenuSlash>(8)
    val bolts = ArrayList<MenuBolt>(12)
    val rings = ArrayList<MenuRing>(14)
    val decals = ArrayList<MenuDecal>(10)
    val particles = ArrayList<MenuParticle>(110)
    val sparks = ArrayList<MenuSpark>(20)
    val ghosts = ArrayList<MenuGhost>(12)
    val pops = ArrayList<MenuPop>(14)
    val dust = ArrayList<MenuDust>(24)
    val ambientShards = ArrayList<AmbientShard>(16)
    val weaponEffects = ArrayList<MenuWeaponEffect>(18)

    private var nextId = 1

    init {
        for (i in scarfX.indices) {
            scarfX[i] = heroX
            scarfZ[i] = heroZ - i * 0.16f
        }
        repeat(16) { i ->
            val a = i * (2f * PI.toFloat() / 16f)
            ambientShards.add(
                AmbientShard(
                    baseX = cos(a) * (8.5f + rng.nextFloat() * 5f),
                    baseZ = sin(a) * (6.8f + rng.nextFloat() * 4f),
                    height = 0.8f + rng.nextFloat() * 2.2f,
                    phase = rng.nextFloat() * 6.28f,
                    speed = 0.45f + rng.nextFloat() * 0.5f,
                    size = 0.16f + rng.nextFloat() * 0.18f,
                    isAmber = i % 3 == 0,
                ),
            )
        }
        // Seed an immediate lively skirmish so frame 1 bursts with motion
        repeat(11) { idx ->
            val a = idx * (2f * PI.toFloat() / 11f)
            val dist = 4.2f + rng.nextFloat() * 3.8f
            spawnEnemyAt(cos(a) * dist, sin(a) * dist, showRing = false, instant = true)
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        worldTime += dt
        shakeMag = (shakeMag - dt * 3.2f).coerceAtLeast(0f)
        flashAlpha = (flashAlpha - dt * 3.0f).coerceAtLeast(0f)
        speedLineAlpha = (speedLineAlpha - dt * 2.6f).coerceAtLeast(0f)
        if (slamPillarLife > 0f) slamPillarLife = (slamPillarLife - dt).coerceAtLeast(0f)

        if (hitstop > 0f) {
            hitstop = (hitstop - dt).coerceAtLeast(0f)
            return
        }

        strafeSwitchTimer -= dt
        if (strafeSwitchTimer <= 0f) {
            strafeSwitchTimer = 2.4f + rng.nextFloat() * 2.0f
            strafeDir = -strafeDir
        }

        // Occasional natural eye blink
        blinkTimer -= dt
        if (blinkTimer <= 0f) {
            isBlinking = !isBlinking
            blinkTimer = if (isBlinking) 0.11f else (2.4f + rng.nextFloat() * 2.8f)
        }

        updateHeroAI(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateGems(dt)
        updateEffects(dt)

        showcaseTimer -= dt
        if (showcaseTimer <= 0f) showcaseSwitchQueued = true
        // Finish the current swing, dash, and ability landing before changing
        // the hero. The arena keeps running, so the handoff never cuts the scene.
        if (showcaseSwitchQueued && slamState == 0 && slashAnim < 0.04f && spinAnim < 0.04f && dashTimer <= 0f) {
            if (showcaseDeck.isEmpty()) showcaseDeck = buildShowcaseDeck().shuffled(rng).toMutableList()
            val nextShowcase = showcaseDeck.removeAt(0)
            val nextHero = nextShowcase.hero ?: (HeroType.entries - hero).random(rng)
            currentShowcase = nextShowcase
            hero = nextHero
            showcaseWeapon = nextShowcase.weapon ?: nextHero.startingWeapon
            showcaseTimer = 6.5f + rng.nextFloat() * 2.0f
            showcaseSwitchQueued = false
            slashCd = 0.28f
            slamCd = 1.2f
            comboStep = 0
            onShowcaseChanged(nextShowcase, nextHero)
        }

        spawnCd -= dt
        if (spawnCd <= 0f && enemies.size < 15) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val dist = 5.6f + rng.nextFloat() * 3.4f
            val sx = (heroX + cos(angle) * dist).coerceIn(-arenaHalfX + 1.4f, arenaHalfX - 1.4f)
            val sz = (heroZ + sin(angle) * dist).coerceIn(-arenaHalfZ + 1.4f, arenaHalfZ - 1.4f)
            spawnEnemyAt(sx, sz, showRing = true, instant = false)
            spawnCd = if (enemies.size < 9) 0.28f else 0.64f
        }

        // Smooth camera tracking with slight velocity lead + dynamic zoom punch
        val leadX = (heroX + heroVx * 0.12f) * 0.60f
        val leadZ = (heroZ + heroVz * 0.10f) * 0.60f
        camX += (leadX - camX) * (dt * 4.8f).coerceAtMost(1f)
        camZ += (leadZ - camZ) * (dt * 4.8f).coerceAtMost(1f)
        targetZoom += (1.0f - targetZoom) * (dt * 2.8f).coerceAtMost(1f)
        camZoom += (targetZoom - camZoom) * (dt * 6.5f).coerceAtMost(1f)
    }

    private fun buildShowcaseDeck(): List<MenuShowcaseEntry> = buildList {
        HeroType.entries.forEachIndexed { index, hero ->
            add(MenuShowcaseEntry(MenuShowcaseKind.HERO, hero.displayName, "${hero.perkSummary}  •  ${hero.abilityName}  •  ${hero.startingWeapon.displayName}", hero.accentColor, index + 1, HeroType.entries.size, CollectionArt.hero(hero, rng.nextInt(1, 4)), hero = hero))
        }
        WeaponType.entries.forEachIndexed { index, weapon ->
            add(MenuShowcaseEntry(MenuShowcaseKind.WEAPON, weapon.displayName, "${weapon.tag}  •  ${weapon.desc}", weapon.accentHex, index + 1, WeaponType.entries.size, CollectionArt.weapon(weapon, rng.nextInt(1, 4)), weapon = weapon))
        }
        GameCatalog.allRelics.forEachIndexed { index, relic ->
            add(MenuShowcaseEntry(MenuShowcaseKind.RELIC, relic.name, relic.desc, relic.colorHex, index + 1, GameCatalog.allRelics.size, CollectionArt.relic(relic.id, rng.nextInt(1, 4)), relic = relic))
        }
    }

    private fun updateHeroAI(dt: Float) {
        if (slashAnim > 0f) slashAnim = (slashAnim - dt * 3.4f).coerceAtLeast(0f)
        if (spinAnim > 0f) spinAnim = (spinAnim - dt * 2.5f).coerceAtLeast(0f)
        if (comboResetTimer > 0f) {
            comboResetTimer -= dt
            if (comboResetTimer <= 0f) comboStep = 0
        }

        // Handle dramatic 2-phase Thunder Slam jump -> impact crash
        if (slamState == 1) {
            slamStateTimer -= dt
            val t = (1f - (slamStateTimer / 0.42f)).coerceIn(0f, 1f)
            // Arc smoothly upward then slam down sharply
            heroJumpY = sin(t * PI.toFloat() * 0.85f) * 2.35f
            heroX += (slamTargetX - heroX) * (dt * 5.2f).coerceAtMost(1f)
            heroZ += (slamTargetZ - heroZ) * (dt * 5.2f).coerceAtMost(1f)
            if (slamStateTimer <= 0f) {
                executeThunderSlamImpact()
                slamState = 2
                slamStateTimer = 0.24f
            }
            updateScarfAndBlade(dt)
            return
        } else if (slamState == 2) {
            slamStateTimer -= dt
            heroJumpY = (heroJumpY - dt * 9f).coerceAtLeast(0f)
            heroVx *= 0.80f
            heroVz *= 0.80f
            if (slamStateTimer <= 0f) {
                slamState = 0
                heroJumpY = 0f
            }
            updateScarfAndBlade(dt)
            return
        }

        val nearest = findNearestEnemy(heroX, heroZ)
        val nearestDist = if (nearest != null) hypot(nearest.x - heroX, nearest.z - heroZ) else 99f

        var moveX = 0f
        var moveZ = 0f
        var crowdCount = 0

        for (e in enemies) {
            if (e.spawnProgress < 0.7f) continue
            val dx = heroX - e.x
            val dz = heroZ - e.z
            val d = hypot(dx, dz).coerceAtLeast(0.05f)
            if (d < 3.6f) {
                val push = (3.6f - d) / 3.6f
                moveX += (dx / d) * push * 1.95f
                moveZ += (dz / d) * push * 1.95f
                crowdCount++
            }
        }

        // Dodge incoming spitter bolts gracefully
        for (p in projectiles) {
            val dx = heroX - p.x
            val dz = heroZ - p.z
            val d = hypot(dx, dz).coerceAtLeast(0.05f)
            if (d < 2.8f) {
                val side = if ((-p.vz) * dx + p.vx * dz >= 0f) 1f else -1f
                moveX += (-p.vz) * side * 0.75f
                moveZ += p.vx * side * 0.75f
            }
        }

        if (nearest != null) {
            val toX = nearest.x - heroX
            val toZ = nearest.z - heroZ
            val d = nearestDist.coerceAtLeast(0.05f)
            aimAngle = atan2(toZ, toX)
            val ux = toX / d
            val uz = toZ / d
            val desiredDist = 2.3f
            val radial = ((d - desiredDist) / 2.0f).coerceIn(-0.85f, 1.45f)
            moveX += ux * radial + (-uz * strafeDir) * 1.05f
            moveZ += uz * radial + (ux * strafeDir) * 1.05f
        } else {
            moveX += cos(worldTime * 0.9f)
            moveZ += sin(worldTime * 1.3f)
        }

        moveX += -heroX * 0.16f
        moveZ += -heroZ * 0.21f

        val moveMag = hypot(moveX, moveZ)
        if (dashTimer > 0f) {
            dashTimer -= dt
            heroVx = dashDirX * 16.5f
            heroVz = dashDirZ * 16.5f
            speedLineAlpha = maxOf(speedLineAlpha, 0.55f)
            ghostSpawnTimer -= dt
            if (ghostSpawnTimer <= 0f) {
                ghostSpawnTimer = 0.032f
                ghosts.add(MenuGhost(heroX, heroZ, heroFacing, 0.36f, 0.36f, hero.accentColor))
            }
            moveBlend = 1f
            walkPhase += dt * 17f
        } else {
            val speed = 4.9f
            if (moveMag > 0.05f) {
                val ux = moveX / moveMag
                val uz = moveZ / moveMag
                heroVx += (ux * speed - heroVx) * (dt * 7.8f).coerceAtMost(1f)
                heroVz += (uz * speed - heroVz) * (dt * 7.8f).coerceAtMost(1f)
                moveBlend = (moveBlend + dt * 8f).coerceAtMost(1f)
                walkPhase += dt * 12.2f
            } else {
                heroVx *= 0.85f
                heroVz *= 0.85f
                moveBlend = (moveBlend - dt * 6f).coerceAtLeast(0f)
            }
        }

        // Running footstep dust puffs
        if (moveBlend > 0.35f && heroJumpY <= 0.05f) {
            stepDustTimer -= dt
            if (stepDustTimer <= 0f) {
                stepDustTimer = if (dashTimer > 0f) 0.05f else 0.16f
                if (dust.size < 22) {
                    dust.add(
                        MenuDust(
                            x = heroX + (rng.nextFloat() - 0.5f) * 0.35f,
                            z = heroZ + (rng.nextFloat() - 0.5f) * 0.25f,
                            vx = -heroVx * 0.22f + (rng.nextFloat() - 0.5f) * 0.6f,
                            vz = -heroVz * 0.22f + (rng.nextFloat() - 0.5f) * 0.6f,
                            radius = if (dashTimer > 0f) 0.28f else 0.18f,
                            life = 0.42f,
                            maxLife = 0.42f,
                        ),
                    )
                }
            }
        }

        heroX = (heroX + heroVx * dt).coerceIn(-arenaHalfX + 2.2f, arenaHalfX - 2.2f)
        heroZ = (heroZ + heroVz * dt).coerceIn(-arenaHalfZ + 2.2f, arenaHalfZ - 2.2f)
        if (hypot(heroVx, heroVz) > 0.4f) {
            heroFacing = atan2(heroVz, heroVx)
        }

        // Dash trigger
        dashCd -= dt
        if (dashCd <= 0f && dashTimer <= 0f && (crowdCount >= 3 || nearestDist in 2.6f..6.4f)) {
            dashCd = 2.4f + rng.nextFloat() * 1.2f
            dashTimer = 0.21f
            ghostSpawnTimer = 0f
            if (crowdCount >= 3 && moveMag > 0.05f) {
                dashDirX = moveX / moveMag
                dashDirZ = moveZ / moveMag
            } else if (nearest != null) {
                val a = aimAngle + strafeDir * 0.48f
                dashDirX = cos(a)
                dashDirZ = sin(a)
            } else {
                dashDirX = cos(heroFacing)
                dashDirZ = sin(heroFacing)
            }
            rings.add(MenuRing(heroX, heroZ, 2.1f, hero.accentColor, 0.30f, 0.30f))
            spawnSparkBurst(heroX, heroZ, hero.accentColor, 7, 5.2f)
        }

        // 3-Hit Combo Attack Chain
        slashCd -= dt
        if (slashCd <= 0f && nearest != null && nearestDist < showcaseWeapon.range.coerceAtLeast(3.2f)) {
            performShowcaseWeaponAttack(showcaseWeapon, nearest)
        }

        // Start Dramatic Thunder Slam sequence
        slamCd -= dt
        if (slamCd <= 0f && enemies.count { it.spawnProgress >= 0.7f } >= 3) {
            slamCd = 4.6f + rng.nextFloat() * 1.4f
            // Target the densest cluster center slightly near hero
            val cluster = enemies.filter { it.spawnProgress >= 0.7f }.sortedBy { hypot(it.x - heroX, it.z - heroZ) }.take(4)
            slamTargetX = cluster.map { it.x }.average().toFloat().coerceIn(-arenaHalfX + 3f, arenaHalfX - 3f)
            slamTargetZ = cluster.map { it.z }.average().toFloat().coerceIn(-arenaHalfZ + 3f, arenaHalfZ - 3f)
            slamState = 1
            slamStateTimer = 0.42f
            targetZoom = 1.07f
            rings.add(MenuRing(slamTargetX, slamTargetZ, 4.4f, hero.abilityColorHex, 0.42f, 0.42f, shrinking = true))
        }

        updateScarfAndBlade(dt)
    }

    private fun performShowcaseWeaponAttack(weapon: WeaponType, nearest: MenuEnemy) {
        val nearby = enemies.filter { it.spawnProgress >= 0.7f }
            .sortedBy { hypot(it.x - heroX, it.z - heroZ) }
            .take(5)
        val color = weapon.accentHex
        val tag = weapon.tag
        slashCd = weapon.cd.coerceIn(0.28f, 1.65f)
        aimAngle = atan2(nearest.z - heroZ, nearest.x - heroX)
        currentBladeAngle = aimAngle
        slashAnim = 0.72f
        val count = when (tag) { "SPREAD" -> 5; "BURST", "STAR" -> 3; else -> 1 }
        when (tag) {
            "RANGED", "PIERCE", "BURST", "SPREAD", "BLAST", "CHILL", "FREEZE", "BOOM", "METEOR", "STAR" -> {
                repeat(count) { i ->
                    val target = if (tag == "SPREAD") nearby.getOrNull(i % nearby.size) ?: nearest else nearest
                    val spread = (i - (count - 1) / 2f) * 0.11f
                    weaponEffects.add(MenuWeaponEffect(tag, heroX, heroZ, target.x, target.z, color, spread, 0.54f + (i % 2) * 0.08f))
                }
                if (tag == "METEOR") rings.add(MenuRing(nearest.x, nearest.z, 1.55f, color, 0.66f, 0.66f, shrinking = true))
            }
            "CHAIN", "SHOCK", "CLEAVE" -> {
                var fromX = heroX
                var fromZ = heroZ
                nearby.take(if (tag == "CHAIN") 4 else 3).forEach { target ->
                    weaponEffects.add(MenuWeaponEffect("CHAIN", fromX, fromZ, target.x, target.z, color, 0f, 0.38f))
                    fromX = target.x
                    fromZ = target.z
                }
            }
            "ORBIT" -> weaponEffects.add(MenuWeaponEffect("ORBIT", heroX, heroZ, heroX, heroZ, color, worldTime, 0.72f))
            "BEAM" -> weaponEffects.add(MenuWeaponEffect("BEAM", heroX, heroZ, nearest.x, nearest.z, color, 0f, 0.30f))
            "RETURN" -> weaponEffects.add(MenuWeaponEffect("RETURN", heroX, heroZ, nearest.x, nearest.z, color, aimAngle, 0.82f))
            "PULSE", "NOVA", "PULL" -> weaponEffects.add(MenuWeaponEffect(tag, heroX, heroZ, nearest.x, nearest.z, color, 0f, 0.72f))
            "TOXIC" -> weaponEffects.add(MenuWeaponEffect("TOXIC", nearest.x, nearest.z, nearest.x, nearest.z, color, 0f, 0.95f))
            "LASH" -> weaponEffects.add(MenuWeaponEffect("LASH", heroX, heroZ, nearest.x, nearest.z, color, aimAngle, 0.46f))
            else -> {
                weaponEffects.add(MenuWeaponEffect(tag, heroX, heroZ, nearest.x, nearest.z, color, aimAngle, 0.38f))
                performComboAttack(aimAngle)
            }
        }
        if (weaponEffects.size > 32) weaponEffects.removeAt(0)
    }

    private fun updateScarfAndBlade(dt: Float) {
        scarfX[0] = heroX - cos(heroFacing) * 0.24f
        scarfZ[0] = heroZ - sin(heroFacing) * 0.16f
        for (i in 1 until scarfX.size) {
            val dx = scarfX[i - 1] - scarfX[i]
            val dz = scarfZ[i - 1] - scarfZ[i]
            val d = hypot(dx, dz).coerceAtLeast(0.001f)
            val seg = 0.23f
            if (d > seg) {
                scarfX[i] = scarfX[i - 1] - (dx / d) * seg
                scarfZ[i] = scarfZ[i - 1] - (dz / d) * seg
            }
            scarfZ[i] += sin(worldTime * 11f + i * 0.9f) * dt * 0.55f
        }

        // Update animated blade angle & tip trail ribbon
        val slashWave = sin(slashAnim * PI.toFloat())
        val spinAngle = if (spinAnim > 0f) (1f - spinAnim) * 2f * PI.toFloat() * 1.6f else 0f
        currentBladeAngle = aimAngle + (slashWave * 2.1f - 0.78f) * swingSide + spinAngle
        val tipDist = 1.72f
        val tx = heroX + cos(currentBladeAngle) * tipDist
        val tz = heroZ + sin(currentBladeAngle) * tipDist
        if (slashAnim > 0.08f || spinAnim > 0.08f || dashTimer > 0f) {
            bladeTrail.addLast(BladePoint(tx, tz, heroJumpY, if (comboStep == 0 && spinAnim > 0f) hero.abilityColorHex else hero.accentColor, 0.16f, 0.16f))
            while (bladeTrail.size > 9) bladeTrail.removeFirst()
        }
    }

    private fun performComboAttack(angle: Float) {
        val step = comboStep
        comboResetTimer = 1.35f

        if (step == 2) {
            // Finisher: 360° Whirlwind Golden Nova Slash!
            comboStep = 0
            slashCd = 0.68f
            spinAnim = 1f
            slashAnim = 1f
            targetZoom = 1.05f
            speedLineAlpha = maxOf(speedLineAlpha, 0.42f)
            val range = 4.15f
            slashes.add(
                MenuSlash(heroX, heroZ, angle, range * 0.88f, 1f, hero.abilityColorHex, 0.34f, 0.34f, isHeavy = true, isFullRing = true),
            )
            rings.add(MenuRing(heroX, heroZ, range, hero.abilityColorHex, 0.36f, 0.36f))
            pops.add(MenuPop(heroX, heroZ - 0.85f, "WHIRLWIND!", hero.abilityColorHex, isCrit = true, life = 0.92f, maxLife = 0.92f))

            var hits = 0
            for (i in enemies.indices.reversed()) {
                val e = enemies[i]
                if (e.spawnProgress < 0.5f) continue
                val dx = e.x - heroX
                val dz = e.z - heroZ
                val d = hypot(dx, dz)
                if (d <= range + e.radius) {
                    hitEnemy(e, 46f, dx / d.coerceAtLeast(0.05f), dz / d.coerceAtLeast(0.05f), 8.0f, isCrit = true)
                    hits++
                }
            }
            if (hits > 0) {
                shakeMag = maxOf(shakeMag, 0.38f)
                hitstop = 0.032f
            }
        } else {
            // Fast 1-2 sweeping crescent slashes with forward lunge
            comboStep++
            swingSide = if (step == 0) 1f else -1f
            slashCd = 0.36f
            slashAnim = 1f
            heroVx += cos(angle) * 3.8f
            heroVz += sin(angle) * 3.8f
            val isCrit = rng.nextFloat() < 0.25f
            val range = 3.55f
            val col = if (step == 0) hero.accentColor else 0xFFC084FCL
            slashes.add(
                MenuSlash(heroX + cos(angle) * 0.55f, heroZ + sin(angle) * 0.55f, angle, range * 0.86f, swingSide, col, 0.26f, 0.26f, isHeavy = isCrit),
            )
            var hits = 0
            for (i in enemies.indices.reversed()) {
                val e = enemies[i]
                if (e.spawnProgress < 0.5f) continue
                val dx = e.x - heroX
                val dz = e.z - heroZ
                val d = hypot(dx, dz)
                if (d <= range + e.radius) {
                    val diff = angleDiff(atan2(dz, dx), angle)
                    if (diff < 1.38f || d < 1.6f) {
                        hitEnemy(e, if (isCrit) 38f else 24f, dx / d.coerceAtLeast(0.05f), dz / d.coerceAtLeast(0.05f), 5.6f, isCrit)
                        hits++
                    }
                }
            }
            if (hits > 0) {
                shakeMag = maxOf(shakeMag, if (isCrit) 0.24f else 0.13f)
                if (isCrit) hitstop = 0.022f
            }
        }
    }

    private fun executeThunderSlamImpact() {
        heroX = slamTargetX
        heroZ = slamTargetZ
        slamPillarX = heroX
        slamPillarZ = heroZ
        slamPillarLife = 0.42f
        shakeMag = maxOf(shakeMag, 0.72f)
        flashAlpha = 0.36f
        speedLineAlpha = 0.72f
        hitstop = 0.048f
        targetZoom = 1.09f

        rings.add(MenuRing(heroX, heroZ, 6.2f, hero.accentColor, 0.62f, 0.62f))
        rings.add(MenuRing(heroX, heroZ, 4.4f, hero.abilityColorHex, 0.46f, 0.46f))
        decals.add(MenuDecal(heroX, heroZ, 2.3f, 2.5f, 2.5f, rng.nextFloat() * 6.28f))
        if (decals.size > 6) decals.removeAt(0)

        spawnParticles(heroX, heroZ, hero.accentColor, 20, 8.2f)
        spawnSparkBurst(heroX, heroZ, hero.abilityColorHex, 14, 10.5f)
        pops.add(
            MenuPop(
                x = heroX,
                z = heroZ - 1.0f,
                text = if (rng.nextBoolean()) "THUNDER SLAM!" else "OVERCHARGE!",
                colorHex = hero.abilityColorHex,
                isCrit = true,
                life = 1.15f,
                maxLife = 1.15f,
            ),
        )

        val sorted = enemies.filter { it.spawnProgress >= 0.4f }
            .sortedBy { hypot(it.x - heroX, it.z - heroZ) }
            .take(5)
        var prevX = heroX
        var prevZ = heroZ
        for (e in sorted) {
            bolts.add(MenuBolt(prevX, prevZ, e.x, e.z, hero.accentColor, 0.38f, 0.38f, rng.nextInt()))
            prevX = e.x
            prevZ = e.z
            val dx = e.x - heroX
            val dz = e.z - heroZ
            val d = hypot(dx, dz).coerceAtLeast(0.05f)
            hitEnemy(e, 64f, dx / d, dz / d, 9.6f, isCrit = true)
        }
    }

    private fun hitEnemy(e: MenuEnemy, dmg: Float, pushX: Float, pushZ: Float, kb: Float, isCrit: Boolean) {
        e.hp -= dmg
        e.flash = 0.14f
        e.vx += pushX * kb
        e.vz += pushZ * kb
        comboCount++
        spawnParticles(e.x, e.z, if (isCrit) hero.abilityColorHex else e.colorHex, if (isCrit) 8 else 4, 5.2f)
        if (isCrit) {
            spawnSparkBurst(e.x, e.z, 0xFFFFFFFFL, 5, 7.2f)
            sparks.add(MenuSpark(e.x, e.z, 0xFFFFFFFFL, 0.16f, 0.16f))
        }

        if (pops.size < 9) {
            val label = if (isCrit) "CRIT ${(dmg * 115).toInt()}" else "${(dmg * 88).toInt()}"
            pops.add(
                MenuPop(
                    x = e.x + (rng.nextFloat() - 0.5f) * 0.55f,
                    z = e.z - 0.4f,
                    text = label,
                    colorHex = if (isCrit) hero.abilityColorHex else hero.accentColor,
                    isCrit = isCrit,
                    life = 0.88f,
                    maxLife = 0.88f,
                ),
            )
        }

        if (e.hp <= 0f) {
            e.dead = true
            koCount++
            rings.add(MenuRing(e.x, e.z, 1.8f, e.colorHex, 0.34f, 0.34f))
            spawnParticles(e.x, e.z, e.colorHex, 14, 6.8f)
            spawnSparkBurst(e.x, e.z, hero.abilityColorHex, 6, 8.2f)
            if (gems.size < 16 && rng.nextFloat() < 0.78f) {
                gems.add(MenuGem(e.x, e.z, if (rng.nextFloat() < 0.40f) hero.abilityColorHex else 0xFF3EEB91L, 7f))
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (i in enemies.indices.reversed()) {
            val e = enemies[i]
            if (e.dead) {
                enemies.removeAt(i)
                continue
            }
            if (e.spawnProgress < 1f) {
                e.spawnProgress = (e.spawnProgress + dt * 2.2f).coerceAtMost(1f)
                continue
            }
            if (e.flash > 0f) e.flash = (e.flash - dt).coerceAtLeast(0f)
            e.wobble += dt * (if (e.kind == MenuEnemyKind.DASHER) 10.5f else 6.2f)

            val dx = heroX - e.x
            val dz = heroZ - e.z
            val d = hypot(dx, dz).coerceAtLeast(0.05f)
            val ux = dx / d
            val uz = dz / d

            when (e.kind) {
                MenuEnemyKind.SPITTER -> {
                    val desired = 5.2f
                    val rad = ((d - desired) / 2.2f).coerceIn(-0.9f, 1.0f)
                    val tx = ux * rad - uz * 0.65f
                    val tz = uz * rad + ux * 0.65f
                    e.vx += (tx * e.speed - e.vx) * (dt * 4.5f).coerceAtMost(1f)
                    e.vz += (tz * e.speed - e.vz) * (dt * 4.5f).coerceAtMost(1f)
                    e.shootCd -= dt
                    e.chargeGlow = if (e.shootCd < 0.55f) (1f - e.shootCd / 0.55f).coerceIn(0f, 1f) else 0f
                    if (e.shootCd <= 0f && d < 9.5f) {
                        e.shootCd = 2.5f + rng.nextFloat() * 1.1f
                        e.chargeGlow = 0f
                        projectiles.add(MenuProjectile(e.x, e.z, ux * 5.6f, uz * 5.6f, 0xFFE879F9L, 2.2f))
                    }
                }
                MenuEnemyKind.DASHER -> {
                    e.shootCd -= dt
                    if (e.shootCd in 0f..0.48f && d < 6.8f) {
                        // Brief windup crouch/glow telegraph before dashing
                        e.chargeGlow = (1f - e.shootCd / 0.48f).coerceIn(0f, 1f)
                        e.vx *= 0.85f
                        e.vz *= 0.85f
                    } else if (e.shootCd < 0f && d < 7.2f) {
                        // Execute burst lunge!
                        e.chargeGlow = 0f
                        e.vx = ux * 11.2f
                        e.vz = uz * 11.2f
                        e.shootCd = 2.4f + rng.nextFloat() * 1.4f
                        spawnSparkBurst(e.x, e.z, e.colorHex, 4, 3.8f)
                    } else {
                        e.chargeGlow = 0f
                        e.vx += (ux * e.speed - e.vx) * (dt * 3.8f).coerceAtMost(1f)
                        e.vz += (uz * e.speed - e.vz) * (dt * 3.8f).coerceAtMost(1f)
                    }
                }
                else -> {
                    e.vx += (ux * e.speed - e.vx) * (dt * 3.8f).coerceAtMost(1f)
                    e.vz += (uz * e.speed - e.vz) * (dt * 3.8f).coerceAtMost(1f)
                }
            }

            // Soft separation from neighbors
            for (j in enemies.indices) {
                if (i == j) continue
                val o = enemies[j]
                val sdx = e.x - o.x
                val sdz = e.z - o.z
                val sd = hypot(sdx, sdz)
                val minD = e.radius + o.radius + 0.32f
                if (sd > 0.001f && sd < minD) {
                    val push = (minD - sd) * 3.8f * dt
                    e.vx += (sdx / sd) * push
                    e.vz += (sdz / sd) * push
                }
            }

            if (d < 1.15f) {
                e.vx -= ux * 6.5f * dt
                e.vz -= uz * 6.5f * dt
            }

            e.x = (e.x + e.vx * dt).coerceIn(-arenaHalfX, arenaHalfX)
            e.z = (e.z + e.vz * dt).coerceIn(-arenaHalfZ, arenaHalfZ)
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (i in projectiles.indices.reversed()) {
            val p = projectiles[i]
            p.x += p.vx * dt
            p.z += p.vz * dt
            p.life -= dt
            if (p.life <= 0f || hypot(p.x - heroX, p.z - heroZ) < 0.72f) {
                if (p.life > 0f) spawnSparkBurst(p.x, p.z, p.colorHex, 5, 4.2f)
                projectiles.removeAt(i)
            }
        }
    }

    private fun updateGems(dt: Float) {
        for (i in gems.indices.reversed()) {
            val g = gems[i]
            g.life -= dt
            val dx = heroX - g.x
            val dz = heroZ - g.z
            val d = hypot(dx, dz)
            if (d < 4.8f) {
                val pull = 10.5f * dt
                g.x += (dx / d.coerceAtLeast(0.05f)) * pull
                g.z += (dz / d.coerceAtLeast(0.05f)) * pull
            }
            if (d < 0.75f || g.life <= 0f) {
                if (d < 0.75f) spawnParticles(heroX, heroZ, g.colorHex, 3, 2.5f)
                gems.removeAt(i)
            }
        }
    }

    private fun updateEffects(dt: Float) {
        weaponEffects.removeAll { it.life -= dt; it.life <= 0f }
        slashes.removeAll { it.life -= dt; it.life <= 0f }
        bolts.removeAll { it.life -= dt; it.life <= 0f }
        rings.removeAll { it.life -= dt; it.life <= 0f }
        decals.removeAll { it.life -= dt; it.life <= 0f }
        ghosts.removeAll { it.life -= dt; it.life <= 0f }
        sparks.removeAll { it.life -= dt; it.life <= 0f }
        pops.removeAll { it.life -= dt; it.life <= 0f }
        dust.removeAll {
            it.x += it.vx * dt
            it.z += it.vz * dt
            it.life -= dt
            it.life <= 0f
        }
        for (i in particles.indices.reversed()) {
            val pt = particles[i]
            pt.x += pt.vx * dt
            pt.z += pt.vz * dt
            pt.vx *= 0.90f
            pt.vz *= 0.90f
            pt.life -= dt
            if (pt.life <= 0f) particles.removeAt(i)
        }
        val iter = bladeTrail.iterator()
        while (iter.hasNext()) {
            val bp = iter.next()
            bp.life -= dt
            if (bp.life <= 0f) iter.remove()
        }
    }

    private fun spawnEnemyAt(x: Float, z: Float, showRing: Boolean, instant: Boolean) {
        val roll = rng.nextFloat()
        val kind = when {
            roll < 0.34f -> MenuEnemyKind.BLOB
            roll < 0.56f -> MenuEnemyKind.DASHER
            roll < 0.74f -> MenuEnemyKind.SPITTER
            roll < 0.88f -> MenuEnemyKind.PHANTOM
            else -> MenuEnemyKind.BRUTE
        }
        val spec = when (kind) {
            MenuEnemyKind.BLOB -> EnemySpec(46f, 2.35f, 0.56f, 0xFF84CC16L)
            MenuEnemyKind.DASHER -> EnemySpec(36f, 3.65f, 0.48f, 0xFFF97316L)
            MenuEnemyKind.SPITTER -> EnemySpec(42f, 2.15f, 0.52f, 0xFFC084FCL)
            MenuEnemyKind.PHANTOM -> EnemySpec(52f, 2.65f, 0.56f, 0xFF38BDF8L)
            MenuEnemyKind.BRUTE -> EnemySpec(98f, 1.80f, 0.80f, 0xFFFF4D6DL)
        }
        // Showcase the same roster and body definitions used by the live arena.
        // Keep the choreography's tuned combat stats so the menu remains readable.
        val def = GameCatalog.allMonsters.random(rng)
        val model = Enemy(
            id = nextId,
            def = def,
            x = x,
            z = z,
            hp = spec.hp,
            maxHp = spec.hp,
            damage = def.damage,
            speed = spec.speed,
        )
        enemies.add(
            MenuEnemy(
                id = nextId++,
                model = model,
                kind = kind,
                x = x,
                z = z,
                hp = spec.hp,
                maxHp = spec.hp,
                speed = spec.speed,
                radius = spec.radius,
                colorHex = spec.colorHex,
                wobble = rng.nextFloat() * 6.28f,
                shootCd = 1.4f + rng.nextFloat() * 1.4f,
                spawnProgress = if (instant) 1f else 0f,
            ),
        )
        if (showRing) {
            rings.add(MenuRing(x, z, spec.radius * 2.8f, spec.colorHex, 0.45f, 0.45f))
        }
    }

    private fun spawnParticles(x: Float, z: Float, colorHex: Long, count: Int, speed: Float) {
        if (particles.size > 95) return
        repeat(count) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val sp = speed * (0.35f + rng.nextFloat() * 0.78f)
            val life = 0.24f + rng.nextFloat() * 0.34f
            particles.add(MenuParticle(x, z, cos(a) * sp, sin(a) * sp, colorHex, 2.6f + rng.nextFloat() * 3.4f, life, life, isStreak = false))
        }
    }

    private fun spawnSparkBurst(x: Float, z: Float, colorHex: Long, count: Int, speed: Float) {
        if (particles.size > 105) return
        repeat(count) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val sp = speed * (0.55f + rng.nextFloat() * 0.70f)
            val life = 0.22f + rng.nextFloat() * 0.24f
            particles.add(MenuParticle(x, z, cos(a) * sp, sin(a) * sp, colorHex, 3.0f + rng.nextFloat() * 2.8f, life, life, isStreak = true))
        }
    }

    private fun findNearestEnemy(x: Float, z: Float): MenuEnemy? {
        var best: MenuEnemy? = null
        var bestDist = Float.MAX_VALUE
        for (e in enemies) {
            if (e.spawnProgress < 0.4f) continue
            val d = hypot(e.x - x, e.z - z)
            if (d < bestDist) {
                bestDist = d
                best = e
            }
        }
        return best
    }

    private fun angleDiff(a: Float, b: Float): Float {
        var d = (a - b) % (2f * PI.toFloat())
        if (d > PI.toFloat()) d -= 2f * PI.toFloat()
        if (d < -PI.toFloat()) d += 2f * PI.toFloat()
        return abs(d)
    }

    private data class EnemySpec(val hp: Float, val speed: Float, val radius: Float, val colorHex: Long)
}

internal enum class MenuEnemyKind { BLOB, DASHER, SPITTER, PHANTOM, BRUTE }

internal enum class MenuShowcaseKind(val label: String) { HERO("HERO"), WEAPON("WEAPON"), RELIC("RELIC") }

internal data class MenuShowcaseEntry(
    val kind: MenuShowcaseKind,
    val title: String,
    val subtitle: String,
    val colorHex: Long,
    val index: Int,
    val total: Int,
    val artId: Int,
    val hero: HeroType? = null,
    val weapon: WeaponType? = null,
    val relic: RelicDef? = null,
) {
    companion object {
        fun hero(hero: HeroType) = MenuShowcaseEntry(
            kind = MenuShowcaseKind.HERO,
            title = hero.displayName,
            subtitle = "${hero.perkSummary}  •  ${hero.abilityName}  •  ${hero.startingWeapon.displayName}",
            colorHex = hero.accentColor,
            index = HeroType.entries.indexOf(hero) + 1,
            total = HeroType.entries.size,
            artId = CollectionArt.hero(hero, (1..3).random()),
            hero = hero,
        )
    }
}

internal class MenuWeaponEffect(
    val tag: String,
    val x1: Float,
    val z1: Float,
    val x2: Float,
    val z2: Float,
    val colorHex: Long,
    val angle: Float,
    var life: Float,
    val maxLife: Float = life,
)

internal class MenuEnemy(
    val id: Int,
    val model: Enemy,
    val kind: MenuEnemyKind,
    var x: Float,
    var z: Float,
    var hp: Float,
    val maxHp: Float,
    val speed: Float,
    val radius: Float,
    val colorHex: Long,
    var vx: Float = 0f,
    var vz: Float = 0f,
    var flash: Float = 0f,
    var wobble: Float = 0f,
    var shootCd: Float = 2f,
    var chargeGlow: Float = 0f,
    var spawnProgress: Float = 1f,
    var dead: Boolean = false,
)

internal class MenuProjectile(var x: Float, var z: Float, val vx: Float, val vz: Float, val colorHex: Long, var life: Float)
internal class MenuGem(var x: Float, var z: Float, val colorHex: Long, var life: Float)

internal class MenuSlash(
    val x: Float,
    val z: Float,
    val angle: Float,
    val radius: Float,
    val sweepDir: Float,
    val colorHex: Long,
    var life: Float,
    val maxLife: Float,
    val isHeavy: Boolean,
    val isFullRing: Boolean = false,
)

internal class MenuBolt(val x1: Float, val z1: Float, val x2: Float, val z2: Float, val colorHex: Long, var life: Float, val maxLife: Float, val seed: Int)
internal class MenuRing(val x: Float, val z: Float, val maxR: Float, val colorHex: Long, var life: Float, val maxLife: Float, val shrinking: Boolean = false)
internal class MenuDecal(val x: Float, val z: Float, val radius: Float, var life: Float, val maxLife: Float, val angle: Float)
internal class MenuParticle(var x: Float, var z: Float, var vx: Float, var vz: Float, val colorHex: Long, val size: Float, var life: Float, val maxLife: Float, val isStreak: Boolean)
internal class MenuSpark(val x: Float, val z: Float, val colorHex: Long, var life: Float, val maxLife: Float)
internal class MenuGhost(val x: Float, val z: Float, val facing: Float, var life: Float, val maxLife: Float, val colorHex: Long)
internal class MenuPop(val x: Float, val z: Float, val text: String, val colorHex: Long, val isCrit: Boolean, var life: Float, val maxLife: Float)
internal class MenuDust(var x: Float, var z: Float, val vx: Float, val vz: Float, val radius: Float, var life: Float, val maxLife: Float)
internal class BladePoint(val x: Float, val z: Float, val jumpY: Float, val colorHex: Long, var life: Float, val maxLife: Float)
internal class AmbientShard(val baseX: Float, val baseZ: Float, val height: Float, val phase: Float, val speed: Float, val size: Float, val isAmber: Boolean)
