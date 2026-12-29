package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties

/**
 * Shared records model mirroring Android GamePrefs.kt so GameEngine and TitleScreen
 * share the exact same type on Desktop PC.
 */
data class PlayerRecords(
    val bestWave: Int = 0,
    val bestKills: Int = 0,
    val bestCombo: Int = 0,
    val silver: Int = 0,
    val cratesBroken: Int = 0,
    val metaHp: Int = 0,
    val metaDmg: Int = 0,
    val metaSpd: Int = 0,
    val metaGold: Int = 0,
    val trophies: Set<String> = emptySet(),
    val unlockedHeroes: Set<String> = DEFAULT_HEROES,
    val unlockedWeapons: Set<String> = DEFAULT_WEAPONS,
    val unlockedRelics: Set<String> = DEFAULT_RELICS,
    val heroLevels: Map<String, Int> = emptyMap(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val difficultyId: String = "normal",
    val controlMode: String = "pc", // "mobile" or "pc"
    val screenShakeEnabled: Boolean = true,
    val showKeyHints: Boolean = true,
    val joystickFixed: Boolean = false,
    val autoAim: Boolean = true,
    val dailyDayKey: Int = 0,
    val dailyProgress: Map<String, Int> = emptyMap(),
    val dailyClaimedIds: Set<String> = emptySet(),
    val codexKills: Map<String, Int> = emptyMap(),
) {
    fun heroUpgradeLevel(heroId: String): Int = heroLevels[heroId] ?: 0

    companion object {
        val DEFAULT_HEROES = setOf("NEXI")
        val DEFAULT_WEAPONS = setOf("BAT")
        val DEFAULT_RELICS = setOf("thorns", "idol", "clover")
    }
}

/**
 * Persists [PlayerRecords] cleanly to %USERPROFILE%\.nexisplayground\records.properties
 * (or $HOME/.nexisplayground/records.properties on Linux/macOS).
 */
class DesktopRecordsStore(
    private val file: File = defaultSaveFile(),
) {
    private val lock = Any()
    private val _records = MutableStateFlow(loadFromDisk())
    val records: StateFlow<PlayerRecords> = _records.asStateFlow()

    val savePath: String get() = file.absolutePath

    private fun parseSet(raw: String?, defaults: Set<String> = emptySet()): Set<String> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return defaults
        return trimmed.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet() + defaults
    }

    private fun decodeHeroLevels(raw: String?): Map<String, Int> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, Int>()
        trimmed.split(',').forEach { entry ->
            val parts = entry.split(':')
            if (parts.size == 2) {
                val lvl = parts[1].toIntOrNull()
                if (parts[0].isNotBlank() && lvl != null && lvl > 0) {
                    result[parts[0].trim()] = lvl
                }
            }
        }
        return result
    }

    private fun encodeHeroLevels(levels: Map<String, Int>): String =
        levels.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

    private fun loadFromDisk(): PlayerRecords {
        if (!file.exists()) return PlayerRecords()
        return runCatching {
            val props = Properties()
            FileInputStream(file).use { props.load(it) }
            PlayerRecords(
                bestWave = props.getProperty("best_wave")?.toIntOrNull() ?: 0,
                bestKills = props.getProperty("best_kills")?.toIntOrNull() ?: 0,
                bestCombo = props.getProperty("best_combo")?.toIntOrNull() ?: 0,
                silver = props.getProperty("silver")?.toIntOrNull() ?: 0,
                cratesBroken = props.getProperty("crates_broken")?.toIntOrNull() ?: 0,
                metaHp = props.getProperty("meta_hp")?.toIntOrNull()?.coerceIn(0, 5) ?: 0,
                metaDmg = props.getProperty("meta_dmg")?.toIntOrNull()?.coerceIn(0, 5) ?: 0,
                metaSpd = props.getProperty("meta_spd")?.toIntOrNull()?.coerceIn(0, 5) ?: 0,
                metaGold = props.getProperty("meta_gold")?.toIntOrNull()?.coerceIn(0, 5) ?: 0,
                trophies = parseSet(props.getProperty("trophies")),
                unlockedHeroes = parseSet(props.getProperty("unlocked_heroes"), PlayerRecords.DEFAULT_HEROES),
                unlockedWeapons = parseSet(props.getProperty("unlocked_weapons"), PlayerRecords.DEFAULT_WEAPONS),
                unlockedRelics = parseSet(props.getProperty("unlocked_relics"), PlayerRecords.DEFAULT_RELICS),
                heroLevels = decodeHeroLevels(props.getProperty("hero_levels")),
                soundEnabled = props.getProperty("sound_enabled")?.toBooleanStrictOrNull() ?: true,
                musicEnabled = props.getProperty("music_enabled")?.toBooleanStrictOrNull() ?: true,
                difficultyId = props.getProperty("difficulty")?.takeIf { it.isNotBlank() } ?: "normal",
                controlMode = props.getProperty("control_mode")?.takeIf { it.isNotBlank() } ?: "pc",
                screenShakeEnabled = props.getProperty("screen_shake")?.toBooleanStrictOrNull() ?: true,
                showKeyHints = props.getProperty("show_key_hints")?.toBooleanStrictOrNull() ?: true,
                joystickFixed = props.getProperty("joystick_fixed")?.toBooleanStrictOrNull() ?: false,
                autoAim = props.getProperty("auto_aim")?.toBooleanStrictOrNull() ?: true,
                dailyDayKey = props.getProperty("daily_day_key")?.toIntOrNull() ?: 0,
                dailyProgress = com.example.game.DailyAndCodex.decodeIntMap(props.getProperty("daily_progress")),
                dailyClaimedIds = parseSet(props.getProperty("daily_claimed_ids")),
                codexKills = com.example.game.DailyAndCodex.decodeIntMap(props.getProperty("codex_kills")),
            )
        }.getOrDefault(PlayerRecords())
    }

    private fun saveToDisk(rec: PlayerRecords) {
        runCatching {
            file.parentFile?.mkdirs()
            val props = Properties().apply {
                setProperty("best_wave", rec.bestWave.toString())
                setProperty("best_kills", rec.bestKills.toString())
                setProperty("best_combo", rec.bestCombo.toString())
                setProperty("silver", rec.silver.toString())
                setProperty("crates_broken", rec.cratesBroken.toString())
                setProperty("meta_hp", rec.metaHp.toString())
                setProperty("meta_dmg", rec.metaDmg.toString())
                setProperty("meta_spd", rec.metaSpd.toString())
                setProperty("meta_gold", rec.metaGold.toString())
                setProperty("trophies", rec.trophies.sorted().joinToString(","))
                setProperty("unlocked_heroes", rec.unlockedHeroes.sorted().joinToString(","))
                setProperty("unlocked_weapons", rec.unlockedWeapons.sorted().joinToString(","))
                setProperty("unlocked_relics", rec.unlockedRelics.sorted().joinToString(","))
                setProperty("hero_levels", encodeHeroLevels(rec.heroLevels))
                setProperty("sound_enabled", rec.soundEnabled.toString())
                setProperty("music_enabled", rec.musicEnabled.toString())
                setProperty("difficulty", rec.difficultyId)
                setProperty("control_mode", rec.controlMode)
                setProperty("screen_shake", rec.screenShakeEnabled.toString())
                setProperty("show_key_hints", rec.showKeyHints.toString())
                setProperty("joystick_fixed", rec.joystickFixed.toString())
                setProperty("auto_aim", rec.autoAim.toString())
                setProperty("daily_day_key", rec.dailyDayKey.toString())
                setProperty("daily_progress", com.example.game.DailyAndCodex.encodeIntMap(rec.dailyProgress))
                setProperty("daily_claimed_ids", rec.dailyClaimedIds.sorted().joinToString(","))
                setProperty("codex_kills", com.example.game.DailyAndCodex.encodeIntMap(rec.codexKills))
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            FileOutputStream(tmp).use { props.store(it, "Nexi's Playground Desktop Save") }
            if (!tmp.renameTo(file)) {
                FileOutputStream(file).use { props.store(it, "Nexi's Playground Desktop Save") }
                tmp.delete()
            }
        }
    }

    private inline fun update(transform: (PlayerRecords) -> PlayerRecords): PlayerRecords {
        synchronized(lock) {
            val next = transform(_records.value)
            _records.value = next
            saveToDisk(next)
            return next
        }
    }

    fun recordRun(wave: Int, kills: Int, maxCombo: Int, silverEarned: Int) {
        update { rec ->
            rec.copy(
                bestWave = maxOf(rec.bestWave, wave),
                bestKills = maxOf(rec.bestKills, kills),
                bestCombo = maxOf(rec.bestCombo, maxCombo),
                silver = rec.silver + silverEarned.coerceAtLeast(0),
            )
        }
    }

    fun incrementCrates(newTotal: Int) {
        update { rec ->
            rec.copy(cratesBroken = maxOf(rec.cratesBroken, newTotal))
        }
    }

    fun unlockTrophy(id: String, rewardSilver: Int) {
        update { rec ->
            if (id in rec.trophies) rec else rec.copy(
                trophies = rec.trophies + id,
                silver = rec.silver + rewardSilver.coerceAtLeast(0),
            )
        }
    }

    fun buyMetaUpgrade(id: String, cost: Int): Boolean {
        var bought = false
        update { rec ->
            if (rec.silver < cost) return@update rec
            when (id) {
                "hp" -> if (rec.metaHp < 5) {
                    bought = true; rec.copy(silver = rec.silver - cost, metaHp = rec.metaHp + 1)
                } else rec
                "dmg" -> if (rec.metaDmg < 5) {
                    bought = true; rec.copy(silver = rec.silver - cost, metaDmg = rec.metaDmg + 1)
                } else rec
                "spd" -> if (rec.metaSpd < 5) {
                    bought = true; rec.copy(silver = rec.silver - cost, metaSpd = rec.metaSpd + 1)
                } else rec
                "gold" -> if (rec.metaGold < 5) {
                    bought = true; rec.copy(silver = rec.silver - cost, metaGold = rec.metaGold + 1)
                } else rec
                else -> rec
            }
        }
        return bought
    }

    fun unlockHero(id: String, cost: Int): Boolean {
        var unlocked = false
        update { rec ->
            if (id in rec.unlockedHeroes || rec.silver < cost) rec else {
                unlocked = true
                rec.copy(silver = rec.silver - cost, unlockedHeroes = rec.unlockedHeroes + id)
            }
        }
        return unlocked
    }

    fun unlockWeapon(id: String, cost: Int): Boolean {
        var unlocked = false
        update { rec ->
            if (id in rec.unlockedWeapons || rec.silver < cost) rec else {
                unlocked = true
                rec.copy(silver = rec.silver - cost, unlockedWeapons = rec.unlockedWeapons + id)
            }
        }
        return unlocked
    }

    fun unlockRelic(id: String, cost: Int): Boolean {
        var unlocked = false
        update { rec ->
            if (id in rec.unlockedRelics || rec.silver < cost) rec else {
                unlocked = true
                rec.copy(silver = rec.silver - cost, unlockedRelics = rec.unlockedRelics + id)
            }
        }
        return unlocked
    }

    fun openLootBox(
        cost: Int,
        unlockHeroId: String? = null,
        unlockWeaponId: String? = null,
        upgradeHeroId: String? = null,
        maxStatLevel: Int = 10,
    ): Boolean {
        var succeeded = false
        update { rec ->
            if (rec.silver < cost) return@update rec
            when {
                unlockHeroId != null && unlockHeroId !in rec.unlockedHeroes -> {
                    succeeded = true
                    rec.copy(
                        silver = rec.silver - cost,
                        unlockedHeroes = rec.unlockedHeroes + unlockHeroId,
                    )
                }
                unlockWeaponId != null && unlockWeaponId !in rec.unlockedWeapons -> {
                    succeeded = true
                    rec.copy(
                        silver = rec.silver - cost,
                        unlockedWeapons = rec.unlockedWeapons + unlockWeaponId,
                    )
                }
                upgradeHeroId != null -> {
                    val lvl = rec.heroLevels[upgradeHeroId] ?: 0
                    if (lvl < maxStatLevel) {
                        succeeded = true
                        rec.copy(
                            silver = rec.silver - cost,
                            heroLevels = rec.heroLevels + (upgradeHeroId to (lvl + 1)),
                        )
                    } else rec
                }
                else -> rec
            }
        }
        return succeeded
    }

    fun setSoundEnabled(enabled: Boolean) {
        update { it.copy(soundEnabled = enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        update { it.copy(musicEnabled = enabled) }
    }

    fun setDifficulty(diffId: String) {
        update { it.copy(difficultyId = diffId) }
    }

    fun setControlMode(mode: String) {
        update { it.copy(controlMode = mode) }
    }

    fun setScreenShakeEnabled(enabled: Boolean) {
        update { it.copy(screenShakeEnabled = enabled) }
    }

    fun setShowKeyHints(enabled: Boolean) {
        update { it.copy(showKeyHints = enabled) }
    }

    fun setJoystickFixed(fixed: Boolean) {
        update { it.copy(joystickFixed = fixed) }
    }

    fun setAutoAim(enabled: Boolean) {
        update { it.copy(autoAim = enabled) }
    }

    fun recordRunProgress(
        dayKey: Int,
        kills: Int,
        elites: Int,
        crates: Int,
        synergies: Int,
        maxFloor: Int,
        monsterKills: Map<String, Int>,
    ) {
        update { rec ->
            val progress = if (rec.dailyDayKey == dayKey) rec.dailyProgress.toMutableMap() else mutableMapOf()
            val claimed = if (rec.dailyDayKey == dayKey) rec.dailyClaimedIds else emptySet()
            if (kills > 0) progress["kills"] = (progress["kills"] ?: 0) + kills
            if (elites > 0) progress["elites"] = (progress["elites"] ?: 0) + elites
            if (crates > 0) progress["crates"] = (progress["crates"] ?: 0) + crates
            if (synergies > 0) progress["synergies"] = (progress["synergies"] ?: 0) + synergies
            if (maxFloor > 0) progress["max_floor"] = maxOf(progress["max_floor"] ?: 0, maxFloor)

            val codex = rec.codexKills.toMutableMap()
            monsterKills.forEach { (id, count) ->
                if (count > 0) codex[id] = (codex[id] ?: 0) + count
            }
            rec.copy(
                dailyDayKey = dayKey,
                dailyProgress = progress,
                dailyClaimedIds = claimed,
                codexKills = codex,
            )
        }
    }

    fun claimDailyQuest(dayKey: Int, questId: String, metric: String, target: Int, rewardSilver: Int): Boolean {
        var claimedNow = false
        update { rec ->
            if (rec.dailyDayKey != dayKey || questId in rec.dailyClaimedIds) return@update rec
            if ((rec.dailyProgress[metric] ?: 0) >= target) {
                claimedNow = true
                rec.copy(
                    dailyClaimedIds = rec.dailyClaimedIds + questId,
                    silver = rec.silver + rewardSilver,
                )
            } else {
                rec
            }
        }
        return claimedNow
    }

    companion object {
        fun defaultSaveFile(): File {
            val home = System.getenv("USERPROFILE")?.takeIf { it.isNotBlank() }
                ?: System.getProperty("user.home")
                ?: "."
            return File(File(home, ".nexisplayground"), "records.properties")
        }
    }
}
