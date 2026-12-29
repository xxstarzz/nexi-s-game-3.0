package com.example.game

import com.example.audio.SoundEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private fun GameEngine.pickRingSpawnPos(minDist: Float, maxDist: Float, radius: Float): Pair<Float, Float> {
    var x = playerX
    var z = playerZ
    var tries = 0
    val half = PlaygroundWorld.currentArenaHalf()
    do {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val d = minDist + rng.nextFloat() * (maxDist - minDist)
        x = (playerX + cos(a) * d).coerceIn(-half + 2.5f, half - 2.5f)
        z = (playerZ + sin(a) * d).coerceIn(-half + 2.5f, half - 2.5f)
        tries++
    } while (PlaygroundWorld.hitsWall(x, z, radius) && tries < 28)
    return x to z
}

private fun GameEngine.randomPowerPickupKind(): PickupKind {
    val roll = rng.nextFloat()
    return when {
        roll < 0.25f -> PickupKind.HEAL
        roll < 0.45f -> PickupKind.MAGNET
        roll < 0.65f -> PickupKind.FRENZY
        roll < 0.83f -> PickupKind.FREEZE
        else -> PickupKind.GIANT
    }
}

fun GameEngine.spawnEnemy(def: MonsterDef, forceElite: Boolean = false, empowered: Boolean = false) {
    val (x, z) = if (def.ranged) pickRingSpawnPos(19f, 36f, 1.2f) else pickRingSpawnPos(14f, 34f, 1.2f)

    val waveIdx = (wave - 1).coerceAtLeast(0)
    val timeScale = 1f + (runElapsedTime / 120f) * 0.28f
    val intraWave = 1f + currentWaveProgress() * 0.18f

    val stageDmgMult = PlaygroundWorld.mobDamageTierMultiplier(wave)
    var hpMul = difficulty.hpMult * (1f + waveIdx * 0.24f) * (1.06f.pow(waveIdx)) * timeScale * intraWave
    var dmgMul = difficulty.hpMult * stageDmgMult * (1f + waveIdx * 0.14f + (runElapsedTime / 150f) * 0.20f)
    var spdMul = difficulty.spdMult * (1f + waveIdx * 0.055f + currentWaveProgress() * 0.06f).coerceAtMost(1.85f)
    if (empowered) { hpMul *= 1.55f; dmgMul *= 1.30f; spdMul *= 1.10f }
    if (activeDailyModifier == DailyModifier.DOUBLE_SPEED) spdMul *= 1.28f

    val baseEliteChance = when {
        wave >= 3 -> ((wave - 1) * 0.065f).coerceAtMost(0.45f)
        wave == 2 -> if (difficulty == Difficulty.CHAOS) 0.16f else 0.10f
        else -> if (difficulty == Difficulty.CHAOS) 0.10f else 0.06f
    }
    val eliteChance = if (activeDailyModifier == DailyModifier.ELITE_SWARM) (baseEliteChance + 0.28f).coerceAtMost(0.75f) else baseEliteChance
    val isElite = forceElite || empowered || rng.nextFloat() < eliteChance
    val trait = if (isElite) EliteTrait.entries.random(rng) else null
    if (isElite) {
        hpMul *= 2.0f
        dmgMul *= 1.35f
        spdMul *= 1.16f
        when (trait) {
            EliteTrait.BERSERKER -> {
                spdMul *= 1.22f
                dmgMul *= 1.15f
            }
            EliteTrait.FROSTBORN -> hpMul *= 1.10f
            EliteTrait.STORMLORD -> dmgMul *= 1.10f
            EliteTrait.IRONCLAD -> {
                hpMul *= 1.30f
                spdMul *= 0.92f
            }
            null -> Unit
        }
    }

    enemies.add(
        Enemy(
            id = allocId(),
            def = def,
            x = x,
            z = z,
            hp = def.hp * hpMul * if (empowered) 0.68f else 1f,
            maxHp = def.hp * hpMul * if (empowered) 0.68f else 1f,
            damage = def.damage * dmgMul,
            speed = def.speed * spdMul,
            isElite = isElite,
            empoweredMinion = empowered,
            eliteTrait = trait,
            attackCd = (0.7f + rng.nextFloat() * 1.2f) * (1f - waveIdx * 0.04f).coerceAtLeast(0.5f),
            specialCd = 2.4f + rng.nextFloat() * 1.6f,
        )
    )
}

fun GameEngine.triggerMidWaveEvent() {
    when (rng.nextInt(3)) {
        0 -> {
            // Golden Loot Goblin
            val (gx, gz) = pickRingSpawnPos(12f, 20f, 1.0f)
            val hp = (115f + wave * 42f) * difficulty.hpMult
            val spd = (7.2f + (wave * 0.16f).coerceAtMost(2.0f)) * difficulty.spdMult
            val gobDef = MonsterDef(
                id = "goblin",
                name = "Golden Goblin",
                minWave = 1,
                radius = 0.88f,
                bodyHex = 0xFFFFD43B,
                hp = hp,
                speed = spd,
                damage = 6f,
                xp = 65 + wave * 12,
                gold = 55 + wave * 14,
                shape = "goblin",
            )
            enemies.add(
                Enemy(
                    id = allocId(),
                    def = gobDef,
                    x = gx,
                    z = gz,
                    hp = hp,
                    maxHp = hp,
                    damage = 6f,
                    speed = spd,
                    isGoblin = true,
                )
            )
            rings.add(ShockRing(gx, gz, 4.2f, 0xFFFFD43BL, 0.45f, 0.45f))
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
            showToast("EVENT: GOLDEN LOOT GOBLIN!")
        }

        1 -> {
            // Meteor Supply Drop
            val (sx, sz) = pickRingSpawnPos(7f, 14f, 1.2f)
            crates.add(Crate(allocId(), sx, sz, 22f, isChest = true))
            val p1 = listOf(PickupKind.FRENZY, PickupKind.FREEZE, PickupKind.GIANT).random(rng)
            val p2 = listOf(PickupKind.HEAL, PickupKind.MAGNET).random(rng)
            pickups.add(WorldPickup(sx - 1.6f, sz, p1))
            pickups.add(WorldPickup(sx + 1.6f, sz, p2))
            rings.add(ShockRing(sx, sz, 5.2f, 0xFFFFB830L, 0.45f, 0.45f))
            spawnParticles(sx, 1.2f, sz, 0xFFFFB830L, 16)
            shakeMag = max(shakeMag, 0.35f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.65f)
            showToast("EVENT: METEOR SUPPLY DROP!")
        }

        else -> {
            // Swarm Rush
            val pack = (6 + wave).coerceAtMost(14)
            repeat(pack) {
                if (enemies.size < maxActiveEnemies() + 8) {
                    spawnEnemy(GameCatalog.pickEnemyDef(wave, rng), forceElite = it == 0)
                }
            }
            rings.add(ShockRing(playerX, playerZ, 7.5f, 0xFFFF4D6DL, 0.45f, 0.45f))
            soundEngine.play(SoundEngine.Sfx.WAVE_CLEAR, 0.65f)
            showToast("EVENT: SWARM RUSH!")
        }
    }
}

fun GameEngine.spawnBoss() {
    val tier = (wave / 5).coerceAtLeast(1)
    val (bx, bz) = pickRingSpawnPos(20f, 30f, 1.9f)
    val hp = (320f + (tier - 1) * 240f) * (1.15f.pow((tier - 1).coerceAtLeast(0))) * difficulty.hpMult
    val dmg = (26f + (tier - 1) * 9f) * difficulty.hpMult * PlaygroundWorld.mobDamageTierMultiplier(wave)
    val baseSpd = (2.6f + (tier - 1) * 0.35f).coerceAtMost(4.5f) * difficulty.spdMult

    val (id, title, bodyHex, radius, spdScale) = when ((tier - 1) % 4) {
        1 -> listOf("boss_wyrm", "INFERNO WYRM LV.$tier", 0xFFFF5722L, 1.65f, 1.22f)
        2 -> listOf("boss_titan", "FROST TITAN LV.$tier", 0xFF38BDF8L, 1.88f, 0.92f)
        3 -> listOf("boss_overlord", "CYBER OVERLORD LV.$tier", 0xFFEC4899L, 1.72f, 1.12f)
        else -> listOf("boss_blob", "KING BLOB LV.$tier", 0xFF8B5CF6L, 1.68f, 1.0f)
    }

    val bossDef = MonsterDef(
        id = id as String,
        name = title as String,
        minWave = 5,
        radius = radius as Float,
        bodyHex = bodyHex as Long,
        hp = hp,
        speed = baseSpd * (spdScale as Float),
        damage = dmg,
        xp = 120 + tier * 40,
        gold = 40 + tier * 15,
        shape = "boss",
    )
    enemies.add(
        Enemy(
            id = allocId(),
            def = bossDef,
            x = bx,
            z = bz,
            hp = hp,
            maxHp = hp,
            damage = dmg,
            speed = bossDef.speed,
            isBoss = true,
            attackCd = (2.3f - (tier - 1) * 0.15f).coerceAtLeast(1.4f),
        )
    )
    soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.8f)
    shakeMag = max(shakeMag, 0.55f)
    showToast("${bossDef.name}!")
    repeat(2) { spawnEnemy(GameCatalog.pickEnemyDef(wave, rng), forceElite = true, empowered = true) }
}

fun GameEngine.updateWeapons(dt: Float) {
    val count = weapons.size
    if (count == 0) return
    val aoe = effectiveAoe()
    val atkSpd = effectiveAtkSpd()
    // Find nearest living enemy once per frame without allocating intermediate lists
    var nearest: Enemy? = null
    var nearestDistSq = Float.MAX_VALUE
    for (ei in 0 until enemies.size) {
        val e = enemies[ei]
        if (e.dead) continue
        val dx = e.x - playerX
        val dz = e.z - playerZ
        val dSq = dx * dx + dz * dz
        if (dSq < nearestDistSq) {
            nearestDistSq = dSq
            nearest = e
        }
    }
    for (i in 0 until count) {
        val w = weapons[i]
        val swingDecay = when (w.type) {
            WeaponType.DAGGER, WeaponType.DRILL, WeaponType.SAW, WeaponType.SLINGSHOT, WeaponType.SHURIKEN -> 5.6f
            WeaponType.HAMMER, WeaponType.THUNDER_AXE, WeaponType.SCYTHE, WeaponType.CANNON, WeaponType.METEOR_ROD -> 3.3f
            else -> 4.3f
        }
        w.swingProgress = (w.swingProgress - dt * swingDecay).coerceAtLeast(0f)
        w.timer -= dt
        val reach = w.type.range * aoe + 2f
        val tgt = nearest
        val manualAim = mouseAimActive && (!autoAim || manualAimHeld)
        w.aimAngle = when {
            manualAim -> mouseAimAngle
            autoAim && tgt != null && nearestDistSq <= reach * reach -> atan2(tgt.x - playerX, tgt.z - playerZ)
            mouseAimActive -> mouseAimAngle
            else -> playerFacing
        }
        if (w.timer <= 0f) {
            w.timer = (w.type.cd * w.rarity.cooldownMult / atkSpd).coerceAtLeast(0.12f)
            fireWeapon(w)
            w.swingProgress = 1f
        }
    }
}

private fun GameEngine.fireWeapon(w: WeaponInstance) {
    val def = w.type
    val isEvo = w.rarity == Rarity.AWAKENED
    val dmg = def.dmg * effectiveDmgMult() * w.rarity.damageMult
    val kb = def.knockback * effectiveKnockback()
    val range = def.range * effectiveAoe() * if (isEvo) 1.18f else 1f
    val aim = w.aimAngle
    val action = when (def) {
        WeaponType.SLINGSHOT,
        WeaponType.SHOTGUN,
        WeaponType.CROSSBOW,
        WeaponType.CANNON,
        WeaponType.SPEAR,
        WeaponType.ICE_LANCE,
        WeaponType.BOOMERANG,
        WeaponType.CHAKRAM,
        WeaponType.SHURIKEN,
        -> HeroAction.SHOOT

        WeaponType.AURA,
        WeaponType.LIGHTNING,
        WeaponType.FIREWAND,
        WeaponType.FROST_STAFF,
        WeaponType.POISON_FLASK,
        WeaponType.LASER_BEAM,
        WeaponType.METEOR_ROD,
        WeaponType.SOLAR_ORB,
        WeaponType.VOID_TOME,
        -> HeroAction.CAST

        else -> HeroAction.MELEE
    }
    if (w === weapons.firstOrNull() || heroAction == HeroAction.NONE) {
        triggerHeroAction(
            action = action,
            angle = aim,
            duration = when (action) {
                HeroAction.SHOOT -> 0.72f
                HeroAction.CAST -> 0.78f
                else -> 0.86f
            },
            accentHex = if (isEvo) 0xFFFF4D6DL else def.accentHex,
        )
    }
    if (action == HeroAction.SHOOT || action == HeroAction.CAST) {
        val muzzleX = playerX + sin(aim) * 0.72f
        val muzzleZ = playerZ + cos(aim) * 0.72f
        spawnParticles(muzzleX, 1.05f, muzzleZ, if (isEvo) 0xFFFF4D6DL else def.accentHex, if (action == HeroAction.SHOOT) 3 else 2)
    }
    val prevSource = currentDamageSourceKey
    currentDamageSourceKey = def.name
    try {
        when (def) {
        WeaponType.BAT -> {
            var hit = false
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                if (isEvo || abs(normAngle(ang - aim)) < 1.25f) {
                    hitEnemy(e, dmg, kb, ang)
                    hit = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg)
                    hit = true
                }
            }
            if (hit) {
                playerAttackTimer = 0.92f
                playerAttackAngle = aim
                soundEngine.play(SoundEngine.Sfx.BONK, 0.55f)
                shakeMag = max(shakeMag, 0.14f)
            }
            if (isEvo) {
                rings.add(ShockRing(playerX, playerZ, range, 0xFFFF4D6DL, 0.28f, 0.28f))
            } else {
                rings.add(ShockRing(playerX + sin(aim) * 1.4f, playerZ + cos(aim) * 1.4f, range * 0.58f, def.accentHex, 0.2f, 0.2f))
            }
        }

        WeaponType.SLINGSHOT -> {
            val offsets = if (isEvo) listOf(-0.14f, 0f, 0.14f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.65f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.34f)
        }

        WeaponType.AURA -> {
            rings.add(ShockRing(playerX, playerZ, range, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.32f, 0.32f))
            var hitAny = false
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    if (isEvo) e.freezeTimer = max(e.freezeTimer, 0.45f)
                    hitAny = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg)
                    hitAny = true
                }
            }
            if (hitAny) {
                playerAttackTimer = max(playerAttackTimer, 0.55f)
                playerAttackAngle = aim
            }
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.36f)
        }

        WeaponType.BOOMERANG -> {
            val offsets = if (isEvo) listOf(-0.24f, 0.24f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(
                        playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed,
                        dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, life = 3.2f, isBoomerang = true
                    )
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.78f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.38f)
        }

        WeaponType.SHOTGUN -> {
            val halfSpan = if (isEvo) 4 else 2
            val step = if (isEvo) 0.14f else 0.19f
            for (i in -halfSpan..halfSpan) {
                val a = aim + i * step
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range)
                )
            }
            playerAttackTimer = 0.95f
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.45f)
            shakeMag = max(shakeMag, 0.16f)
        }

        WeaponType.LIGHTNING -> {
            val chainCap = if (isEvo) 8 else 3 + (w.rarity.tier - 1)
            val targets = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < range + it.def.radius }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(chainCap)
            if (targets.isNotEmpty()) {
                playerAttackTimer = max(playerAttackTimer, 0.75f)
                playerAttackAngle = atan2(targets.first().x - playerX, targets.first().z - playerZ)
                var prevX = playerX
                var prevZ = playerZ
                for (t in targets) {
                    hitEnemy(t, dmg, kb, atan2(t.x - playerX, t.z - playerZ))
                    bolts.add(LightningBolt(prevX, prevZ, t.x, t.z, if (isEvo) 0xFFFF4D6DL else 0xFF7DD3FCL))
                    prevX = t.x
                    prevZ = t.z
                }
                soundEngine.play(SoundEngine.Sfx.ZAP, 0.46f)
            }
        }

        WeaponType.FIREWAND -> {
            val offsets = if (isEvo) listOf(-0.22f, 0f, 0.22f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, isFireball = true)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.85f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.44f)
        }

        WeaponType.SAW -> {
            var hitAny = false
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    hitAny = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg)
                    hitAny = true
                }
            }
            if (isEvo) {
                for (k in 0 until 4) {
                    val a = worldTime * 2.5f + k * (PI.toFloat() / 2f)
                    projectiles.add(
                        Projectile(playerX, playerZ, sin(a) * 14f, cos(a) * 14f, dmg * 0.85f, kb, false, 0xFFFF4D6DL, 8.5f, life = 0.65f)
                    )
                }
                hitAny = true
            }
            if (hitAny) {
                playerAttackTimer = max(playerAttackTimer, 0.50f)
                playerAttackAngle = aim
            }
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.25f)
        }

        WeaponType.SPEAR -> {
            val offsets = if (isEvo) listOf(-0.16f, 0f, 0.16f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, life = 1.0f, pierces = true)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.65f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.42f)
        }

        WeaponType.FROST_STAFF -> {
            val offsets = if (isEvo) listOf(-0.20f, 0f, 0.20f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, chills = true, pierces = isEvo)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.68f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.36f)
        }

        WeaponType.SCYTHE -> {
            val arc = if (isEvo) PI.toFloat() else 1.75f
            var hitAny = false
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                if (isEvo || abs(normAngle(ang - aim)) < arc) {
                    hitEnemy(e, dmg, kb, ang)
                    hitAny = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg); hitAny = true
                }
            }
            rings.add(ShockRing(playerX + sin(aim) * 1.1f, playerZ + cos(aim) * 1.1f, range * 0.72f, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.28f, 0.28f))
            if (hitAny) {
                playerAttackTimer = max(playerAttackTimer, 0.85f)
                playerAttackAngle = aim
                soundEngine.play(SoundEngine.Sfx.BONK, 0.56f)
            }
        }

        WeaponType.CHAKRAM -> {
            val offsets = if (isEvo) listOf(-0.36f, -0.12f, 0.12f, 0.36f) else listOf(-0.20f, 0.20f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, life = 2.8f, isBoomerang = true, burns = isEvo)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.72f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.40f)
        }

        WeaponType.CROSSBOW -> {
            val offsets = if (isEvo) listOf(-0.18f, -0.09f, 0f, 0.09f, 0.18f) else listOf(-0.10f, 0f, 0.10f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, pierces = isEvo)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.62f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.38f)
        }

        WeaponType.HAMMER -> {
            rings.add(ShockRing(playerX, playerZ, range, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.36f, 0.36f))
            var linked = 0
            val boltCap = if (isEvo) 6 else 3
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    if (linked < boltCap) {
                        bolts.add(LightningBolt(playerX, playerZ, e.x, e.z, 0xFFFDE047L))
                        linked++
                    }
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            playerAttackTimer = max(playerAttackTimer, 0.90f)
            playerAttackAngle = aim
            shakeMag = max(shakeMag, 0.22f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.62f)
        }

        WeaponType.POISON_FLASK -> {
            val offsets = if (isEvo) listOf(-0.24f, 0f, 0.24f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, isFireball = true, burns = true)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.72f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.38f)
        }

        WeaponType.DAGGER -> {
            var hitAny = false
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                if (isEvo || abs(normAngle(ang - aim)) < 1.35f) {
                    hitEnemy(e, dmg * if (rng.nextFloat() < 0.22f) 1.5f else 1f, kb, ang)
                    hitAny = true
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) {
                    damageCrate(c, dmg); hitAny = true
                }
            }
            if (hitAny) {
                playerAttackTimer = max(playerAttackTimer, 0.45f)
                playerAttackAngle = aim
                soundEngine.play(SoundEngine.Sfx.SHOOT, 0.32f)
            }
        }

        WeaponType.LASER_BEAM -> {
            val offsets = if (isEvo) listOf(-0.18f, 0f, 0.18f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                bolts.add(LightningBolt(playerX, playerZ, playerX + sin(a) * range, playerZ + cos(a) * range, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.24f, 0.24f))
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    val d = hypot(e.x - playerX, e.z - playerZ)
                    if (d <= range && abs(normAngle(atan2(e.x - playerX, e.z - playerZ) - a)) < 0.20f) {
                        hitEnemy(e, dmg, kb, a)
                    }
                }
            }
            playerAttackTimer = max(playerAttackTimer, 0.72f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.48f)
        }

        WeaponType.METEOR_ROD -> {
            val strikes = if (isEvo) 3 else 1
            val targets = enemies.filter { !it.dead }.sortedBy { hypot(it.x - playerX, it.z - playerZ) }.take(strikes)
            for (i in 0 until strikes) {
                val tx = if (i < targets.size) targets[i].x else playerX + sin(aim + i * 1.4f) * 5.0f
                val tz = if (i < targets.size) targets[i].z else playerZ + cos(aim + i * 1.4f) * 5.0f
                val r = 4.0f * effectiveAoe()
                rings.add(ShockRing(tx, tz, r, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.44f, 0.44f))
                spawnParticles(tx, 1.1f, tz, 0xFFFEF08AL, 12)
                for (e in enemies.toList()) {
                    if (!e.dead && hypot(e.x - tx, e.z - tz) < r + e.def.radius) {
                        hitEnemy(e, dmg, kb, atan2(e.x - tx, e.z - tz))
                    }
                }
            }
            playerAttackTimer = max(playerAttackTimer, 0.85f)
            playerAttackAngle = aim
            shakeMag = max(shakeMag, 0.24f)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.56f)
        }

        WeaponType.WHIP -> {
            val ex = playerX + sin(aim) * range
            val ez = playerZ + cos(aim) * range
            bolts.add(LightningBolt(playerX, playerZ, ex, ez, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.22f, 0.22f))
            if (isEvo) {
                bolts.add(LightningBolt(playerX, playerZ, playerX - sin(aim) * range, playerZ - cos(aim) * range, def.accentHex, 0.22f, 0.22f))
            }
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                val diff = abs(normAngle(atan2(e.x - playerX, e.z - playerZ) - aim))
                if (d <= range + e.def.radius && (diff < 0.34f || (isEvo && diff > PI.toFloat() - 0.34f))) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    e.burnTimer = max(e.burnTimer, 2.2f)
                }
            }
            playerAttackTimer = max(playerAttackTimer, 0.65f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.42f)
        }

        WeaponType.SHURIKEN -> {
            val halfSpan = if (isEvo) 2 else 1
            for (i in -halfSpan..halfSpan) {
                val a = aim + i * 0.22f
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, pierces = isEvo)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.56f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.36f)
        }

        WeaponType.SHIELD_BASH -> {
            rings.add(ShockRing(playerX, playerZ, range, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.32f, 0.32f))
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb * (if (isEvo) 1.35f else 1f), atan2(e.x - playerX, e.z - playerZ))
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            playerAttackTimer = max(playerAttackTimer, 0.72f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.BONK, 0.58f)
        }

        WeaponType.CANNON -> {
            val offsets = if (isEvo) listOf(-0.20f, 0.20f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, isFireball = true)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.90f)
            playerAttackAngle = aim
            shakeMag = max(shakeMag, 0.24f)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.56f)
        }

        WeaponType.KATANA -> {
            val offsets = if (isEvo) listOf(-0.24f, 0f, 0.24f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 21f, cos(a) * 21f, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range * 1.9f, life = 0.55f, pierces = true)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.62f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.BONK, 0.44f)
        }

        WeaponType.SOLAR_ORB -> {
            rings.add(ShockRing(playerX, playerZ, range, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.38f, 0.38f))
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    e.burnTimer = max(e.burnTimer, 2.8f)
                }
            }
            playerAttackTimer = max(playerAttackTimer, 0.66f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.44f)
        }

        WeaponType.VOID_TOME -> {
            rings.add(ShockRing(playerX, playerZ, range, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.40f, 0.40f))
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d in 1.1f..range) {
                    val pull = if (e.isBoss) 0.9f else (if (isEvo) 3.4f else 2.4f)
                    val res = PlaygroundWorld.resolveWalls(e.x + (playerX - e.x) / d * pull, e.z + (playerZ - e.z) / d * pull, e.def.radius)
                    e.x = res.first
                    e.z = res.second
                    hitEnemy(e, dmg, 0f, atan2(playerX - e.x, playerZ - e.z))
                }
            }
            playerAttackTimer = max(playerAttackTimer, 0.72f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.46f)
        }

        WeaponType.DRILL -> {
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                if (isEvo || abs(normAngle(ang - aim)) < 0.72f) {
                    hitEnemy(e, dmg, kb, ang)
                }
            }
            playerAttackTimer = max(playerAttackTimer, 0.35f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.24f)
        }

        WeaponType.ICE_LANCE -> {
            val offsets = if (isEvo) listOf(-0.18f, 0f, 0.18f) else listOf(0f)
            for (off in offsets) {
                val a = aim + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * def.speed, cos(a) * def.speed, dmg, kb, false, if (isEvo) 0xFFFF4D6DL else def.accentHex, range, life = 0.95f, pierces = true, chills = true)
                )
            }
            playerAttackTimer = max(playerAttackTimer, 0.66f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.40f)
        }

        WeaponType.THUNDER_AXE -> {
            var linked = 0
            val boltCap = if (isEvo) 6 else 2
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d > range + e.def.radius) continue
                val ang = atan2(e.x - playerX, e.z - playerZ)
                if (isEvo || abs(normAngle(ang - aim)) < 1.55f) {
                    hitEnemy(e, dmg, kb, ang)
                    if (linked < boltCap) {
                        bolts.add(LightningBolt(playerX, playerZ, e.x, e.z, 0xFF38BDF8L))
                        linked++
                    }
                }
            }
            rings.add(ShockRing(playerX, playerZ, range * 0.8f, if (isEvo) 0xFFFF4D6DL else def.accentHex, 0.30f, 0.30f))
            playerAttackTimer = max(playerAttackTimer, 0.82f)
            playerAttackAngle = aim
            soundEngine.play(SoundEngine.Sfx.BONK, 0.56f)
        }
    }
    } finally {
        currentDamageSourceKey = prevSource
    }
}

private fun GameEngine.applyElementalSynergy(e: Enemy, incomingElement: WeaponElement, baseDmg: Float) {
    if (incomingElement == WeaponElement.NONE || e.dead) return
    when (incomingElement) {
        WeaponElement.FIRE -> e.fireTimer = 4.0f
        WeaponElement.FROST -> e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 0.75f else 1.5f)
        WeaponElement.LIGHTNING -> e.shockTimer = 3.5f
        WeaponElement.POISON -> e.poisonTimer = 4.5f
        WeaponElement.VOID -> e.voidTimer = 3.8f
        WeaponElement.NONE -> Unit
    }
    val (name, color, radius, bonusMult, kb) = when {
        (incomingElement == WeaponElement.LIGHTNING && e.freezeTimer > 0.05f) ||
            (incomingElement == WeaponElement.FROST && e.shockTimer > 0.05f) -> {
            e.freezeTimer = 0f
            e.shockTimer = 0f
            SynergySpec("SHATTER!", 0xFF7DD3FCL, 4.4f, 0.85f, 10f)
        }
        (incomingElement == WeaponElement.FIRE && e.poisonTimer > 0.05f) ||
            (incomingElement == WeaponElement.POISON && e.fireTimer > 0.05f) -> {
            e.fireTimer = 0f
            e.poisonTimer = 0f
            SynergySpec("TOXIC BLAST!", 0xFFA3E635L, 4.8f, 0.90f, 11f)
        }
        (incomingElement == WeaponElement.FIRE && e.shockTimer > 0.05f) ||
            (incomingElement == WeaponElement.LIGHTNING && e.fireTimer > 0.05f) -> {
            e.fireTimer = 0f
            e.shockTimer = 0f
            SynergySpec("OVERLOAD!", 0xFFFACC15L, 4.6f, 0.80f, 16f)
        }
        (incomingElement == WeaponElement.VOID && e.freezeTimer > 0.05f) ||
            (incomingElement == WeaponElement.FROST && e.voidTimer > 0.05f) -> {
            e.voidTimer = 0f
            e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 1.1f else 2.2f)
            SynergySpec("ZERO NOVA!", 0xFFC084FCL, 5.0f, 0.78f, 6f)
        }
        else -> return
    }
    synergyCount++
    val burstDmg = (baseDmg * bonusMult + wave * 6f).coerceAtLeast(18f)
    rings.add(ShockRing(e.x, e.z, radius, color, 0.42f, 0.42f))
    spawnParticles(e.x, 1.0f, e.z, color, 14)
    addText(e.x, e.def.radius * 2.5f + 0.5f, e.z, name, color, 20f)
    soundEngine.play(SoundEngine.Sfx.ZAP, 0.58f)
    shakeMag = max(shakeMag, 0.28f)
    val prev = currentDamageSourceKey
    currentDamageSourceKey = "SYNERGY"
    try {
        for (other in enemies.toList()) {
            if (other.dead) continue
            if (hypot(other.x - e.x, other.z - e.z) <= radius + other.def.radius) {
                applyDamageToEnemy(other, burstDmg)
                other.flash = 0.14f
                val ka = atan2(other.x - e.x, other.z - e.z)
                val kbMul = if (other.isBoss) 0.25f else 1f
                other.vx += sin(ka) * kb * kbMul
                other.vz += cos(ka) * kb * kbMul
                recordDamage("SYNERGY", burstDmg)
                if (other.hp <= 0f) killEnemy(other)
            }
        }
    } finally {
        currentDamageSourceKey = prev
    }
}

private data class SynergySpec(
    val name: String,
    val color: Long,
    val radius: Float,
    val bonusMult: Float,
    val kb: Float,
)

fun GameEngine.hitEnemy(e: Enemy, dmg: Float, kb: Float, ang: Float) {
    if (e.dead || e.invulnerableTimer > 0f) return
    val isCrit = rng.nextFloat() < effectiveCritChance()
    var finalDmg = if (isCrit) dmg * stats.critDmg else dmg
    if (e.def.armored) finalDmg *= 0.72f
    if (e.eliteTrait == EliteTrait.IRONCLAD) finalDmg *= 0.82f
    if (e.isElite && hasRelic("blood_fang")) finalDmg *= 1.10f
    if (e.isBoss && !e.berserkTriggered && e.hp - finalDmg <= e.maxHp * 0.12f) {
        e.berserkTriggered = true
        e.invulnerableTimer = 5f
        e.hp = e.maxHp * 0.12f
        e.phase2 = true
        rings.add(ShockRing(e.x, e.z, 12f, 0xFFFF2438L, 0.78f, 0.78f))
        spawnParticles(e.x, e.def.radius, e.z, 0xFFFF2438L, 32)
        addText(e.x, e.def.radius * 2.8f, e.z, "BERSERK • INVULNERABLE", 0xFFFF5265L, 22f)
        showToast("${e.def.name} BERSERK! 5 SECONDS!")
        shakeMag = max(shakeMag, 0.75f)
        soundEngine.play(SoundEngine.Sfx.MEGABONK, 1.0f)
        return
    }
    e.hp -= finalDmg
    e.flash = 0.13f
    e.hurtAnim = 1f
    e.hurtDirX = sin(ang)
    e.hurtDirZ = cos(ang)
    recordDamage(currentDamageSourceKey, finalDmg)

    // Elemental reaction check driven by active weapon source
    val srcKey = currentDamageSourceKey
    if (srcKey != null && srcKey != "SYNERGY" && !srcKey.startsWith("ABILITY_")) {
        val wt = runCatching { WeaponType.valueOf(srcKey) }.getOrNull()
        if (wt != null) {
            val elem = DailyAndCodex.weaponElement(wt)
            if (elem != WeaponElement.NONE) applyElementalSynergy(e, elem, finalDmg)
        }
    } else if (srcKey != null && srcKey.startsWith("ABILITY_")) {
        // Hero ability triggers Shock synergy cleanly for Nexi/Storm etc.
        if (hero == HeroType.NEXI || hero == HeroType.STORM) {
            applyElementalSynergy(e, WeaponElement.LIGHTNING, finalDmg)
        }
    }

    val kbScale = when {
        e.isBoss -> 0.28f
        e.eliteTrait == EliteTrait.IRONCLAD -> 0.55f
        e.isElite -> 0.75f
        else -> 1f
    }
    e.vx += sin(ang) * kb * kbScale
    e.vz += cos(ang) * kb * kbScale

    if (stats.lifeSteal > 0f) {
        val healAmt = (finalDmg * stats.lifeSteal).coerceAtMost(stats.maxHp * 0.015f)
        playerHp = min(stats.maxHp, playerHp + healAmt)
    }

    if (e.isGoblin && e.hp > 0f) {
        gems.add(Gem(e.x + rng.nextFloat() - 0.5f, e.z + rng.nextFloat() - 0.5f, GemKind.GOLD, 4 + wave, bobPhase = rng.nextFloat() * 6.28f))
    }

    addText(e.x, e.def.radius * 2.1f, e.z, "${finalDmg.toInt()}" + if (isCrit) "!" else "", if (isCrit) 0xFFFFE066L else 0xFFFFFFFFL, if (isCrit) 20f else 15f)
    if (particles.size < 132) spawnParticles(e.x, e.def.radius * (0.9f + rng.nextFloat() * 0.45f), e.z, if (isCrit) 0xFFFFE066L else e.def.bodyHex, if (isCrit) 5 else 2)
    // Directional impact sparks make every hit feel like contact instead of a
    // floating damage number. Crits fan wider and linger just long enough to read.
    val weaponFx = currentDamageSourceKey?.let { key -> runCatching { WeaponType.valueOf(key) }.getOrNull() }
    val sparkColor = when {
        isCrit -> 0xFFFFD166L
        weaponFx != null -> weaponFx.accentHex
        currentDamageSourceKey?.startsWith("ABILITY_") == true -> hero.abilityColorHex
        else -> e.def.bodyHex
    }
    val sparks = if (isCrit) 8 else 3
    repeat(sparks.coerceAtMost((136 - particles.size).coerceAtLeast(0))) {
        val spread = if (isCrit) 1.30f else 0.92f
        val a = ang + (rng.nextFloat() - 0.5f) * spread
        val speed = (if (isCrit) 6.2f else 3.8f) + rng.nextFloat() * (if (isCrit) 4.0f else 2.8f)
        val life = (if (isCrit) 0.26f else 0.17f) + rng.nextFloat() * 0.10f
        particles.add(Particle(
            x = e.x + sin(a) * e.def.radius * 0.18f,
            y = e.def.radius * (0.92f + rng.nextFloat() * 0.20f),
            z = e.z + cos(a) * e.def.radius * 0.12f,
            vx = sin(a) * speed,
            vy = 1.3f + rng.nextFloat() * 3.0f,
            vz = cos(a) * speed,
            colorHex = sparkColor,
            life = life,
            maxLife = life,
            style = 3,
            sizeScale = if (isCrit) 1.25f else 0.82f + rng.nextFloat() * 0.28f,
        ))
    }
    if (isCrit) rings.add(ShockRing(e.x, e.z, e.def.radius * 1.65f, 0xFFFFE066L, 0.20f, 0.20f))
    combo++
    if (combo > maxCombo) maxCombo = combo
    comboTimer = 2.8f
    if (combo == 10 || combo == 20 || combo == 35 || combo == 50 || combo == 100) {
        val tier = when {
            combo >= 50 -> 3
            combo >= 35 -> 2
            else -> 1
        }
        val comboColor = if (tier >= 3) 0xFFFFD166L else if (tier == 2) 0xFFFB7185L else 0xFF38E8F2L
        rings.add(ShockRing(e.x, e.z, e.def.radius * (1.8f + tier * 0.38f), comboColor, 0.24f, 0.24f))
        addText(playerX, 2.8f + tier * 0.18f, playerZ, "${combo} HIT COMBO!", comboColor, 19f + tier * 2f)
        shakeMag = max(shakeMag, 0.10f + tier * 0.055f)
        hitstopTimer = max(hitstopTimer, 0.012f + tier * 0.006f)
        soundEngine.play(SoundEngine.Sfx.BONK, 0.35f + tier * 0.08f)
    }
    if (combo >= 25) tryUnlockTrophy("combo25")
    if (isCrit) {
        hitstopTimer = max(hitstopTimer, 0.018f)
        soundEngine.play(SoundEngine.Sfx.BONK, 0.48f)
    }
    if (e.hp <= 0f) killEnemy(e)
    // Mirror Prism relic: 15% chance on hit to chain lightning to a nearby foe (throttled)
    if (hasRelic("mirror_prism") && prismRelicCd <= 0f && rng.nextFloat() < 0.15f) {
        val chainTarget = enemies.firstOrNull {
            !it.dead && it !== e && hypot(it.x - e.x, it.z - e.z) <= 8.5f
        }
        if (chainTarget != null) {
            prismRelicCd = 0.45f
            bolts.add(LightningBolt(e.x, e.z, chainTarget.x, chainTarget.z, 0xFFE879F9L, 0.26f, 0.26f))
            hitEnemy(chainTarget, dmg * 0.55f, 4f, atan2(chainTarget.x - e.x, chainTarget.z - e.z))
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.35f)
        }
    }
}

private fun GameEngine.killEnemy(e: Enemy) {
    if (e.dead) return
    e.dead = true
    kills++
    runMonsterKills[e.def.id] = (runMonsterKills[e.def.id] ?: 0) + 1
    if (e.isElite && !e.isBoss) elitesDefeatedThisRun++
    soundEngine.play(SoundEngine.Sfx.BONK, 0.52f)
    val burstColor = when {
        e.isGoblin -> 0xFFFFD43BL
        e.isElite -> e.eliteTrait?.colorHex ?: 0xFFFF4D6DL
        else -> e.def.bodyHex
    }
    spawnParticles(e.x, e.def.radius, e.z, burstColor, if (e.isBoss) 26 else if (e.isElite || e.isGoblin) 16 else 8)
    val (deathColor, debrisCount, ringRadius) = when {
        e.isBoss -> Triple(0xFFFF4D6DL, 42, e.def.radius * 5.4f)
        e.isGoblin -> Triple(0xFFFFD43BL, 18, 2.7f)
        e.def.id in setOf("lava_slime", "magma_hound", "bomber", "boss_wyrm") -> Triple(0xFFFF6B35L, 24, 3.3f)
        e.def.id in setOf("toxic_shroom", "spitter", "verdant_treant") -> Triple(0xFFA3E635L, 18, 2.8f)
        e.def.id in setOf("spark_bug", "crystal_spider", "thunder_drone", "storm_caller") -> Triple(0xFF67E8F9L, 22, 3.0f)
        e.def.id in setOf("phantom", "ghost_wisp", "neon_wisp", "plasma_orb", "boss_overlord") -> Triple(0xFFC084FCL, 20, 2.8f)
        e.def.id in setOf("brute", "stone_golem", "frost_giant", "obsidian_brute", "boss_titan") -> Triple(0xFFCBD5E1L, 18, 2.9f)
        else -> Triple(e.def.bodyHex, 12, 2.2f)
    }
    spawnParticles(e.x, e.def.radius * 0.85f, e.z, deathColor, debrisCount)
    rings.add(ShockRing(e.x, e.z, ringRadius, deathColor, if (e.isBoss) 0.72f else 0.40f, if (e.isBoss) 0.72f else 0.40f))
    val bloodDrops = (if (e.isBoss) 24 else if (e.isElite) 14 else 9).coerceAtMost((140 - particles.size).coerceAtLeast(0))
    repeat(bloodDrops) {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val speed = 1.4f + rng.nextFloat() * (if (e.isBoss) 5.0f else 3.6f)
        val life = 0.42f + rng.nextFloat() * 0.48f
        particles.add(Particle(
            x = e.x, y = e.def.radius * (0.55f + rng.nextFloat() * 0.45f), z = e.z,
            vx = cos(a) * speed, vy = 1.4f + rng.nextFloat() * 4.0f, vz = sin(a) * speed,
            colorHex = if (rng.nextFloat() < 0.35f) 0xFFFF5265L else 0xFFB91C3B,
            life = life, maxLife = life, style = 1, sizeScale = 0.65f + rng.nextFloat() * 0.65f,
        ))
    }
    repeat((if (e.isBoss) 5 else 2).coerceAtMost((140 - particles.size).coerceAtLeast(0))) {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val dist = rng.nextFloat() * e.def.radius * 0.72f
        val life = 1.0f + rng.nextFloat() * 0.65f
        particles.add(Particle(
            x = e.x + cos(a) * dist, y = 0.035f, z = e.z + sin(a) * dist,
            vx = cos(a) * 0.24f, vy = 0f, vz = sin(a) * 0.24f,
            colorHex = if (rng.nextFloat() < 0.35f) 0xFFFF5265L else 0xFF8F1730,
            life = life, maxLife = life, style = 2, sizeScale = 0.65f + rng.nextFloat() * 0.8f,
        ))
    }
    if (e.isElite && !e.isBoss) {
        rings.add(ShockRing(e.x, e.z, e.def.radius * 3.2f, burstColor, 0.34f, 0.34f))
    }
    val rewardScale = if (e.isElite) 1.5f else 1f
    gems.add(Gem(e.x, e.z, GemKind.XP, (e.def.xp * rewardScale).toInt(), bobPhase = rng.nextFloat() * 6.28f))
    if (e.isGoblin || e.isElite || rng.nextFloat() < 0.42f + stats.luck * 0.45f) {
        gems.add(Gem(e.x + rng.nextFloat() - 0.5f, e.z + rng.nextFloat() - 0.5f, GemKind.GOLD, (e.def.gold * rewardScale).toInt(), bobPhase = rng.nextFloat() * 6.28f))
    }
    if (e.isGoblin) {
        tryUnlockTrophy("goblin")
        repeat(4) {
            gems.add(Gem(e.x + rng.nextFloat() * 2.2f - 1.1f, e.z + rng.nextFloat() * 2.2f - 1.1f, GemKind.GOLD, 6 + wave))
        }
        pickups.add(WorldPickup(e.x, e.z, listOf(PickupKind.FRENZY, PickupKind.FREEZE, PickupKind.GIANT).random(rng)))
        showToast("GOBLIN JACKPOT!")
    } else if (e.isElite && rng.nextFloat() < (if (hasRelic("golden_crown")) 0.015f else 0.01f)) {
        pickups.add(WorldPickup(e.x, e.z, randomPowerPickupKind()))
    }
    if (e.isElite && !e.isBoss && rng.nextFloat() < (if (hasRelic("golden_crown")) 0.20f else 0.12f)) {
        pickups.add(WorldPickup(e.x + 0.8f, e.z, PickupKind.RELIC))
    }
    if (e.isBoss) {
        tryUnlockTrophy("wave5")
        pickups.add(WorldPickup(e.x, e.z, PickupKind.HEAL))
        pickups.add(WorldPickup(e.x + 1.4f, e.z, PickupKind.RELIC))
        repeat(4) {
            gems.add(Gem(e.x + rng.nextFloat() * 2.4f - 1.2f, e.z + rng.nextFloat() * 2.4f - 1.2f, GemKind.GOLD, 10))
        }
        shakeMag = 0.6f
        showToast("${e.def.name} defeated!")
    }
    if (hasRelic("chalice")) {
        chaliceKillCounter++
        if (chaliceKillCounter >= 12) {
            chaliceKillCounter = 0
            val heal = stats.maxHp * 0.04f
            playerHp = min(stats.maxHp, playerHp + heal)
            addText(playerX, 2.2f, playerZ, "+${heal.toInt()} HP", 0xFFFF4D6DL, 15f)
        }
    }
    if (hasRelic("venom_vial") && venomRelicCd <= 0f) {
        venomRelicCd = 0.60f
        val vr = 3.6f * effectiveAoe()
        val vdmg = (10f + wave * 3.5f) * effectiveDmgMult()
        rings.add(ShockRing(e.x, e.z, vr, 0xFF84CC16L, 0.40f, 0.40f))
        spawnParticles(e.x, 0.6f, e.z, 0xFF84CC16L, 8)
        for (other in enemies.toList()) {
            if (!other.dead && other !== e && hypot(other.x - e.x, other.z - e.z) <= vr + other.def.radius) {
                hitEnemy(other, vdmg, 3f, atan2(other.x - e.x, other.z - e.z))
            }
        }
    }
    if (kills == 1) tryUnlockTrophy("first")
    if (gold >= 120) tryUnlockTrophy("rich")
}

fun GameEngine.updateRelics(dt: Float) {
    if (venomRelicCd > 0f) venomRelicCd -= dt
    if (prismRelicCd > 0f) prismRelicCd -= dt
    if (hasRelic("storm_heart")) {
        stormRelicTimer -= dt
        if (stormRelicTimer <= 0f) {
            stormRelicTimer = 6.5f
            val targets = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < 15f }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(3)
            if (targets.isNotEmpty()) {
                val dmg = (16f + wave * 5f) * effectiveDmgMult()
                var prevX = playerX
                var prevZ = playerZ
                for (t in targets) {
                    hitEnemy(t, dmg, 5f, atan2(t.x - playerX, t.z - playerZ))
                    bolts.add(LightningBolt(prevX, prevZ, t.x, t.z, 0xFF38BDF8L, 0.28f, 0.28f))
                    prevX = t.x
                    prevZ = t.z
                }
                soundEngine.play(SoundEngine.Sfx.ZAP, 0.45f)
            }
        }
    }
    if (hasRelic("meteor_totem")) {
        meteorRelicTimer -= dt
        if (meteorRelicTimer <= 0f) {
            meteorRelicTimer = 8.0f
            val target = enemies.filter { !it.dead }.minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
            if (target != null && hypot(target.x - playerX, target.z - playerZ) < 22f) {
                val mx = target.x
                val mz = target.z
                val rad = 4.6f * effectiveAoe()
                val dmg = (34f + wave * 11f) * effectiveDmgMult()
                rings.add(ShockRing(mx, mz, rad, 0xFFFB923CL, 0.42f, 0.42f))
                spawnParticles(mx, 1.4f, mz, 0xFFFF6B35L, 16)
                shakeMag = max(shakeMag, 0.32f)
                soundEngine.play(SoundEngine.Sfx.FIRE, 0.58f)
                for (e in enemies.toList()) {
                    if (!e.dead && hypot(e.x - mx, e.z - mz) <= rad + e.def.radius) {
                        hitEnemy(e, dmg, 12f, atan2(e.x - mx, e.z - mz))
                    }
                }
            }
        }
    }
    if (hasRelic("gravity_well")) {
        gravityRelicTimer -= dt
        if (gravityRelicTimer <= 0f) {
            gravityRelicTimer = 9.0f
            val anchor = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < 18f }
                .minByOrNull { hypot(it.x - playerX, it.z - playerZ) }
            if (anchor != null) {
                val gx = anchor.x
                val gz = anchor.z
                val rad = 6.5f * effectiveAoe()
                val dmg = (24f + wave * 7f) * effectiveDmgMult()
                rings.add(ShockRing(gx, gz, rad, 0xFF8B5CF6L, 0.52f, 0.52f))
                spawnParticles(gx, 1.0f, gz, 0xFFA78BFAL, 16)
                shakeMag = max(shakeMag, 0.28f)
                soundEngine.play(SoundEngine.Sfx.SHRINE, 0.55f)
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    val dist = hypot(e.x - gx, e.z - gz)
                    if (dist <= rad + e.def.radius) {
                        val pullAng = atan2(gx - e.x, gz - e.z)
                        val pullScale = if (e.isBoss) 0.2f else 0.55f
                        val pulled = PlaygroundWorld.resolveWalls(
                            e.x + sin(pullAng) * dist * pullScale,
                            e.z + cos(pullAng) * dist * pullScale,
                            e.def.radius,
                        )
                        e.x = pulled.first
                        e.z = pulled.second
                        hitEnemy(e, dmg, 0f, pullAng)
                    }
                }
            }
        }
    }
}

fun GameEngine.damageCrate(c: Crate, dmg: Float) {
    c.hp -= dmg
    c.hitFlash = 1f
    if (c.hp <= 0f) {
        crates.remove(c)
        soundEngine.play(SoundEngine.Sfx.CRATE, 0.55f)
        spawnParticles(c.x, 0.5f, c.z, if (c.isChest) 0xFFFBBF24L else 0xFFA16207L, 7)
        notifyCrateBroken()
        val drops = if (c.isChest) 3 else 1
        repeat(drops) {
            gems.add(Gem(c.x + rng.nextFloat() * 1.2f - 0.6f, c.z + rng.nextFloat() * 1.2f - 0.6f, GemKind.GOLD, if (c.isChest) 8 else 5))
        }
        if (c.isChest) {
            pickups.add(WorldPickup(c.x, c.z, randomPowerPickupKind()))
        }
        if (hasRelic("golden_dice")) {
            gems.add(Gem(c.x + rng.nextFloat() * 0.8f - 0.4f, c.z + rng.nextFloat() * 0.8f - 0.4f, GemKind.GOLD, 6 + wave))
        }
    }
}

private fun GameEngine.damagePlayer(dmg: Float) {
    if (hurtTimer > 0f || screen != GameScreen.PLAYING) return
    if (shield > 0) {
        shield--
        shieldTimer = 0f
        hurtTimer = 0.65f
        soundEngine.play(SoundEngine.Sfx.HURT, 0.55f)
        rings.add(ShockRing(playerX, playerZ, 2.5f, 0xFF38BDF8L, 0.3f, 0.3f))
        spawnParticles(playerX, 1.2f, playerZ, 0xFF38BDF8L, 8)
        return
    }
    val actual = (dmg * (1f - effectiveArmor())).coerceAtLeast(1f)
    playerHp -= actual
    hurtTimer = 0.72f
    shakeMag = max(shakeMag, 0.34f)
    combo = 0
    comboTimer = 0f
    soundEngine.play(SoundEngine.Sfx.HURT, 0.7f)
    addText(playerX, 2.3f, playerZ, "-${actual.toInt()}", 0xFFFF5E7EL, 19f)
    spawnParticles(playerX, 1.2f, playerZ, 0xFFFF5E7EL, 7)

    // Frost Nova Ring relic triggers freeze blast on hit
    if (hasRelic("frost_ring")) {
        val fr = 6.5f * effectiveAoe()
        rings.add(ShockRing(playerX, playerZ, fr, 0xFF7DD3FCL, 0.4f, 0.4f))
        enemies.forEach { e ->
            if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= fr + e.def.radius) {
                e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 1.1f else 2.2f)
            }
        }
    }
    // Thorns Carapace relic reflects damage back to close attackers
    if (hasRelic("thorns")) {
        val refl = (dmg * 1.1f).coerceAtLeast(10f)
        enemies.toList().forEach { e ->
            if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= 4.0f + e.def.radius) {
                hitEnemy(e, refl, 9f, atan2(e.x - playerX, e.z - playerZ))
            }
        }
    }

    if (playerHp <= 0f) {
        if (hasRelic("phoenix") && !phoenixUsed) {
            phoenixUsed = true
            playerHp = stats.maxHp * 0.35f
            hurtTimer = 1.6f
            rings.add(ShockRing(playerX, playerZ, 7.5f, 0xFFFF6B35L, 0.55f, 0.55f))
            spawnParticles(playerX, 1.2f, playerZ, 0xFFFFD43BL, 24)
            shakeMag = 0.65f
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.8f)
            enemies.toList().forEach { e ->
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) <= 7.5f + e.def.radius) {
                    hitEnemy(e, (35f + wave * 8f) * effectiveDmgMult(), 18f, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            showToast("PHOENIX REVIVE!")
        } else {
            playerHp = 0f
            endRun()
        }
    }
}

fun GameEngine.updateDangerZones(dt: Float) {
    val it = dangerZones.iterator()
    while (it.hasNext()) {
        val dz = it.next()
        dz.life -= dt
        if (dz.life <= 0f) {
            rings.add(ShockRing(dz.x, dz.z, dz.radius, dz.colorHex, 0.38f, 0.38f))
            spawnParticles(dz.x, 1.1f, dz.z, dz.colorHex, 14)
            shakeMag = max(shakeMag, 0.35f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.65f)
            if (jumpTimer <= 0f && hypot(playerX - dz.x, playerZ - dz.z) <= dz.radius + playerR * 0.45f) {
                damagePlayer(dz.damage)
            }
            it.remove()
        }
    }
}

fun GameEngine.updateEnemies(dt: Float) {
    val it = enemies.iterator()
    val spawnedAdds = mutableListOf<MonsterDef>()
    val waveIdx = (wave - 1).coerceAtLeast(0)
    val rangedCdScale = (1f - waveIdx * 0.045f).coerceAtLeast(0.48f)
    val projSpd = 9.5f * (1f + waveIdx * 0.055f).coerceAtMost(1.75f)
    val bossTier = (wave / 5).coerceAtLeast(1)

    while (it.hasNext()) {
        val e = it.next()
        if (e.dead) {
            it.remove()
            continue
        }
        if (e.flash > 0f) e.flash -= dt
        if (e.invulnerableTimer > 0f) e.invulnerableTimer = (e.invulnerableTimer - dt).coerceAtLeast(0f)
        if (e.stunCd > 0f) e.stunCd = (e.stunCd - dt).coerceAtLeast(0f)
        if (e.bossTeleportCd > 0f) e.bossTeleportCd = (e.bossTeleportCd - dt).coerceAtLeast(0f)
        if (e.snipeRepositionTimer > 0f) e.snipeRepositionTimer -= dt
        if (e.spawnAnim > 0f) e.spawnAnim = (e.spawnAnim - dt * 3.2f).coerceAtLeast(0f)
        if (e.hurtAnim > 0f) e.hurtAnim = (e.hurtAnim - dt * 5.0f).coerceAtLeast(0f)
        if (e.attackAnim > 0f) e.attackAnim = (e.attackAnim - dt * 3.8f).coerceAtLeast(0f)
        if (e.meleeAnimCd > 0f) e.meleeAnimCd = (e.meleeAnimCd - dt).coerceAtLeast(0f)
        if (e.fireTimer > 0f) e.fireTimer = (e.fireTimer - dt).coerceAtLeast(0f)
        if (e.shockTimer > 0f) e.shockTimer = (e.shockTimer - dt).coerceAtLeast(0f)
        if (e.voidTimer > 0f) e.voidTimer = (e.voidTimer - dt).coerceAtLeast(0f)
        if (e.poisonTimer > 0f) {
            e.poisonTimer = (e.poisonTimer - dt).coerceAtLeast(0f)
            e.poisonTickCd -= dt
            if (e.poisonTickCd <= 0f) {
                e.poisonTickCd = 0.70f
                val pdmg = (4f + wave * 1.8f) * effectiveDmgMult()
                if (!applyDamageToEnemy(e, pdmg)) { /* boss entered berserk */ }
                recordDamage("POISON_FLASK", pdmg)
                addText(e.x, e.def.radius * 1.9f, e.z, "${pdmg.toInt()}", 0xFF84CC16L, 12f)
                if (e.hp <= 0f) {
                    killEnemy(e)
                    it.remove()
                    continue
                }
            }
        }

        // Biome hazard interactions
        val enemyBiome = PlaygroundWorld.currentBiomeName(e.x, e.z)
        if (!e.isBoss && enemyBiome == "Lava Foundry") {
            e.burnTimer += dt
            if (e.burnTimer >= 0.85f) {
                e.burnTimer = 0f
                val burnDmg = 4.5f + wave * 1.4f
                applyDamageToEnemy(e, burnDmg)
                addText(e.x, e.def.radius * 1.8f, e.z, "${burnDmg.toInt()}", 0xFFFF6B35L, 12f)
                spawnParticles(e.x, 0.6f, e.z, 0xFFFF6B35L, 3)
                if (e.hp <= 0f) {
                    killEnemy(e)
                    it.remove()
                    continue
                }
            }
        }

        // Frozen monsters pause AI & attacks
        if (e.freezeTimer > 0f) {
            e.freezeTimer -= dt
            e.windupAnim = 0f
            e.moveRatio = 0f
            e.vx *= 0.84f
            e.vz *= 0.84f
            collisionOut.x = e.x + e.vx * dt
            collisionOut.z = e.z + e.vz * dt
            PlaygroundWorld.resolveMobClimbableWallsInPlace(collisionOut, e.def.radius)
            e.x = collisionOut.x
            e.z = collisionOut.z
            val onWallFrozen = PlaygroundWorld.isOverInteriorWall(e.x, e.z, e.def.radius * 0.72f)
            e.isClimbing = onWallFrozen
            val targetY = if (onWallFrozen) WALL_HEIGHT_U else 0f
            e.climbY += (targetY - e.climbY) * (dt * 6.0f).coerceAtMost(1f)
            continue
        }

        var d = hypot(playerX - e.x, playerZ - e.z).coerceAtLeast(0.001f)
        // In the expanded 180x180 arena, bring stray non-boss monsters back near the action
        if (!e.isBoss && !e.isGoblin && d > 58f) {
            val (rx, rz) = pickRingSpawnPos(20f, 34f, e.def.radius + 0.4f)
            e.x = rx
            e.z = rz
            e.vx = 0f
            e.vz = 0f
            e.climbY = 0f
            e.isClimbing = false
            d = hypot(playerX - e.x, playerZ - e.z).coerceAtLeast(0.001f)
        }
        val ang = atan2(playerX - e.x, playerZ - e.z)
        e.facing = ang
        val chillMult = if (enemyBiome == "Frost Garden") 0.72f else 1f
        // Mobs can climb over interior walls, but move noticeably slower (42%) while climbing!
        val climbingNow = PlaygroundWorld.isOverInteriorWall(e.x, e.z, e.def.radius * 0.72f)
        e.isClimbing = climbingNow
        val climbSpeedMult = if (climbingNow || e.climbY > 0.14f) 0.42f else 1f
        val effSpeed = e.speed * chillMult * climbSpeedMult
        var nextWindup = 0f

        when {
            e.isGoblin -> {
                val fleeAng = ang + PI.toFloat() + sin(worldTime * 3.5f + e.id) * 0.45f
                e.vx += sin(fleeAng) * effSpeed * dt * 3.2f
                e.vz += cos(fleeAng) * effSpeed * dt * 3.2f
                e.facing = fleeAng
            }

            e.isBoss -> {
                if (e.bossTeleportCd <= 0f && d <= 16f && tpAnimPhase == 0 && rng.nextFloat() < dt * 0.85f) {
                    if (bossTeleportPlayer(e.x, e.z)) e.bossTeleportCd = 10f + rng.nextFloat() * 4f
                    else e.bossTeleportCd = 2f
                }
                if (e.invulnerableTimer > 0f) {
                    val pulse = 0.5f + 0.5f * sin(worldTime * 8f)
                    if (rng.nextFloat() < dt * 7f) spawnParticles(e.x, e.def.radius * (1.0f + rng.nextFloat()), e.z, 0xFFFF3659L, 1)
                    e.vx *= 0.90f; e.vz *= 0.90f
                    e.walkPhase += dt * 6f
                    e.moveRatio = 0.1f + pulse * 0.12f
                    continue
                }
                // Phase 2 Enrage trigger at 50% HP
                if (!e.phase2 && e.hp <= e.maxHp * 0.50f) {
                    e.phase2 = true
                    rings.add(ShockRing(e.x, e.z, 9.5f, 0xFFFF1744L, 0.58f, 0.58f))
                    spawnParticles(e.x, e.def.radius, e.z, 0xFFFF4D6DL, 24)
                    addText(e.x, e.def.radius * 2.7f, e.z, "ENRAGED! PHASE 2", 0xFFFF4D6DL, 22f)
                    showToast("${e.def.name} ENRAGED — PHASE 2!")
                    shakeMag = max(shakeMag, 0.55f)
                    soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.85f)
                }
                val p2SpeedBoost = if (e.phase2) 1.28f else 1f
                if (d > 3.5f) {
                    e.vx += sin(ang) * effSpeed * p2SpeedBoost * dt * 2.4f
                    e.vz += cos(ang) * effSpeed * p2SpeedBoost * dt * 2.4f
                }
                e.attackCd -= dt
                if (e.attackCd in 0f..0.52f) {
                    nextWindup = (1f - e.attackCd / 0.52f).coerceIn(0f, 1f)
                }
                if (e.attackCd <= 0f) {
                    val baseBossCd = (2.8f - (bossTier - 1) * 0.25f).coerceAtLeast(1.65f)
                    e.attackCd = if (e.phase2) (baseBossCd * 0.72f).coerceAtLeast(1.22f) else baseBossCd
                    e.attackAnim = 1f
                    nextWindup = 0f
                    if (d < 10.5f) {
                        dangerZones.add(
                            DangerZone(
                                x = e.x,
                                z = e.z,
                                radius = if (e.phase2) 7.4f else 6.6f,
                                damage = e.damage * (if (e.phase2) 0.92f else 0.80f),
                                colorHex = if (e.phase2) 0xFFFF1744L else e.def.bodyHex,
                                life = if (e.phase2) 0.92f else 1.05f,
                                maxLife = if (e.phase2) 0.92f else 1.05f,
                            )
                        )
                        addText(e.x, e.def.radius * 2.3f, e.z, "DANGER!", 0xFFFF4D6DL, 17f)
                    }
                    when (e.def.id) {
                        "boss_wyrm" -> {
                            val boltsCount = ((if (e.phase2) 10 else 6) + bossTier * 2).coerceAtMost(16)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + worldTime
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd, cos(ba) * projSpd, e.damage * 0.60f, 0f, true, 0xFFFF5722L, 28f, life = 2.8f, isFireball = true)
                                )
                            }
                            if (e.phase2) {
                                // Telegraphed meteor carpet around hero
                                repeat(3) { m ->
                                    val ox = (rng.nextFloat() - 0.5f) * 9.5f
                                    val oz = (rng.nextFloat() - 0.5f) * 9.5f
                                    dangerZones.add(DangerZone(playerX + ox, playerZ + oz, 3.3f, e.damage * 0.68f, 0xFFFF5722L, 1.0f + m * 0.14f, 1.0f + m * 0.14f))
                                }
                            }
                        }
                        "boss_titan" -> {
                            val shards = ((if (e.phase2) 12 else 8) + bossTier * 2).coerceAtMost(18)
                            for (b in 0 until shards) {
                                val ba = (b.toFloat() / shards) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd * 0.92f, cos(ba) * projSpd * 0.92f, e.damage * 0.58f, 0f, true, 0xFF38BDF8L, 28f, life = 2.8f, visual = ProjectileVisual.FROST)
                                )
                            }
                            if (e.phase2) {
                                // Cross-shaped blizzard blast rings
                                for (k in 0 until 4) {
                                    val ka = ang + k * (PI.toFloat() / 2f)
                                    dangerZones.add(DangerZone(e.x + sin(ka) * 6.5f, e.z + cos(ka) * 6.5f, 3.6f, e.damage * 0.72f, 0xFF38BDF8L, 1.08f, 1.08f))
                                }
                            }
                        }
                        "boss_overlord" -> {
                            val strikes = if (e.phase2) 3 else 1
                            repeat(strikes) { s ->
                                val ox = if (s == 0) 0f else (rng.nextFloat() - 0.5f) * 10f
                                val oz = if (s == 0) 0f else (rng.nextFloat() - 0.5f) * 10f
                                dangerZones.add(DangerZone(playerX + ox, playerZ + oz, 3.8f, e.damage * 0.68f, 0xFFEC4899L, 1.05f + s * 0.15f, 1.05f + s * 0.15f))
                            }
                            val boltsCount = ((if (e.phase2) 10 else 6) + bossTier * 2).coerceAtMost(16)
                            for (b in 0 until boltsCount) {
                                val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + ang
                                projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd * 1.1f, cos(ba) * projSpd * 1.1f, e.damage * 0.60f, 0f, true, 0xFFEC4899L, 28f, life = 2.6f, visual = ProjectileVisual.LIGHTNING)
                                )
                            }
                        }
                        else -> {
                            if (e.phase2) {
                                // King Blob triple stomp ring burst around player
                                repeat(2) { idx ->
                                    val ox = if (idx == 0) 0f else (rng.nextFloat() - 0.5f) * 7f
                                    val oz = if (idx == 0) 0f else (rng.nextFloat() - 0.5f) * 7f
                                    dangerZones.add(DangerZone(playerX + ox, playerZ + oz, 3.6f, e.damage * 0.65f, 0xFFA855F7L, 1.1f, 1.1f))
                                }
                            }
                            if (bossTier >= 2 || e.phase2) {
                                val boltsCount = ((if (e.phase2) 8 else 6) + bossTier * 2).coerceAtMost(16)
                                for (b in 0 until boltsCount) {
                                    val ba = (b.toFloat() / boltsCount) * (2f * PI.toFloat()) + ang
                                    projectiles.add(
                                    Projectile(e.x, e.z, sin(ba) * projSpd, cos(ba) * projSpd, e.damage * 0.62f, 0f, true, 0xFFEF4444L, 28f, life = 2.8f, visual = ProjectileVisual.ARCANE)
                                    )
                                }
                            }
                        }
                    }
                    val addCap = maxActiveEnemies()
                    if (enemies.size < addCap) {
                        val addCount = (1 + bossTier / 2).coerceAtMost(3)
                        repeat(addCount) {
                            if (rng.nextFloat() < 0.75f) {
                                spawnedAdds.add(GameCatalog.pickEnemyDef(wave, rng))
                            }
                        }
                    }
                }
            }

            e.def.ranged -> {
                val clearShot = hasClearShot(e.x, e.z, playerX, playerZ)
                val oldTargetBlocked = e.snipeTargetValid && (!hasClearShot(e.snipeTargetX, e.snipeTargetZ, playerX, playerZ) || hypot(e.x - e.snipeTargetX, e.z - e.snipeTargetZ) < 1.6f)
                if (!clearShot && (e.snipeRepositionTimer <= 0f || oldTargetBlocked)) {
                    e.snipeRepositionTimer = 0.18f
                    var best = Float.MAX_VALUE
                    e.snipeTargetValid = false
                    for (k in 0 until 28) {
                        val a = (k / 28f) * (2f * PI.toFloat())
                        for (radius in listOf(7.5f, 10.5f, 13.5f, 16f)) {
                            val cx = playerX + sin(a) * radius
                            val cz = playerZ + cos(a) * radius
                            val enemyTravel = hypot(cx - e.x, cz - e.z)
                            val playerRange = hypot(cx - playerX, cz - playerZ)
                            val score = enemyTravel + playerRange * 0.15f
                            if (score < best && !PlaygroundWorld.hitsWall(cx, cz, e.def.radius + 0.25f) &&
                                hasClearShot(cx, cz, playerX, playerZ) && hasClearShot(e.x, e.z, cx, cz)
                            ) {
                                best = score; e.snipeTargetX = cx; e.snipeTargetZ = cz; e.snipeTargetValid = true
                            }
                        }
                    }
                }
                val goalX = if (clearShot || !e.snipeTargetValid) playerX else e.snipeTargetX
                val goalZ = if (clearShot || !e.snipeTargetValid) playerZ else e.snipeTargetZ
                val goalAng = atan2(goalX - e.x, goalZ - e.z)
                val goalD = hypot(goalX - e.x, goalZ - e.z)
                e.facing = if (clearShot) ang else goalAng
                if (!clearShot && goalD > 2.4f) {
                    e.vx += sin(goalAng) * effSpeed * dt * 2.6f
                    e.vz += cos(goalAng) * effSpeed * dt * 2.6f
                } else
                if (d < 10.5f) {
                    // Backpedal to maintain long firing distance
                    e.vx -= sin(ang) * effSpeed * dt * 2.5f
                    e.vz -= cos(ang) * effSpeed * dt * 2.5f
                } else if (d > 17.5f) {
                    // Close into optimal sniping band
                    e.vx += sin(ang) * effSpeed * dt * 2.4f
                    e.vz += cos(ang) * effSpeed * dt * 2.4f
                } else {
                    // Strafe laterally while sniping from afar
                    val strafeSide = if ((e.id and 1) == 0) 1f else -1f
                    val strafeAng = ang + (PI.toFloat() / 2f) * strafeSide
                    e.vx += sin(strafeAng) * effSpeed * 0.72f * dt * 2.2f
                    e.vz += cos(strafeAng) * effSpeed * 0.72f * dt * 2.2f
                }
                e.attackCd -= dt
                if (clearShot && d < 26f && e.attackCd in 0f..0.34f) {
                    nextWindup = (1f - e.attackCd / 0.34f).coerceIn(0f, 1f)
                }
                if (e.attackCd <= 0f && d < 26f && clearShot) {
                    e.attackCd = (1.55f + rng.nextFloat() * 0.75f) * rangedCdScale
                    e.attackAnim = 1f
                    nextWindup = 0f
                    // Slight predictive lead-aiming for long-range shots
                    val shotSpd = projSpd * 1.15f
                    val travelT = (d / shotSpd).coerceAtMost(0.65f) * 0.45f
                    val aimX = playerX + playerVx * travelT
                    val aimZ = playerZ + playerVz * travelT
                    val shotAng = atan2(aimX - e.x, aimZ - e.z)
                    val boltColor = when (e.def.id) {
                        "frost_imp" -> 0xFF38BDF8L
                        "spark_bug", "thunder_drone" -> 0xFFFDE047L
                        "toxic_shroom" -> 0xFFA3E635L
                        "storm_caller" -> 0xFF818CF8L
                        else -> 0xFFE879F9L
                    }
                    projectiles.add(
                        Projectile(
                            e.x, e.z, sin(shotAng) * shotSpd, cos(shotAng) * shotSpd,
                            e.damage * 0.8f, 0f, true, boltColor, 34f, life = 3.2f,
                            visual = when (e.def.id) {
                                "frost_imp" -> ProjectileVisual.FROST
                                "spitter", "toxic_shroom" -> ProjectileVisual.VENOM
                                "spark_bug", "thunder_drone" -> ProjectileVisual.LIGHTNING
                                else -> ProjectileVisual.ARCANE
                            },
                        )
                    )
                    soundEngine.play(SoundEngine.Sfx.SHOOT, 0.22f)
                }
            }

            else -> {
                e.vx += sin(ang) * effSpeed * dt * 3.2f
                e.vz += cos(ang) * effSpeed * dt * 3.2f
                // Melee attack telegraph lunge when within strike reach
                if (d < e.def.radius + playerR + 1.45f && e.meleeAnimCd <= 0f) {
                    e.attackAnim = 1f
                    e.meleeAnimCd = if (e.eliteTrait == EliteTrait.BERSERKER) 0.56f else 0.88f
                    e.vx += sin(ang) * 4.4f
                    e.vz += cos(ang) * 4.4f
                } else if (d < e.def.radius + playerR + 2.4f && e.meleeAnimCd in 0f..0.24f) {
                    nextWindup = (1f - e.meleeAnimCd / 0.24f).coerceIn(0f, 1f)
                }
            }
        }

        // Elite Champion Special Trait Behaviors
        if (e.isElite && !e.isBoss && e.eliteTrait != null) {
            e.specialCd -= dt
            if (d < 22f && e.specialCd in 0f..0.44f) {
                nextWindup = max(nextWindup, (1f - e.specialCd / 0.44f).coerceIn(0f, 1f))
            }
            if (e.specialCd <= 0f && d < 22f) {
                e.attackAnim = 1f
                when (e.eliteTrait) {
                    EliteTrait.BERSERKER -> {
                        e.specialCd = 3.2f
                        e.vx += sin(ang) * 14f
                        e.vz += cos(ang) * 14f
                        rings.add(ShockRing(e.x, e.z, 2.4f, EliteTrait.BERSERKER.colorHex, 0.26f, 0.26f))
                        spawnParticles(e.x, 0.6f, e.z, EliteTrait.BERSERKER.colorHex, 6)
                    }
                    EliteTrait.FROSTBORN -> {
                        e.specialCd = 3.8f
                        for (k in 0 until 4) {
                            val ba = ang + k * (PI.toFloat() / 2f)
                            projectiles.add(
                                Projectile(e.x, e.z, sin(ba) * projSpd * 0.9f, cos(ba) * projSpd * 0.9f, e.damage * 0.68f, 0f, true, EliteTrait.FROSTBORN.colorHex, 24f, life = 2.6f, visual = ProjectileVisual.FROST)
                            )
                        }
                        rings.add(ShockRing(e.x, e.z, 2.6f, EliteTrait.FROSTBORN.colorHex, 0.28f, 0.28f))
                    }
                    EliteTrait.STORMLORD -> {
                        e.specialCd = 3.5f
                        for (off in listOf(-0.24f, 0f, 0.24f)) {
                            val ba = ang + off
                            projectiles.add(
                                Projectile(e.x, e.z, sin(ba) * projSpd * 1.08f, cos(ba) * projSpd * 1.08f, e.damage * 0.72f, 0f, true, EliteTrait.STORMLORD.colorHex, 28f, life = 2.8f, visual = ProjectileVisual.LIGHTNING)
                            )
                        }
                    }
                    EliteTrait.IRONCLAD -> {
                        e.specialCd = 4.2f
                        if (d < 8.5f) {
                            dangerZones.add(DangerZone(e.x, e.z, 3.3f, e.damage * 0.85f, EliteTrait.IRONCLAD.colorHex, 0.95f, 0.95f))
                        }
                    }
                }
            }
        }
        e.windupAnim = nextWindup

        val maxV = effSpeed * if (e.isBoss) 1.5f else 1.85f
        val vm = hypot(e.vx, e.vz)
        if (vm > maxV) {
            e.vx = e.vx / vm * maxV
            e.vz = e.vz / vm * maxV
        }
        e.vx *= 0.88f
        e.vz *= 0.88f
        collisionOut.x = e.x + e.vx * dt
        collisionOut.z = e.z + e.vz * dt
        PlaygroundWorld.resolveMobClimbableWallsInPlace(collisionOut, e.def.radius)
        e.x = collisionOut.x
        e.z = collisionOut.z
        val onWallAfter = PlaygroundWorld.isOverInteriorWall(e.x, e.z, e.def.radius * 0.72f)
        e.isClimbing = onWallAfter
        val targetClimbY = if (onWallAfter) WALL_HEIGHT_U else 0f
        val climbLerpRate = if (onWallAfter) 5.5f else 7.2f
        e.climbY += (targetClimbY - e.climbY) * (dt * climbLerpRate).coerceAtMost(1f)
        if (e.climbY < 0.015f && !onWallAfter) e.climbY = 0f
        if (onWallAfter && rng.nextFloat() < dt * 3.8f) {
            spawnParticles(e.x, e.climbY + 0.15f, e.z, currentFloorTheme.wallTopHiHex, 1)
        }
        val actualSpeed = hypot(e.vx, e.vz)
        e.moveRatio = (actualSpeed / effSpeed.coerceAtLeast(0.5f)).coerceIn(0f, 1.3f)
        val scrambleMul = if (onWallAfter) 1.45f else 1f
        e.walkPhase += dt * (2.6f + actualSpeed * 1.65f) * scrambleMul

        if (!e.isGoblin && d < e.def.radius + playerR + 0.12f && hurtTimer <= 0f && jumpTimer <= 0f) {
            e.attackAnim = 1f
            if (e.def.stunsPlayer && e.stunCd <= 0f) {
                playerStunTimer = max(playerStunTimer, 1f)
                e.stunCd = 6f
                rings.add(ShockRing(playerX, playerZ, 3.5f, 0xFFDC4B91L, 0.42f, 0.42f))
                addText(playerX, 2.1f, playerZ, "STUNNED!", 0xFFFF91C6L, 18f)
                showToast("HEX REAVER STUN • 1 SEC")
            }
            damagePlayer(e.damage)
            if (e.def.explodes) {
                rings.add(ShockRing(e.x, e.z, 3.6f, 0xFFFF6B35L, 0.36f, 0.36f))
                spawnParticles(e.x, 1.0f, e.z, 0xFFFF6B35L, 14)
                shakeMag = max(shakeMag, 0.3f)
                soundEngine.play(SoundEngine.Sfx.FIRE, 0.65f)
                for (o in enemies.toList()) {
                    if (o !== e && !o.dead && hypot(o.x - e.x, o.z - e.z) < 3.6f) {
                        hitEnemy(o, 22f, 9f, atan2(o.x - e.x, o.z - e.z))
                    }
                }
                e.dead = true
            }
        }
    }
    spawnedAdds.forEach { spawnEnemy(it, forceElite = true, empowered = true) }
}

private fun GameEngine.hasClearShot(x0: Float, z0: Float, x1: Float, z1: Float): Boolean {
    val dx = x1 - x0; val dz = z1 - z0
    val steps = (hypot(dx, dz) / 0.85f).toInt().coerceIn(2, 48)
    for (i in 1 until steps) {
        val t = i.toFloat() / steps
        if (PlaygroundWorld.hitsWall(x0 + dx * t, z0 + dz * t, 0.22f)) return false
    }
    return true
}

private fun GameEngine.applyDamageToEnemy(e: Enemy, amount: Float): Boolean {
    if (e.dead || e.invulnerableTimer > 0f) return false
    if (e.isBoss && !e.berserkTriggered && e.hp - amount <= e.maxHp * 0.12f) {
        e.berserkTriggered = true; e.invulnerableTimer = 5f; e.hp = e.maxHp * 0.12f; e.phase2 = true
        rings.add(ShockRing(e.x, e.z, 12f, 0xFFFF2438L, 0.78f, 0.78f))
        spawnParticles(e.x, e.def.radius, e.z, 0xFFFF2438L, 32)
        addText(e.x, e.def.radius * 2.8f, e.z, "BERSERK • INVULNERABLE", 0xFFFF5265L, 22f)
        showToast("${e.def.name} BERSERK! 5 SECONDS!")
        shakeMag = max(shakeMag, 0.75f)
        soundEngine.play(SoundEngine.Sfx.MEGABONK, 1.0f)
        return false
    }
    e.hp -= amount
    return true
}

fun GameEngine.updateProjectiles(dt: Float) {
    val it = projectiles.iterator()
    while (it.hasNext()) {
        val pr = it.next()
        var dead = false
        pr.life -= dt
        if (pr.isBoomerang) {
            pr.spin += dt * 16f
            if (!pr.returning) {
                pr.distTraveled += hypot(pr.vx, pr.vz) * dt
                if (pr.distTraveled > pr.range * 0.72f) pr.returning = true
            } else {
                val ang = atan2(playerX - pr.x, playerZ - pr.z)
                val sp = hypot(pr.vx, pr.vz)
                pr.vx = sin(ang) * sp
                pr.vz = cos(ang) * sp
                if (hypot(pr.x - playerX, pr.z - playerZ) < 1.15f) dead = true
            }
        }
        pr.x += pr.vx * dt
        pr.z += pr.vz * dt

        if (!pr.isBoomerang) {
            pr.distTraveled += hypot(pr.vx, pr.vz) * dt
            if (pr.life <= 0f || pr.distTraveled > pr.range || PlaygroundWorld.hitsWall(pr.x, pr.z, 0.32f)) dead = true
        }

        if (pr.isEnemy) {
            if (!dead && jumpTimer <= 0f && hypot(pr.x - playerX, pr.z - playerZ) < playerR + 0.35f) {
                damagePlayer(pr.damage)
                dead = true
            }
        } else if (!dead) {
            for (e in enemies.toList()) {
                if (e.dead || e.id in pr.hitIds) continue
                if (hypot(pr.x - e.x, pr.z - e.z) < e.def.radius + 0.4f) {
                    pr.hitIds.add(e.id)
                    hitEnemy(e, pr.damage, pr.knockback, atan2(pr.vx, pr.vz))
                    if (pr.chills) e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 0.7f else 1.5f)
                    if (pr.burns) e.burnTimer = max(e.burnTimer, 2.5f)
                    if (pr.isFireball) {
                        rings.add(ShockRing(pr.x, pr.z, 3.4f, pr.colorHex, 0.3f, 0.3f))
                        spawnParticles(pr.x, 1.0f, pr.z, pr.colorHex, 10)
                        for (o in enemies.toList()) {
                            if (!o.dead && o !== e && hypot(o.x - pr.x, o.z - pr.z) < 3.4f) {
                                hitEnemy(o, pr.damage * 0.6f, pr.knockback * 0.6f, atan2(o.x - pr.x, o.z - pr.z))
                                if (pr.burns) o.burnTimer = max(o.burnTimer, 2.5f)
                            }
                        }
                        dead = true
                    } else if (!pr.isBoomerang && !pr.pierces) {
                        dead = true
                    }
                    break
                }
            }
            if (!dead) {
                for (c in crates.toList()) {
                    if (hypot(pr.x - c.x, pr.z - c.z) < 1.05f) {
                        damageCrate(c, pr.damage)
                        if (!pr.isBoomerang && !pr.pierces) dead = true
                        break
                    }
                }
            }
        }
        if (dead) it.remove()
    }
}

fun GameEngine.updateGemsAndPickups(dt: Float) {
    val magnetRange = effectiveMagnet()
    val xpMul = effectiveXpMult()
    val goldMul = effectiveGoldMult()

    val git = gems.iterator()
    while (git.hasNext()) {
        val g = git.next()
        g.life -= dt
        g.bobPhase += dt * 4f
        val d = hypot(playerX - g.x, playerZ - g.z).coerceAtLeast(0.01f)
        if (d < magnetRange) {
            val pull = 14.5f * dt
            g.x += (playerX - g.x) / d * pull
            g.z += (playerZ - g.z) / d * pull
        }
        if (d < 1.0f) {
            if (g.kind == GemKind.XP) {
                xp += g.value * xpMul
                while (xp >= xpToNext) {
                    xp -= xpToNext
                    level++
                    xpToNext = xpToNext * 1.42f + 16f
                    pendingLevels++
                    soundEngine.play(SoundEngine.Sfx.LEVEL_UP, 0.7f)
                }
            } else {
                val gv = (g.value * goldMul).toInt().coerceAtLeast(1)
                gold += gv
                addText(playerX, 2.0f, playerZ, "+$gv", 0xFFFFBE2EL, 14f)
                if (gold >= 120) tryUnlockTrophy("rich")
            }
            soundEngine.play(SoundEngine.Sfx.PICKUP, 0.3f)
            git.remove()
        } else if (g.life <= 0f) {
            git.remove()
        }
    }

    val pit = pickups.iterator()
    while (pit.hasNext()) {
        val pk = pit.next()
        pk.life -= dt
        pk.bobPhase += dt * 3f
        if (hypot(pk.x - playerX, pk.z - playerZ) < 1.25f) {
            when (pk.kind) {
                PickupKind.HEAL -> {
                    playerHp = min(stats.maxHp, playerHp + stats.maxHp * 0.22f)
                    addText(playerX, 2.3f, playerZ, "+HP", 0xFF2ED573L, 19f)
                    soundEngine.play(SoundEngine.Sfx.HEAL, 0.58f)
                }
                PickupKind.MAGNET -> {
                    gems.forEach { gm -> gm.x = playerX; gm.z = playerZ }
                    addText(playerX, 2.3f, playerZ, "MAGNET!", 0xFF38BDF8L, 19f)
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.58f)
                }
                PickupKind.FRENZY -> {
                    frenzyTimer = 5.5f
                    tryUnlockTrophy("frenzy")
                    rings.add(ShockRing(playerX, playerZ, 4.5f, 0xFFF59E0BL, 0.4f, 0.4f))
                    addText(playerX, 2.3f, playerZ, "FRENZY!", 0xFFF59E0BL, 20f)
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.65f)
                }
                PickupKind.FREEZE -> {
                    globalFreezeTimer = 3.0f
                    enemies.forEach { e ->
                        if (!e.dead) e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 1.5f else 3.0f)
                    }
                    rings.add(ShockRing(playerX, playerZ, 12f, 0xFF38BDF8L, 0.55f, 0.55f))
                    addText(playerX, 2.3f, playerZ, "FREEZE ALL!", 0xFF38BDF8L, 20f)
                    soundEngine.play(SoundEngine.Sfx.ZAP, 0.7f)
                }
                PickupKind.GIANT -> {
                    giantTimer = 5.5f
                    tryUnlockTrophy("frenzy")
                    rings.add(ShockRing(playerX, playerZ, 5.0f, 0xFFC084FCL, 0.4f, 0.4f))
                    addText(playerX, 2.3f, playerZ, "GIANT MODE!", 0xFFC084FCL, 20f)
                    soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.7f)
                }
                PickupKind.RELIC -> {
                    val pool = GameCatalog.allRelics.filter { it.id in records.unlockedRelics && !hasRelic(it.id) }
                    if (pool.isNotEmpty()) {
                        grantRelic(pool.random(rng))
                    } else {
                        gold += 25
                        silverBonusThisRun += 2
                        playerHp = min(stats.maxHp, playerHp + stats.maxHp * 0.25f)
                        addText(playerX, 2.3f, playerZ, "+25G +2 SILV +HP!", 0xFFFDE047L, 19f)
                        soundEngine.play(SoundEngine.Sfx.SHRINE, 0.65f)
                    }
                }
            }
            pit.remove()
        } else if (pk.life <= 0f) {
            pit.remove()
        }
    }
}

fun GameEngine.updateEffects(dt: Float) {
    crates.forEach { if (it.hitFlash > 0f) it.hitFlash = (it.hitFlash - dt * 6f).coerceAtLeast(0f) }
    val rit = rings.iterator()
    while (rit.hasNext()) {
        val r = rit.next()
        r.life -= dt
        if (r.life <= 0f) rit.remove()
    }
    val bit = bolts.iterator()
    while (bit.hasNext()) {
        val b = bit.next()
        b.life -= dt
        if (b.life <= 0f) bit.remove()
    }
    val ptit = particles.iterator()
    while (ptit.hasNext()) {
        val p = ptit.next()
        p.life -= dt
        if (p.style == 2) {
            p.vx *= 0.97f
            p.vz *= 0.97f
        } else {
            p.vy -= 18f * dt
        }
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.z += p.vz * dt
        if (p.life <= 0f) ptit.remove()
    }
    val tbit = teleportBeams.iterator()
    while (tbit.hasNext()) {
        val tb = tbit.next()
        tb.life -= dt
        if (tb.life <= 0f) tbit.remove()
    }
    val tit = texts.iterator()
    while (tit.hasNext()) {
        val t = tit.next()
        t.life -= dt
        t.y += dt * 1.7f
        if (t.life <= 0f) tit.remove()
    }
}

fun GameEngine.spawnParticles(x: Float, y: Float, z: Float, colorHex: Long, count: Int) {
    if (particles.size > 140) return
    repeat(count) {
        val a = rng.nextFloat() * 2f * PI.toFloat()
        val sp = 2.5f + rng.nextFloat() * 4.5f
        val life = 0.28f + rng.nextFloat() * 0.22f
        particles.add(Particle(x, y, z, cos(a) * sp, 2f + rng.nextFloat() * 5f, sin(a) * sp, colorHex, life, life))
    }
}

fun GameEngine.addText(x: Float, y: Float, z: Float, text: String, colorHex: Long, sizePx: Float) {
    if (texts.size > 26) texts.removeAt(0)
    texts.add(FloatingText(x, y, z, text, colorHex, sizePx))
}

internal fun normAngle(a: Float): Float {
    var r = a
    while (r > PI) r -= (2 * PI).toFloat()
    while (r < -PI) r += (2 * PI).toFloat()
    return r
}
