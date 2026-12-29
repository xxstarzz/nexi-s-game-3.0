package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.spudDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexi_playground_prefs")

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
    val controlMode: String = "mobile", // "mobile" or "pc"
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

class GamePrefsRepository(private val context: Context) {
    private object Keys {
        val BEST_WAVE = intPreferencesKey("best_wave")
        val BEST_KILLS = intPreferencesKey("best_kills")
        val BEST_COMBO = intPreferencesKey("best_combo")
        val SILVER = intPreferencesKey("silver")
        val CRATES_BROKEN = intPreferencesKey("crates_broken")
        val META_HP = intPreferencesKey("meta_hp")
        val META_DMG = intPreferencesKey("meta_dmg")
        val META_SPD = intPreferencesKey("meta_spd")
        val META_GOLD = intPreferencesKey("meta_gold")
        val TROPHIES = stringSetPreferencesKey("trophies")
        val UNLOCKED_HEROES = stringSetPreferencesKey("unlocked_heroes")
        val UNLOCKED_WEAPONS = stringSetPreferencesKey("unlocked_weapons")
        val UNLOCKED_RELICS = stringSetPreferencesKey("unlocked_relics")
        val HERO_LEVELS = stringSetPreferencesKey("hero_levels")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val CONTROL_MODE = stringPreferencesKey("control_mode")
        val SCREEN_SHAKE = booleanPreferencesKey("screen_shake")
        val SHOW_KEY_HINTS = booleanPreferencesKey("show_key_hints")
        val JOYSTICK_FIXED = booleanPreferencesKey("joystick_fixed")
        val AUTO_AIM = booleanPreferencesKey("auto_aim")
        val DAILY_DAY_KEY = intPreferencesKey("daily_day_key")
        val DAILY_PROGRESS = stringPreferencesKey("daily_progress")
        val DAILY_CLAIMED_IDS = stringSetPreferencesKey("daily_claimed_ids")
        val CODEX_KILLS = stringPreferencesKey("codex_kills")
    }

    val records: Flow<PlayerRecords> = context.spudDataStore.data.map { prefs ->
        PlayerRecords(
            bestWave = prefs[Keys.BEST_WAVE] ?: 0,
            bestKills = prefs[Keys.BEST_KILLS] ?: 0,
            bestCombo = prefs[Keys.BEST_COMBO] ?: 0,
            silver = prefs[Keys.SILVER] ?: 0,
            cratesBroken = prefs[Keys.CRATES_BROKEN] ?: 0,
            metaHp = prefs[Keys.META_HP] ?: 0,
            metaDmg = prefs[Keys.META_DMG] ?: 0,
            metaSpd = prefs[Keys.META_SPD] ?: 0,
            metaGold = prefs[Keys.META_GOLD] ?: 0,
            trophies = prefs[Keys.TROPHIES] ?: emptySet(),
            unlockedHeroes = (prefs[Keys.UNLOCKED_HEROES] ?: emptySet()) + PlayerRecords.DEFAULT_HEROES,
            unlockedWeapons = (prefs[Keys.UNLOCKED_WEAPONS] ?: emptySet()) + PlayerRecords.DEFAULT_WEAPONS,
            unlockedRelics = (prefs[Keys.UNLOCKED_RELICS] ?: emptySet()) + PlayerRecords.DEFAULT_RELICS,
            heroLevels = decodeHeroLevels(prefs[Keys.HERO_LEVELS] ?: emptySet()),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            difficultyId = prefs[Keys.DIFFICULTY] ?: "normal",
            controlMode = prefs[Keys.CONTROL_MODE] ?: "mobile",
            screenShakeEnabled = prefs[Keys.SCREEN_SHAKE] ?: true,
            showKeyHints = prefs[Keys.SHOW_KEY_HINTS] ?: true,
            joystickFixed = prefs[Keys.JOYSTICK_FIXED] ?: false,
            autoAim = prefs[Keys.AUTO_AIM] ?: true,
            dailyDayKey = prefs[Keys.DAILY_DAY_KEY] ?: 0,
            dailyProgress = com.example.game.DailyAndCodex.decodeIntMap(prefs[Keys.DAILY_PROGRESS]),
            dailyClaimedIds = prefs[Keys.DAILY_CLAIMED_IDS] ?: emptySet(),
            codexKills = com.example.game.DailyAndCodex.decodeIntMap(prefs[Keys.CODEX_KILLS]),
        )
    }

    suspend fun recordRun(wave: Int, kills: Int, maxCombo: Int, silverEarned: Int) {
        context.spudDataStore.edit { prefs ->
            if (wave > (prefs[Keys.BEST_WAVE] ?: 0)) prefs[Keys.BEST_WAVE] = wave
            if (kills > (prefs[Keys.BEST_KILLS] ?: 0)) prefs[Keys.BEST_KILLS] = kills
            if (maxCombo > (prefs[Keys.BEST_COMBO] ?: 0)) prefs[Keys.BEST_COMBO] = maxCombo
            prefs[Keys.SILVER] = (prefs[Keys.SILVER] ?: 0) + silverEarned
        }
    }

    suspend fun incrementCrates(newTotal: Int) {
        context.spudDataStore.edit { prefs ->
            prefs[Keys.CRATES_BROKEN] = maxOf(prefs[Keys.CRATES_BROKEN] ?: 0, newTotal)
        }
    }

    suspend fun unlockTrophy(id: String, rewardSilver: Int) {
        context.spudDataStore.edit { prefs ->
            val current = prefs[Keys.TROPHIES] ?: emptySet()
            if (id !in current) {
                prefs[Keys.TROPHIES] = current + id
                prefs[Keys.SILVER] = (prefs[Keys.SILVER] ?: 0) + rewardSilver
            }
        }
    }

    suspend fun buyMetaUpgrade(id: String, cost: Int): Boolean {
        var bought = false
        context.spudDataStore.edit { prefs ->
            val silver = prefs[Keys.SILVER] ?: 0
            val key = when (id) {
                "hp" -> Keys.META_HP
                "dmg" -> Keys.META_DMG
                "spd" -> Keys.META_SPD
                "gold" -> Keys.META_GOLD
                else -> return@edit
            }
            val lvl = prefs[key] ?: 0
            if (silver >= cost && lvl < 5) {
                prefs[Keys.SILVER] = silver - cost
                prefs[key] = lvl + 1
                bought = true
            }
        }
        return bought
    }

    private suspend fun unlockItem(
        key: Preferences.Key<Set<String>>,
        defaults: Set<String>,
        id: String,
        cost: Int,
    ): Boolean {
        var unlocked = false
        context.spudDataStore.edit { prefs ->
            val current = (prefs[key] ?: emptySet()) + defaults
            val silver = prefs[Keys.SILVER] ?: 0
            if (id !in current && silver >= cost) {
                prefs[Keys.SILVER] = silver - cost
                prefs[key] = current + id
                unlocked = true
            }
        }
        return unlocked
    }

    suspend fun unlockHero(id: String, cost: Int): Boolean =
        unlockItem(Keys.UNLOCKED_HEROES, PlayerRecords.DEFAULT_HEROES, id, cost)

    suspend fun unlockWeapon(id: String, cost: Int): Boolean =
        unlockItem(Keys.UNLOCKED_WEAPONS, PlayerRecords.DEFAULT_WEAPONS, id, cost)

    suspend fun unlockRelic(id: String, cost: Int): Boolean =
        unlockItem(Keys.UNLOCKED_RELICS, PlayerRecords.DEFAULT_RELICS, id, cost)

    suspend fun openLootBox(
        cost: Int,
        unlockHeroId: String? = null,
        unlockWeaponId: String? = null,
        upgradeHeroId: String? = null,
        maxStatLevel: Int = 10,
    ): Boolean {
        var succeeded = false
        context.spudDataStore.edit { prefs ->
            val silver = prefs[Keys.SILVER] ?: 0
            if (silver < cost) return@edit
            when {
                unlockHeroId != null -> {
                    val current = (prefs[Keys.UNLOCKED_HEROES] ?: emptySet()) + PlayerRecords.DEFAULT_HEROES
                    if (unlockHeroId !in current) {
                        prefs[Keys.SILVER] = silver - cost
                        prefs[Keys.UNLOCKED_HEROES] = current + unlockHeroId
                        succeeded = true
                    }
                }
                unlockWeaponId != null -> {
                    val current = (prefs[Keys.UNLOCKED_WEAPONS] ?: emptySet()) + PlayerRecords.DEFAULT_WEAPONS
                    if (unlockWeaponId !in current) {
                        prefs[Keys.SILVER] = silver - cost
                        prefs[Keys.UNLOCKED_WEAPONS] = current + unlockWeaponId
                        succeeded = true
                    }
                }
                upgradeHeroId != null -> {
                    val currentLevels = decodeHeroLevels(prefs[Keys.HERO_LEVELS] ?: emptySet()).toMutableMap()
                    val lvl = currentLevels[upgradeHeroId] ?: 0
                    if (lvl < maxStatLevel) {
                        currentLevels[upgradeHeroId] = lvl + 1
                        prefs[Keys.SILVER] = silver - cost
                        prefs[Keys.HERO_LEVELS] = encodeHeroLevels(currentLevels)
                        succeeded = true
                    }
                }
            }
        }
        return succeeded
    }

    private fun decodeHeroLevels(entries: Set<String>): Map<String, Int> {
        if (entries.isEmpty()) return emptyMap()
        val result = HashMap<String, Int>(entries.size)
        for (raw in entries) {
            val sep = raw.indexOf(':')
            if (sep <= 0 || sep >= raw.lastIndex) continue
            val id = raw.substring(0, sep)
            val lvl = raw.substring(sep + 1).toIntOrNull() ?: continue
            if (lvl > 0) result[id] = lvl
        }
        return result
    }

    private fun encodeHeroLevels(levels: Map<String, Int>): Set<String> =
        levels.entries.filter { it.value > 0 }.map { "${it.key}:${it.value}" }.toSet()

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.spudDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.spudDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setDifficulty(diffId: String) {
        context.spudDataStore.edit { it[Keys.DIFFICULTY] = diffId }
    }

    suspend fun setControlMode(mode: String) {
        context.spudDataStore.edit { it[Keys.CONTROL_MODE] = mode }
    }

    suspend fun setScreenShakeEnabled(enabled: Boolean) {
        context.spudDataStore.edit { it[Keys.SCREEN_SHAKE] = enabled }
    }

    suspend fun setShowKeyHints(enabled: Boolean) {
        context.spudDataStore.edit { it[Keys.SHOW_KEY_HINTS] = enabled }
    }

    suspend fun setJoystickFixed(fixed: Boolean) {
        context.spudDataStore.edit { it[Keys.JOYSTICK_FIXED] = fixed }
    }

    suspend fun setAutoAim(enabled: Boolean) {
        context.spudDataStore.edit { it[Keys.AUTO_AIM] = enabled }
    }

    suspend fun recordRunProgress(
        dayKey: Int,
        kills: Int,
        elites: Int,
        crates: Int,
        synergies: Int,
        maxFloor: Int,
        monsterKills: Map<String, Int>,
    ) {
        context.spudDataStore.edit { prefs ->
            val prevDay = prefs[Keys.DAILY_DAY_KEY] ?: 0
            val progress = if (prevDay == dayKey) {
                com.example.game.DailyAndCodex.decodeIntMap(prefs[Keys.DAILY_PROGRESS]).toMutableMap()
            } else {
                prefs[Keys.DAILY_CLAIMED_IDS] = emptySet()
                mutableMapOf()
            }
            if (kills > 0) progress["kills"] = (progress["kills"] ?: 0) + kills
            if (elites > 0) progress["elites"] = (progress["elites"] ?: 0) + elites
            if (crates > 0) progress["crates"] = (progress["crates"] ?: 0) + crates
            if (synergies > 0) progress["synergies"] = (progress["synergies"] ?: 0) + synergies
            if (maxFloor > 0) progress["max_floor"] = maxOf(progress["max_floor"] ?: 0, maxFloor)

            prefs[Keys.DAILY_DAY_KEY] = dayKey
            prefs[Keys.DAILY_PROGRESS] = com.example.game.DailyAndCodex.encodeIntMap(progress)

            if (monsterKills.isNotEmpty()) {
                val codex = com.example.game.DailyAndCodex.decodeIntMap(prefs[Keys.CODEX_KILLS]).toMutableMap()
                monsterKills.forEach { (id, count) ->
                    if (count > 0) codex[id] = (codex[id] ?: 0) + count
                }
                prefs[Keys.CODEX_KILLS] = com.example.game.DailyAndCodex.encodeIntMap(codex)
            }
        }
    }

    suspend fun claimDailyQuest(dayKey: Int, questId: String, metric: String, target: Int, rewardSilver: Int): Boolean {
        var claimedNow = false
        context.spudDataStore.edit { prefs ->
            if ((prefs[Keys.DAILY_DAY_KEY] ?: 0) != dayKey) return@edit
            val progress = com.example.game.DailyAndCodex.decodeIntMap(prefs[Keys.DAILY_PROGRESS])
            val claimed = prefs[Keys.DAILY_CLAIMED_IDS] ?: emptySet()
            if (questId !in claimed && (progress[metric] ?: 0) >= target) {
                prefs[Keys.DAILY_CLAIMED_IDS] = claimed + questId
                prefs[Keys.SILVER] = (prefs[Keys.SILVER] ?: 0) + rewardSilver
                claimedNow = true
            }
        }
        return claimedNow
    }
}
