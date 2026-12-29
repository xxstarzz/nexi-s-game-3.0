package com.example

import com.example.audio.NoOpPcmAudioSinkFactory
import com.example.audio.SoundEngine
import com.example.data.PlayerRecords
import com.example.game.DailyAndCodex
import com.example.game.DailyModifier
import com.example.game.GameCatalog
import com.example.game.GameEngine
import com.example.game.GameScreen
import com.example.game.HeroAction
import com.example.game.HeroType
import com.example.game.WeaponElement
import com.example.game.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceSimulationTest {

    private fun makeEngine(): GameEngine {
        val sfx = SoundEngine(NoOpPcmAudioSinkFactory).apply {
            enabled = false
            musicEnabled = false
        }
        return GameEngine(
            soundEngine = sfx,
            onRunEnded = { _, _, _, _ -> },
            onCrateBroken = {},
            onTrophyUnlocked = { _, _ -> },
        )
    }

    @Test
    fun nexiIsFirstFreeStarterHeroAndRosterCountsMatch() {
        assertEquals(HeroType.NEXI, HeroType.entries.first())
        assertEquals(0, HeroType.NEXI.unlockCost)
        assertEquals(setOf("NEXI"), PlayerRecords.DEFAULT_HEROES)
        assertEquals(26, HeroType.entries.size)
        assertEquals(28, WeaponType.entries.size)
        assertEquals(24, GameCatalog.allRelics.size)
        assertTrue(HeroType.SPUD.unlockCost > 0)
    }

    @Test
    fun floorOneSpawnsFiftyAndWaveScalingIsContinuousAcrossFloors() {
        assertEquals(50, GameCatalog.stageSubWaveSpawnCount(floor = 1, subWave = 1))
        val floor1Last = GameCatalog.cumulativeWaveNumber(floor = 1, subWave = 5)
        val floor2First = GameCatalog.cumulativeWaveNumber(floor = 2, subWave = 1)
        assertEquals(floor1Last + 1, floor2First)
        assertTrue(
            GameCatalog.stageSubWaveSpawnCount(floor = 2, subWave = 1) >
                GameCatalog.stageSubWaveSpawnCount(floor = 1, subWave = 5),
        )
    }

    @Test
    fun heroUpgradeLevelsScaleBaseStatsMonotonically() {
        val lv0 = GameCatalog.heroUpgradedStats(HeroType.NEXI, 0)
        val lv3 = GameCatalog.heroUpgradedStats(HeroType.NEXI, 3)
        val lvMax = GameCatalog.heroUpgradedStats(HeroType.NEXI, GameCatalog.MAX_HERO_STAT_LEVEL)
        assertTrue(lv3.maxHp > lv0.maxHp && lvMax.maxHp > lv3.maxHp)
        assertTrue(lv3.dmgMult > lv0.dmgMult && lvMax.dmgMult > lv3.dmgMult)
        assertTrue(lv3.speed > lv0.speed && lvMax.speed > lv3.speed)
        assertTrue(lv3.atkSpd > lv0.atkSpd && lvMax.atkSpd > lv3.atkSpd)
        assertTrue(lvMax.critChance > lv0.critChance)
    }

    @Test
    fun engineStartsWithNexiAndTracksCombatAndAbilityAnimations() {
        val engine = makeEngine()
        engine.startNewRun(HeroType.NEXI)
        assertEquals(GameScreen.PLAYING, engine.screen)
        assertEquals(HeroType.NEXI, engine.hero)
        assertEquals(HeroAction.NONE, engine.heroAction)

        val initialSign = engine.heroSwingSign
        engine.triggerHeroAction(HeroAction.MELEE, 0.5f, 0.8f, 0xFF2CE8F5L)
        assertEquals(HeroAction.MELEE, engine.heroAction)
        assertNotEquals(initialSign, engine.heroSwingSign)

        engine.triggerHeroAction(HeroAction.SHOOT, 1.0f, 0.7f, 0xFFFDE047L)
        assertEquals(HeroAction.SHOOT, engine.heroAction)
        assertEquals(1f, engine.heroRecoilAnim, 0.001f)

        engine.triggerHeroAction(HeroAction.CAST, 1.2f, 0.75f, 0xFF38BDF8L)
        assertEquals(HeroAction.CAST, engine.heroAction)
        assertEquals(1f, engine.heroCastAnim, 0.001f)

        engine.triggerDash()
        assertTrue(engine.dashTimer > 0f)

        engine.slamCd = 0f
        engine.triggerSlam()
        assertEquals(HeroAction.ABILITY, engine.heroAction)
        assertTrue(engine.playerSlamAnim > 0f)
    }

    @Test
    fun dailyQuestsModifiersAndCodexSerializationWorkCleanly() {
        for (day in 20000..20007) {
            val quests = DailyAndCodex.dailyQuestsForDay(day)
            assertEquals(3, quests.size)
            assertEquals(3, quests.map { it.metric }.toSet().size)
            assertTrue(quests.all { it.target > 0 && it.rewardSilver > 0 })
        }

        val mods = (0 until DailyModifier.entries.size).map { DailyAndCodex.dailyModifierForDay(100 + it) }.toSet()
        assertEquals(DailyModifier.entries.size, mods.size)

        assertEquals(WeaponElement.FIRE, DailyAndCodex.weaponElement(WeaponType.FIREWAND))
        assertEquals(WeaponElement.FROST, DailyAndCodex.weaponElement(WeaponType.FROST_STAFF))
        assertEquals(WeaponElement.LIGHTNING, DailyAndCodex.weaponElement(WeaponType.LIGHTNING))
        assertEquals(WeaponElement.POISON, DailyAndCodex.weaponElement(WeaponType.POISON_FLASK))
        assertEquals(WeaponElement.VOID, DailyAndCodex.weaponElement(WeaponType.VOID_TOME))

        val rawMap = mapOf("blob" to 12, "spitter" to 4, "zero" to 0)
        val encoded = DailyAndCodex.encodeIntMap(rawMap)
        assertEquals(mapOf("blob" to 12, "spitter" to 4), DailyAndCodex.decodeIntMap(encoded))

        val engine = makeEngine()
        engine.toggleDailyChallenge()
        assertTrue(engine.hudState.value.dailyChallengeActive)
        engine.startNewRun(HeroType.NEXI)
        assertTrue(engine.hudState.value.dailySilverMult > 1f)
        assertTrue(engine.hudState.value.dailyModifierName != null)

        // Camera mouse-wheel zoom in/out clamping & smooth interpolation
        assertEquals(1.0f, engine.cameraZoom, 0.001f)
        engine.adjustCameraZoom(-1f)
        assertTrue(engine.targetCameraZoom > 1.0f)
        repeat(10) { engine.adjustCameraZoom(-1f) }
        assertEquals(1.85f, engine.targetCameraZoom, 0.001f)
        repeat(20) { engine.adjustCameraZoom(1f) }
        assertEquals(0.55f, engine.targetCameraZoom, 0.001f)
        engine.update(0.05f)
        assertTrue(engine.cameraZoom < 1.0f)
        engine.resetCameraZoom()
        assertEquals(1.0f, engine.targetCameraZoom, 0.001f)
    }
}
