package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GamePrefsRepository
import com.example.data.PlayerRecords
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = GamePrefsRepository(application)
    val soundEngine = SoundEngine()
    private val lootRng = Random(System.currentTimeMillis())

    private val _records = MutableStateFlow(PlayerRecords())
    val records: StateFlow<PlayerRecords> = _records.asStateFlow()

    private val _pendingLootReward = MutableStateFlow<LootBoxReward?>(null)
    val pendingLootReward: StateFlow<LootBoxReward?> = _pendingLootReward.asStateFlow()

    private var isOpeningLootBox = false

    val engine: GameEngine = GameEngine(
        soundEngine = soundEngine,
        onRunEnded = { wave, kills, maxCombo, silverEarned ->
            viewModelScope.launch {
                prefs.recordRun(wave, kills, maxCombo, silverEarned)
            }
        },
        onCrateBroken = { newTotal ->
            viewModelScope.launch {
                prefs.incrementCrates(newTotal)
            }
        },
        onTrophyUnlocked = { id, rewardSilver ->
            viewModelScope.launch {
                prefs.unlockTrophy(id, rewardSilver)
            }
        },
        onProgressSync = { kills, elites, crates, synergies, maxFloor, monsterKills ->
            viewModelScope.launch {
                prefs.recordRunProgress(
                    dayKey = DailyAndCodex.currentDayKey(),
                    kills = kills,
                    elites = elites,
                    crates = crates,
                    synergies = synergies,
                    maxFloor = maxFloor,
                    monsterKills = monsterKills,
                )
            }
        },
    )

    val hudState: StateFlow<HudSnapshot> = engine.hudState

    init {
        viewModelScope.launch {
            prefs.records.collect { rec ->
                _records.value = rec
                engine.applyRecords(rec)
            }
        }
    }

    fun toggleSound() {
        val next = engine.toggleSound()
        viewModelScope.launch { prefs.setSoundEnabled(next) }
    }

    fun toggleMusic() {
        val next = engine.toggleMusic()
        viewModelScope.launch { prefs.setMusicEnabled(next) }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        engine.selectDifficulty(difficulty)
        viewModelScope.launch { prefs.setDifficulty(difficulty.id) }
    }

    fun buyMetaUpgrade(id: String) {
        val def = GameCatalog.metaUpgrades.firstOrNull { it.id == id } ?: return
        val rec = _records.value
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

        viewModelScope.launch {
            val bought = prefs.buyMetaUpgrade(id, cost)
            if (bought) {
                soundEngine.play(SoundEngine.Sfx.BUY, 0.65f)
                engine.showToast("${def.name} Lv ${level + 1}!")
            }
        }
    }

    fun currentLootBoxCost(rec: PlayerRecords = _records.value): Int {
        val allHeroesUnlocked = HeroType.entries.all { it.name in rec.unlockedHeroes }
        return if (allHeroesUnlocked) GameCatalog.UPGRADE_LOOT_BOX_COST else GameCatalog.LOOT_BOX_COST
    }

    fun openLootBox() {
        if (isOpeningLootBox) return
        val rec = _records.value
        val lockedHeroes = HeroType.entries.filter { it.name !in rec.unlockedHeroes }
        val lockedWeapons = WeaponType.entries.filter { it.name !in rec.unlockedWeapons }
        val upgradeableHeroes = HeroType.entries.filter {
            it.name in rec.unlockedHeroes && rec.heroUpgradeLevel(it.name) < GameCatalog.MAX_HERO_STAT_LEVEL
        }

        val cost = currentLootBoxCost(rec)
        if (rec.silver < cost) return

        // Decide the reward pool:
        // - While champions remain locked: roll a random champion (55%) or weapon (45%).
        // - Once all champions are unlocked: upgrade a random champion's base stats
        //   (with a 25% chance for any remaining locked weapon so nothing stays unobtainable).
        val reward: LootBoxReward = when {
            lockedHeroes.isNotEmpty() -> {
                val rollHero = lockedWeapons.isEmpty() || lootRng.nextFloat() < 0.55f
                if (rollHero) {
                    LootBoxReward.HeroUnlock(lockedHeroes.random(lootRng))
                } else {
                    LootBoxReward.WeaponUnlock(lockedWeapons.random(lootRng))
                }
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

        isOpeningLootBox = true
        viewModelScope.launch {
            try {
                val ok = when (reward) {
                    is LootBoxReward.HeroUnlock -> prefs.openLootBox(
                        cost = cost,
                        unlockHeroId = reward.hero.name,
                    )
                    is LootBoxReward.WeaponUnlock -> prefs.openLootBox(
                        cost = cost,
                        unlockWeaponId = reward.weapon.name,
                    )
                    is LootBoxReward.HeroUpgrade -> prefs.openLootBox(
                        cost = cost,
                        upgradeHeroId = reward.hero.name,
                        maxStatLevel = GameCatalog.MAX_HERO_STAT_LEVEL,
                    )
                }
                if (ok) {
                    soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
                    _pendingLootReward.value = reward
                }
            } finally {
                isOpeningLootBox = false
            }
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
        val rec = _records.value
        if (relic.id in rec.unlockedRelics || rec.silver < relic.unlockCost) return
        viewModelScope.launch {
            if (prefs.unlockRelic(relic.id, relic.unlockCost)) {
                soundEngine.play(SoundEngine.Sfx.BUY, 0.68f)
                engine.showToast("UNLOCKED ${relic.name.uppercase()}!")
            }
        }
    }

    fun setControlMode(mode: String) {
        engine.controlMode = mode
        engine.pushHudSnapshot()
        viewModelScope.launch { prefs.setControlMode(mode) }
    }

    fun setScreenShakeEnabled(enabled: Boolean) {
        engine.screenShakeEnabled = enabled
        engine.pushHudSnapshot()
        viewModelScope.launch { prefs.setScreenShakeEnabled(enabled) }
    }

    fun setShowKeyHints(enabled: Boolean) {
        engine.showKeyHints = enabled
        engine.pushHudSnapshot()
        viewModelScope.launch { prefs.setShowKeyHints(enabled) }
    }

    fun setJoystickFixed(fixed: Boolean) {
        engine.joystickFixed = fixed
        engine.pushHudSnapshot()
        viewModelScope.launch { prefs.setJoystickFixed(fixed) }
    }

    fun setAutoAim(enabled: Boolean) {
        engine.autoAim = enabled
        engine.pushHudSnapshot()
        viewModelScope.launch { prefs.setAutoAim(enabled) }
    }

    fun toggleDailyChallenge() {
        engine.toggleDailyChallenge()
    }

    fun claimDailyQuest(quest: DailyQuestDef) {
        val dayKey = DailyAndCodex.currentDayKey()
        viewModelScope.launch {
            if (prefs.claimDailyQuest(dayKey, quest.id, quest.metric, quest.target, quest.rewardSilver)) {
                soundEngine.play(SoundEngine.Sfx.SHRINE, 0.72f)
                engine.showToast("+${quest.rewardSilver} SILVER CLAIMED!")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
