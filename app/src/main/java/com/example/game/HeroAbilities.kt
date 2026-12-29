package com.example.game

import com.example.audio.SoundEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal fun GameEngine.executeHeroAbility() {
    val aoe = effectiveAoe()
    val dmgMult = effectiveDmgMult()
    val kbMult = effectiveKnockback()
    val col = hero.abilityColorHex
    val manualAim = mouseAimActive && (!autoAim || manualAimHeld)
    val aimHeading = if (manualAim) mouseAimAngle else playerFacing

    when (hero) {
        HeroType.NEXI -> {
            val range = 4.8f * aoe
            val dmg = 34f * dmgMult
            val kb = 19f * kbMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.40f, 0.40f))
            rings.add(ShockRing(playerX, playerZ, range * 0.68f, 0xFFFFD166L, 0.30f, 0.30f))
            spawnParticles(playerX, 0.8f, playerZ, col, 18)
            spawnParticles(playerX, 0.9f, playerZ, 0xFFFFD166L, 10)
            shakeMag = max(shakeMag, 0.48f)
            hitstopTimer = max(hitstopTimer, 0.03f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.82f)
            var linked = 0
            for (e in enemies.toList()) {
                if (e.dead) continue
                if (hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    if (linked < 5) {
                        bolts.add(LightningBolt(playerX, playerZ, e.x, e.z, col))
                        linked++
                    }
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            addText(playerX, 2.35f, playerZ, if (linked >= 2) "THUNDER x$linked!" else "THUNDER SLAM!", 0xFF9DF2FFL, 20f)
        }

        HeroType.SPUD -> {
            val range = 4.5f * aoe
            val dmg = 32f * dmgMult
            val kb = 18f * kbMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.38f, 0.38f))
            spawnParticles(playerX, 0.7f, playerZ, col, 16)
            shakeMag = max(shakeMag, 0.45f)
            hitstopTimer = max(hitstopTimer, 0.025f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.78f)
            var linked = 0
            for (e in enemies.toList()) {
                if (e.dead) continue
                if (hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    if (linked < 5) {
                        bolts.add(LightningBolt(playerX, playerZ, e.x, e.z, 0xFF38BDF8L))
                        linked++
                    }
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            addText(playerX, 2.3f, playerZ, if (linked >= 2) "BONK x$linked!" else "BONK SLAM!", 0xFFFFE066L, 20f)
        }

        HeroType.CALCIUM -> {
            val dmg = 19f * dmgMult
            val kb = 6f * kbMult
            val count = 12
            for (i in 0 until count) {
                val a = (i.toFloat() / count) * (2f * PI.toFloat()) + aimHeading
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 18.5f, cos(a) * 18.5f, dmg, kb, false, col, 12.0f * aoe, life = 1.05f)
                )
            }
            speedBoostTimer = 1.5f
            rings.add(ShockRing(playerX, playerZ, 3.2f, col, 0.28f, 0.28f))
            spawnParticles(playerX, 0.9f, playerZ, col, 12)
            soundEngine.play(SoundEngine.Sfx.SHOTGUN, 0.65f)
            shakeMag = max(shakeMag, 0.22f)
            addText(playerX, 2.3f, playerZ, "BONE NOVA!", col, 19f)
        }

        HeroType.MEGACHAD -> {
            val range = 5.2f * aoe
            val dmg = 20f * dmgMult
            val kb = 24f * kbMult
            shield = min(stats.maxShield + 1, shield + 1)
            val healAmt = stats.maxHp * 0.08f
            playerHp = min(stats.maxHp, playerHp + healAmt)
            hurtTimer = max(hurtTimer, 0.55f)
            rings.add(ShockRing(playerX, playerZ, range, col, 0.45f, 0.45f))
            spawnParticles(playerX, 0.9f, playerZ, col, 18)
            shakeMag = max(shakeMag, 0.35f)
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            addText(playerX, 2.3f, playerZ, "AEGIS +${healAmt.toInt()} HP!", col, 19f)
        }

        HeroType.FOX -> {
            val dmg = 24f * dmgMult
            val kb = 8f * kbMult
            val nearest = if (manualAim) emptyList() else enemies.filter { !it.dead }.sortedBy { hypot(it.x - playerX, it.z - playerZ) }.take(4)
            val baseAng = if (nearest.isNotEmpty()) atan2(nearest.first().x - playerX, nearest.first().z - playerZ) else aimHeading
            for (i in 0 until 4) {
                val a = if (manualAim) {
                    aimHeading + (i - 1.5f) * 0.16f
                } else if (i < nearest.size) {
                    atan2(nearest[i].x - playerX, nearest[i].z - playerZ)
                } else {
                    baseAng + i * (PI.toFloat() / 2f)
                }
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 16.5f, cos(a) * 16.5f, dmg, kb, false, col, 11.5f * aoe, life = 3.0f, isBoomerang = true)
                )
            }
            hurtTimer = max(hurtTimer, 0.3f)
            rings.add(ShockRing(playerX, playerZ, 2.6f, col, 0.25f, 0.25f))
            spawnParticles(playerX, 0.8f, playerZ, col, 12)
            soundEngine.play(SoundEngine.Sfx.DASH, 0.65f)
            addText(playerX, 2.3f, playerZ, "FLURRY x4!", col, 19f)
        }

        HeroType.AMOG -> {
            val range = 5.0f * aoe
            val dmg = 28f * dmgMult
            val kb = 10f * kbMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.42f, 0.42f))
            spawnParticles(playerX, 0.8f, playerZ, col, 16)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.72f)
            shakeMag = max(shakeMag, 0.3f)
            var drained = 0
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    bolts.add(LightningBolt(e.x, e.z, playerX, playerZ, col, 0.28f, 0.28f))
                    drained++
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            val healAmt = (drained * 3.5f).coerceAtMost(stats.maxHp * 0.18f)
            if (healAmt > 0f) playerHp = min(stats.maxHp, playerHp + healAmt)
            addText(playerX, 2.3f, playerZ, if (healAmt > 0f) "SIPHON +${healAmt.toInt()} HP!" else "BLOOD NOVA!", col, 19f)
        }

        HeroType.VALKYRIE -> {
            val range = 4.8f * aoe
            val dmg = 30f * dmgMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.38f, 0.38f))
            spawnParticles(playerX, 0.9f, playerZ, col, 16)
            shakeMag = max(shakeMag, 0.32f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.72f)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, 15f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            for (off in listOf(-0.22f, 0f, 0.22f)) {
                val a = aimHeading + off
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 23f, cos(a) * 23f, dmg * 0.95f, 9f * kbMult, false, col, 14f * aoe, life = 1.0f, pierces = true)
                )
            }
            addText(playerX, 2.3f, playerZ, "SKY DIVE!", col, 19f)
        }

        HeroType.FROSTBIT -> {
            val range = 7.4f * aoe
            val dmg = 22f * dmgMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.48f, 0.48f))
            spawnParticles(playerX, 0.9f, playerZ, col, 20)
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.72f)
            var frozen = 0
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, 8f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                    e.freezeTimer = max(e.freezeTimer, if (e.isBoss) 1.5f else 2.8f)
                    frozen++
                }
            }
            addText(playerX, 2.3f, playerZ, if (frozen > 0) "BLIZZARD x$frozen!" else "BLIZZARD!", col, 19f)
        }

        HeroType.REAPER -> {
            val range = 5.8f * aoe
            val dmg = 34f * dmgMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.42f, 0.42f))
            spawnParticles(playerX, 0.8f, playerZ, col, 18)
            shakeMag = max(shakeMag, 0.36f)
            soundEngine.play(SoundEngine.Sfx.BONK, 0.78f)
            var reaped = 0
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, 12f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                    reaped++
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            val healAmt = (reaped * 3.0f).coerceAtMost(stats.maxHp * 0.20f)
            if (healAmt > 0f) playerHp = min(stats.maxHp, playerHp + healAmt)
            addText(playerX, 2.3f, playerZ, "HARVEST +${healAmt.toInt()} HP!", col, 19f)
        }

        HeroType.SOLARIS -> {
            val dmg = 26f * dmgMult
            val range = 5.6f * aoe
            for (i in 0 until 6) {
                val a = aimHeading + i * (2f * PI.toFloat() / 6f)
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 16.5f, cos(a) * 16.5f, dmg, 6f * kbMult, false, col, 11.5f * aoe, life = 2.8f, isBoomerang = true, burns = true)
                )
            }
            rings.add(ShockRing(playerX, playerZ, range, col, 0.42f, 0.42f))
            spawnParticles(playerX, 1.0f, playerZ, col, 16)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.68f)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg * 0.8f, 10f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                    e.burnTimer = max(e.burnTimer, 3.0f)
                }
            }
            addText(playerX, 2.3f, playerZ, "SOLAR FLARE!", col, 19f)
        }

        HeroType.ARCHER -> {
            val dmg = 20f * dmgMult
            for (i in -3..4) {
                val a = aimHeading + i * 0.14f
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 22f, cos(a) * 22f, dmg, 5f * kbMult, false, col, 14f * aoe, life = 0.9f, pierces = true)
                )
            }
            speedBoostTimer = 1.8f
            rings.add(ShockRing(playerX, playerZ, 2.8f, col, 0.25f, 0.25f))
            soundEngine.play(SoundEngine.Sfx.SHOOT, 0.68f)
            addText(playerX, 2.3f, playerZ, "ARROW RAIN!", col, 19f)
        }

        HeroType.TITAN -> {
            val range = 6.2f * aoe
            val dmg = 42f * dmgMult
            val kb = 24f * kbMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.48f, 0.48f))
            spawnParticles(playerX, 0.9f, playerZ, 0xFFFDE047L, 22)
            shakeMag = max(shakeMag, 0.56f)
            hitstopTimer = max(hitstopTimer, 0.03f)
            soundEngine.play(SoundEngine.Sfx.MEGABONK, 0.85f)
            var linked = 0
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, kb, atan2(e.x - playerX, e.z - playerZ))
                    if (linked < 6) {
                        bolts.add(LightningBolt(playerX, playerZ, e.x, e.z, 0xFFFDE047L))
                        linked++
                    }
                }
            }
            for (c in crates.toList()) {
                if (hypot(c.x - playerX, c.z - playerZ) < range + 0.72f) damageCrate(c, dmg)
            }
            addText(playerX, 2.3f, playerZ, "THUNDER QUAKE!", col, 20f)
        }

        HeroType.ALCHEMIST -> {
            val dmg = 26f * dmgMult
            val targets = if (manualAim) emptyList() else enemies.filter { !it.dead }.sortedBy { hypot(it.x - playerX, it.z - playerZ) }.take(3)
            for (i in 0 until 3) {
                val tx = if (i < targets.size) targets[i].x else playerX + sin(aimHeading + (i - 1) * 0.38f) * 5.2f
                val tz = if (i < targets.size) targets[i].z else playerZ + cos(aimHeading + (i - 1) * 0.38f) * 5.2f
                val r = 3.8f * aoe
                rings.add(ShockRing(tx, tz, r, col, 0.55f, 0.55f))
                spawnParticles(tx, 0.8f, tz, col, 12)
                for (e in enemies.toList()) {
                    if (!e.dead && hypot(e.x - tx, e.z - tz) < r + e.def.radius) {
                        hitEnemy(e, dmg, 5f * kbMult, atan2(e.x - tx, e.z - tz))
                        e.burnTimer = max(e.burnTimer, 3.0f)
                    }
                }
            }
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.66f)
            addText(playerX, 2.3f, playerZ, "PLAGUE BOMB!", col, 19f)
        }

        HeroType.ROGUE -> {
            val dmg = 24f * dmgMult
            for (i in 0 until 8) {
                val a = aimHeading + i * (2f * PI.toFloat() / 8f)
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 21f, cos(a) * 21f, dmg, 5f * kbMult, false, 0xFF38BDF8L, 10.5f * aoe, life = 0.7f, pierces = true)
                )
            }
            hurtTimer = max(hurtTimer, 0.75f)
            speedBoostTimer = 1.4f
            rings.add(ShockRing(playerX, playerZ, 3.4f, 0xFF38BDF8L, 0.28f, 0.28f))
            soundEngine.play(SoundEngine.Sfx.DASH, 0.72f)
            addText(playerX, 2.3f, playerZ, "SHADOW STEP!", 0xFF38BDF8L, 19f)
        }

        HeroType.PRISM -> {
            val dmg = 34f * dmgMult
            val beamRange = 14f * aoe
            for (i in 0 until 6) {
                val a = aimHeading + i * (2f * PI.toFloat() / 6f)
                val ex = playerX + sin(a) * beamRange
                val ez = playerZ + cos(a) * beamRange
                bolts.add(LightningBolt(playerX, playerZ, ex, ez, col, 0.30f, 0.30f))
                for (e in enemies.toList()) {
                    if (e.dead) continue
                    val d = hypot(e.x - playerX, e.z - playerZ)
                    if (d <= beamRange) {
                        val ea = atan2(e.x - playerX, e.z - playerZ)
                        if (abs(normAngle(ea - a)) < 0.20f) hitEnemy(e, dmg, 6f * kbMult, a)
                    }
                }
            }
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.78f)
            shakeMag = max(shakeMag, 0.28f)
            addText(playerX, 2.3f, playerZ, "RAY BURST!", col, 19f)
        }

        HeroType.ASTRAL -> {
            val dmg = 42f * dmgMult
            val targets = if (manualAim) emptyList() else enemies.filter { !it.dead }.sortedBy { hypot(it.x - playerX, it.z - playerZ) }.take(4)
            for (i in 0 until 4) {
                val tx = if (i < targets.size) targets[i].x else playerX + sin(aimHeading + (i - 1.5f) * 0.28f) * (4.0f + i * 1.1f)
                val tz = if (i < targets.size) targets[i].z else playerZ + cos(aimHeading + (i - 1.5f) * 0.28f) * (4.0f + i * 1.1f)
                val r = 4.2f * aoe
                rings.add(ShockRing(tx, tz, r, col, 0.48f, 0.48f))
                spawnParticles(tx, 1.2f, tz, 0xFFFEF08AL, 14)
                for (e in enemies.toList()) {
                    if (!e.dead && hypot(e.x - tx, e.z - tz) < r + e.def.radius) {
                        hitEnemy(e, dmg, 12f * kbMult, atan2(e.x - tx, e.z - tz))
                    }
                }
            }
            shakeMag = max(shakeMag, 0.44f)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.76f)
            addText(playerX, 2.3f, playerZ, "STARFALL!", col, 19f)
        }

        HeroType.PYRO -> {
            val range = 6.2f * aoe
            val dmg = 30f * dmgMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.42f, 0.42f))
            spawnParticles(playerX, 0.9f, playerZ, 0xFFFDE047L, 22)
            shakeMag = max(shakeMag, 0.34f)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.78f)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, 12f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                    e.burnTimer = max(e.burnTimer, 3.8f)
                }
            }
            addText(playerX, 2.3f, playerZ, "INFERNO LASH!", col, 19f)
        }

        HeroType.SHINOBI -> {
            val dmg = 20f * dmgMult
            for (i in 0 until 14) {
                val a = aimHeading + i * (2f * PI.toFloat() / 14f)
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 20f, cos(a) * 20f, dmg, 4f * kbMult, false, col, 12f * aoe, life = 0.85f, pierces = true)
                )
            }
            hurtTimer = max(hurtTimer, 0.55f)
            speedBoostTimer = 1.6f
            rings.add(ShockRing(playerX, playerZ, 3.8f, col, 0.30f, 0.30f))
            soundEngine.play(SoundEngine.Sfx.DASH, 0.74f)
            addText(playerX, 2.3f, playerZ, "STORM STARS!", col, 19f)
        }

        HeroType.WARDEN -> {
            val range = 5.6f * aoe
            val dmg = 26f * dmgMult
            shield = min(stats.maxShield + 2, shield + 2)
            hurtTimer = max(hurtTimer, 0.75f)
            rings.add(ShockRing(playerX, playerZ, range, col, 0.48f, 0.48f))
            spawnParticles(playerX, 0.9f, playerZ, col, 18)
            shakeMag = max(shakeMag, 0.42f)
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.78f)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, 28f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            addText(playerX, 2.3f, playerZ, "FORTRESS +2!", col, 19f)
        }

        HeroType.CORSAIR -> {
            val dmg = 38f * dmgMult
            for (i in -2..2) {
                val a = aimHeading + i * 0.22f
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 14f, cos(a) * 14f, dmg, 14f * kbMult, false, col, 12.5f * aoe, isFireball = true)
                )
            }
            shakeMag = max(shakeMag, 0.44f)
            soundEngine.play(SoundEngine.Sfx.FIRE, 0.80f)
            addText(playerX, 2.3f, playerZ, "BROADSIDE!", col, 19f)
        }

        HeroType.SAMURAI -> {
            val dmg = 32f * dmgMult
            for (i in -2..3) {
                val a = aimHeading + (i - 0.5f) * 0.20f
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 23f, cos(a) * 23f, dmg, 9f * kbMult, false, col, 10.5f * aoe, life = 0.65f, pierces = true)
                )
            }
            speedBoostTimer = 1.5f
            rings.add(ShockRing(playerX, playerZ, 4.2f, col, 0.30f, 0.30f))
            soundEngine.play(SoundEngine.Sfx.BONK, 0.72f)
            addText(playerX, 2.3f, playerZ, "BLADE DASH!", col, 19f)
        }

        HeroType.DAWN -> {
            val range = 7.2f * aoe
            val dmg = 34f * dmgMult
            val healAmt = stats.maxHp * 0.14f
            playerHp = min(stats.maxHp, playerHp + healAmt)
            rings.add(ShockRing(playerX, playerZ, range, col, 0.52f, 0.52f))
            spawnParticles(playerX, 1.0f, playerZ, 0xFFFFFFFFL, 22)
            shakeMag = max(shakeMag, 0.42f)
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.78f)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, 15f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                    e.burnTimer = max(e.burnTimer, 2.5f)
                }
            }
            addText(playerX, 2.3f, playerZ, "SUPERNOVA +${healAmt.toInt()}!", col, 19f)
        }

        HeroType.WARLOCK -> {
            val range = 8.2f * aoe
            val dmg = 36f * dmgMult
            rings.add(ShockRing(playerX, playerZ, range, col, 0.56f, 0.56f))
            spawnParticles(playerX, 1.0f, playerZ, 0xFFF0ABFCL, 22)
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.80f)
            for (e in enemies.toList()) {
                if (e.dead) continue
                val d = hypot(e.x - playerX, e.z - playerZ)
                if (d in 1.2f..range) {
                    val pull = if (e.isBoss) 1.5f else 4.2f
                    val px = e.x + (playerX - e.x) / d * pull
                    val pz = e.z + (playerZ - e.z) / d * pull
                    val res = PlaygroundWorld.resolveWalls(px, pz, e.def.radius)
                    e.x = res.first
                    e.z = res.second
                    hitEnemy(e, dmg, 0f, atan2(playerX - e.x, playerZ - e.z))
                }
            }
            addText(playerX, 2.3f, playerZ, "BLACK HOLE!", col, 20f)
        }

        HeroType.MECHA -> {
            val range = 5.4f * aoe
            val dmg = 28f * dmgMult
            frenzyTimer = max(frenzyTimer, 3.0f)
            rings.add(ShockRing(playerX, playerZ, range, col, 0.40f, 0.40f))
            spawnParticles(playerX, 0.9f, playerZ, 0xFFFB923CL, 18)
            shakeMag = max(shakeMag, 0.34f)
            soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
            for (e in enemies.toList()) {
                if (!e.dead && hypot(e.x - playerX, e.z - playerZ) < range + e.def.radius) {
                    hitEnemy(e, dmg, 14f * kbMult, atan2(e.x - playerX, e.z - playerZ))
                }
            }
            addText(playerX, 2.3f, playerZ, "OVERDRIVE!", col, 20f)
        }

        HeroType.GLACIER -> {
            val dmg = 28f * dmgMult
            shield = min(stats.maxShield + 1, shield + 1)
            for (i in 0 until 8) {
                val a = aimHeading + i * (2f * PI.toFloat() / 8f)
                projectiles.add(
                    Projectile(playerX, playerZ, sin(a) * 20f, cos(a) * 20f, dmg, 7f * kbMult, false, col, 13f * aoe, life = 1.0f, pierces = true, chills = true)
                )
            }
            rings.add(ShockRing(playerX, playerZ, 4.4f, col, 0.40f, 0.40f))
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.74f)
            addText(playerX, 2.3f, playerZ, "ICE PRISON!", col, 19f)
        }

        HeroType.STORM -> {
            val targets = enemies.filter { !it.dead && hypot(it.x - playerX, it.z - playerZ) < 12f * aoe }
                .sortedBy { hypot(it.x - playerX, it.z - playerZ) }
                .take(8)
            val dmg = 38f * dmgMult
            var prevX = playerX
            var prevZ = playerZ
            for (t in targets) {
                hitEnemy(t, dmg, 8f * kbMult, atan2(t.x - playerX, t.z - playerZ))
                bolts.add(LightningBolt(prevX, prevZ, t.x, t.z, col, 0.28f, 0.28f))
                prevX = t.x
                prevZ = t.z
            }
            rings.add(ShockRing(playerX, playerZ, 5.2f * aoe, col, 0.40f, 0.40f))
            shakeMag = max(shakeMag, 0.40f)
            soundEngine.play(SoundEngine.Sfx.ZAP, 0.82f)
            addText(playerX, 2.3f, playerZ, "MJOLNIR x${targets.size}!", col, 20f)
        }
    }
}
