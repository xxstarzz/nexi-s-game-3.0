package com.example.game

import kotlin.math.abs

/** Deterministic daily challenge modifiers cycled once per calendar day. */
enum class DailyModifier(
    val id: String,
    val label: String,
    val desc: String,
    val silverBonusMult: Float,
    val accentHex: Long,
) {
    DOUBLE_SPEED(
        id = "double_speed",
        label = "HYPER SPEED",
        desc = "+35% Hero & Mob Speed • +30% Silver",
        silverBonusMult = 1.30f,
        accentHex = 0xFF2CE8F5L,
    ),
    GLASS_CANNON(
        id = "glass_cannon",
        label = "GLASS CANNON",
        desc = "+45% DMG • -25% Max HP • +35% Silver",
        silverBonusMult = 1.35f,
        accentHex = 0xFFFF4D6DL,
    ),
    ELITE_SWARM(
        id = "elite_swarm",
        label = "ELITE SWARM",
        desc = "Heavy Elites • +40% Silver",
        silverBonusMult = 1.40f,
        accentHex = 0xFFFACC15L,
    ),
    TURBO_COOLDOWNS(
        id = "turbo_cd",
        label = "TURBO CAST",
        desc = "-35% Ability/Dash CD • +25% Silver",
        silverBonusMult = 1.25f,
        accentHex = 0xFFA855F7L,
    ),
}

enum class WeaponElement(val label: String, val colorHex: Long) {
    NONE("Kinetic", 0xFF94A3B8L),
    FIRE("Fire", 0xFFFF6B35L),
    FROST("Frost", 0xFF38BDF8L),
    LIGHTNING("Shock", 0xFFFACC15L),
    POISON("Venom", 0xFF84CC16L),
    VOID("Void", 0xFFA855F7L),
}

data class DailyQuestDef(
    val id: String,
    val title: String,
    val metric: String,
    val target: Int,
    val rewardSilver: Int,
)

data class WeaponDamageEntry(
    val key: String,
    val label: String,
    val damage: Float,
    val shareRatio: Float,
    val colorHex: Long,
)

object DailyAndCodex {
    private val questPool = listOf(
        DailyQuestDef("q_kills_60", "Slay 60 monsters", "kills", 60, 45),
        DailyQuestDef("q_kills_150", "Slay 150 monsters", "kills", 150, 75),
        DailyQuestDef("q_elites_3", "Defeat 3 Elites", "elites", 3, 55),
        DailyQuestDef("q_elites_8", "Defeat 8 Elites", "elites", 8, 90),
        DailyQuestDef("q_crates_10", "Smash 10 crates", "crates", 10, 40),
        DailyQuestDef("q_synergy_4", "Trigger 4 Elemental Synergies", "synergies", 4, 65),
        DailyQuestDef("q_floor_2", "Reach Floor 2", "max_floor", 2, 50),
        DailyQuestDef("q_floor_4", "Reach Floor 4", "max_floor", 4, 85),
    )

    fun currentDayKey(): Int = (System.currentTimeMillis() / 86_400_000L).toInt()

    fun dailyModifierForDay(dayKey: Int = currentDayKey()): DailyModifier {
        val idx = abs(dayKey) % DailyModifier.entries.size
        return DailyModifier.entries[idx]
    }

    /** Returns 3 distinct, balanced quests for the given day key. */
    fun dailyQuestsForDay(dayKey: Int = currentDayKey()): List<DailyQuestDef> {
        val base = abs(dayKey * 31 + 7)
        val picks = mutableListOf<DailyQuestDef>()
        val usedMetrics = mutableSetOf<String>()
        var step = 0
        while (picks.size < 3 && step < questPool.size * 2) {
            val candidate = questPool[(base + step * 3) % questPool.size]
            if (candidate.metric !in usedMetrics) {
                picks.add(candidate)
                usedMetrics.add(candidate.metric)
            }
            step++
        }
        return picks
    }

    fun weaponElement(type: WeaponType): WeaponElement = when (type) {
        WeaponType.FIREWAND, WeaponType.WHIP, WeaponType.CANNON, WeaponType.SOLAR_ORB -> WeaponElement.FIRE
        WeaponType.FROST_STAFF, WeaponType.ICE_LANCE -> WeaponElement.FROST
        WeaponType.LIGHTNING, WeaponType.HAMMER, WeaponType.THUNDER_AXE, WeaponType.METEOR_ROD -> WeaponElement.LIGHTNING
        WeaponType.POISON_FLASK -> WeaponElement.POISON
        WeaponType.VOID_TOME, WeaponType.LASER_BEAM, WeaponType.SCYTHE -> WeaponElement.VOID
        else -> WeaponElement.NONE
    }

    fun encodeIntMap(map: Map<String, Int>): String =
        map.entries.filter { it.key.isNotBlank() && it.value > 0 }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }

    fun decodeIntMap(raw: String?): Map<String, Int> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyMap()
        val out = mutableMapOf<String, Int>()
        trimmed.split(',').forEach { token ->
            val parts = token.split(':')
            if (parts.size == 2) {
                val k = parts[0].trim()
                val v = parts[1].toIntOrNull()
                if (k.isNotEmpty() && v != null && v > 0) out[k] = v
            }
        }
        return out
    }
}
