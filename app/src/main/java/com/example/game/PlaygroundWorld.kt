package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class RoomWall(val x: Float, val z: Float, val w: Float, val d: Float)

data class BiomePad(
    val name: String,
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val floorHex: Long,
    val borderHex: Long,
    val perkDesc: String,
)

data class RoomCenter(val x: Float, val z: Float)
data class JumpPad(val x: Float, val z: Float)
data class Teleporter(
    val fromX: Float,
    val fromZ: Float,
    val toX: Float,
    val toZ: Float,
    val colorHex: Long,
)

data class FloorTheme(
    val index: Int,
    val name: String,
    val subtitle: String,
    val skyTopHex: Long,
    val skyMidHex: Long,
    val skyBotHex: Long,
    val floorBaseHex: Long,
    val floorTileHex: Long,
    val roadFillHex: Long,
    val roadEdgeHex: Long,
    val wallTopHiHex: Long,
    val wallTopLoHex: Long,
    val wallFrontHiHex: Long,
    val wallFrontLoHex: Long,
    val wallTrimHex: Long,
    val accentHex: Long,
    val moteHex: Long,
)

data class CenterPortal(
    val x: Float = 0f,
    val z: Float = 0f,
    val radius: Float = 3.25f,
    var open: Boolean = false,
    var charge: Float = 0f,
)

private data class BiomeTheme(
    val name: String,
    val floorHex: Long,
    val borderHex: Long,
    val perkDesc: String,
)

/**
 * Randomly generated multi-biome Tower world where every floor transforms into a distinct
 * visual theme AND generates a fresh room/wall/pillar/biome/pad/teleporter layout.
 * The Center Spawn Portal at (0, 0) is the sole exit to advance to the next stage.
 */
object PlaygroundWorld {
    const val BASE_HALF = 88f
    const val UNIT = 26f // Render scale: 1 world unit -> 26 canvas px
    const val WAVES_PER_STAGE = 5
    const val MOB_DAMAGE_STEP_PER_FLOOR = 0.20f

    private const val CENTER_CLEAR_RADIUS = 19f

    /** Each new floor increases enemy damage by 20% relative to the base. */
    fun mobDamageTier(floor: Int): Int = (floor - 1).coerceAtLeast(0)

    /** Floor 1 = x1.0, floor 2 = x1.2, then +0.2 for each floor. */
    fun mobDamageTierMultiplier(floor: Int): Float = 1f + mobDamageTier(floor) * MOB_DAMAGE_STEP_PER_FLOOR

    /** 12 distinct visual & atmospheric themes — every floor gets a different look from the previous floor. */
    val floorThemes: List<FloorTheme> = listOf(
        FloorTheme(
            index = 0,
            name = "Sunstone Courtyard",
            subtitle = "Golden Citadel Entry",
            skyTopHex = 0xFF0D142B,
            skyMidHex = 0xFF1A254B,
            skyBotHex = 0xFF0E152E,
            floorBaseHex = 0xFF1E2744,
            floorTileHex = 0xFF283459,
            roadFillHex = 0xFF38BDF8,
            roadEdgeHex = 0xFF7DD3FC,
            wallTopHiHex = 0xFF6B7EC2,
            wallTopLoHex = 0xFF42518C,
            wallFrontHiHex = 0xFF3B487B,
            wallFrontLoHex = 0xFF1E2647,
            wallTrimHex = 0xFFE9C46A,
            accentHex = 0xFF38BDF8,
            moteHex = 0xFFFEF08A,
        ),
        FloorTheme(
            index = 1,
            name = "Obsidian Forge",
            subtitle = "Molten Basalt Halls",
            skyTopHex = 0xFF1C090A,
            skyMidHex = 0xFF341112,
            skyBotHex = 0xFF190809,
            floorBaseHex = 0xFF2B1618,
            floorTileHex = 0xFF3B1E20,
            roadFillHex = 0xFFFF6B35,
            roadEdgeHex = 0xFFFDBA74,
            wallTopHiHex = 0xFF7C3A2D,
            wallTopLoHex = 0xFF4A1F18,
            wallFrontHiHex = 0xFF4D231E,
            wallFrontLoHex = 0xFF26100E,
            wallTrimHex = 0xFFFF7A38,
            accentHex = 0xFFFF6B35,
            moteHex = 0xFFFB923C,
        ),
        FloorTheme(
            index = 2,
            name = "Glacial Spire",
            subtitle = "Frozen Aurora Keep",
            skyTopHex = 0xFF071929,
            skyMidHex = 0xFF10324D,
            skyBotHex = 0xFF091E30,
            floorBaseHex = 0xFF132D42,
            floorTileHex = 0xFF1B3F5C,
            roadFillHex = 0xFF67E8F9,
            roadEdgeHex = 0xFFBAE6FD,
            wallTopHiHex = 0xFF7DD3FC,
            wallTopLoHex = 0xFF2B6F99,
            wallFrontHiHex = 0xFF2B6085,
            wallFrontLoHex = 0xFF12324A,
            wallTrimHex = 0xFFE0F2FE,
            accentHex = 0xFF38BDF8,
            moteHex = 0xFFBAE6FD,
        ),
        FloorTheme(
            index = 3,
            name = "Emerald Canopy",
            subtitle = "Overgrown Jade Ruins",
            skyTopHex = 0xFF071C15,
            skyMidHex = 0xFF103628,
            skyBotHex = 0xFF081F17,
            floorBaseHex = 0xFF143024,
            floorTileHex = 0xFF1C4231,
            roadFillHex = 0xFF34D399,
            roadEdgeHex = 0xFF86EFAC,
            wallTopHiHex = 0xFF4F9A74,
            wallTopLoHex = 0xFF265A42,
            wallFrontHiHex = 0xFF26543E,
            wallFrontLoHex = 0xFF112C20,
            wallTrimHex = 0xFFA3E635,
            accentHex = 0xFF2ED573,
            moteHex = 0xFFBBF7D0,
        ),
        FloorTheme(
            index = 4,
            name = "Crimson Bastion",
            subtitle = "Iron Warlord Sanctum",
            skyTopHex = 0xFF210712,
            skyMidHex = 0xFF3D0E21,
            skyBotHex = 0xFF1A070F,
            floorBaseHex = 0xFF2E121E,
            floorTileHex = 0xFF401A2A,
            roadFillHex = 0xFFF43F5E,
            roadEdgeHex = 0xFFFDA4AF,
            wallTopHiHex = 0xFF9F3853,
            wallTopLoHex = 0xFF5A1C2E,
            wallFrontHiHex = 0xFF591D30,
            wallFrontLoHex = 0xFF290C16,
            wallTrimHex = 0xFFFACC15,
            accentHex = 0xFFFF4D6D,
            moteHex = 0xFFFDA4AF,
        ),
        FloorTheme(
            index = 5,
            name = "Neon Synth Vault",
            subtitle = "Cyber Grid Sector",
            skyTopHex = 0xFF120829,
            skyMidHex = 0xFF23104C,
            skyBotHex = 0xFF100724,
            floorBaseHex = 0xFF1F123D,
            floorTileHex = 0xFF2C1954,
            roadFillHex = 0xFFE879F9,
            roadEdgeHex = 0xFF22D3EE,
            wallTopHiHex = 0xFF9356E8,
            wallTopLoHex = 0xFF512894,
            wallFrontHiHex = 0xFF4D288C,
            wallFrontLoHex = 0xFF221045,
            wallTrimHex = 0xFF22D3EE,
            accentHex = 0xFFC084FC,
            moteHex = 0xFFF0ABFC,
        ),
        FloorTheme(
            index = 6,
            name = "Amber Desert Tomb",
            subtitle = "Sun-Baked Pyramid",
            skyTopHex = 0xFF211608,
            skyMidHex = 0xFF3E2A10,
            skyBotHex = 0xFF1C1307,
            floorBaseHex = 0xFF3A2914,
            floorTileHex = 0xFF4C361A,
            roadFillHex = 0xFFFBBF24,
            roadEdgeHex = 0xFFFEF08A,
            wallTopHiHex = 0xFFC79548,
            wallTopLoHex = 0xFF7D5821,
            wallFrontHiHex = 0xFF7A5622,
            wallFrontLoHex = 0xFF3E290F,
            wallTrimHex = 0xFFFDE047,
            accentHex = 0xFFFBBF24,
            moteHex = 0xFFFEF08A,
        ),
        FloorTheme(
            index = 7,
            name = "Amethyst Geode",
            subtitle = "Luminous Crystal Depths",
            skyTopHex = 0xFF160B26,
            skyMidHex = 0xFF2B1648,
            skyBotHex = 0xFF130921,
            floorBaseHex = 0xFF25153B,
            floorTileHex = 0xFF341E52,
            roadFillHex = 0xFFA855F7,
            roadEdgeHex = 0xFFD8B4FE,
            wallTopHiHex = 0xFFAB6AF2,
            wallTopLoHex = 0xFF5D2D96,
            wallFrontHiHex = 0xFF56298A,
            wallFrontLoHex = 0xFF261242,
            wallTrimHex = 0xFFF472B6,
            accentHex = 0xFFA855F7,
            moteHex = 0xFFE9D5FF,
        ),
        FloorTheme(
            index = 8,
            name = "Venom Bio-Lab",
            subtitle = "Acidic Reactor Wing",
            skyTopHex = 0xFF0C1A0B,
            skyMidHex = 0xFF183316,
            skyBotHex = 0xFF0A1709,
            floorBaseHex = 0xFF1A2B19,
            floorTileHex = 0xFF253D23,
            roadFillHex = 0xFF84CC16,
            roadEdgeHex = 0xFFBEF264,
            wallTopHiHex = 0xFF6B9943,
            wallTopLoHex = 0xFF385720,
            wallFrontHiHex = 0xFF35521F,
            wallFrontLoHex = 0xFF19290E,
            wallTrimHex = 0xFFA3E635,
            accentHex = 0xFF84CC16,
            moteHex = 0xFFD9F99D,
        ),
        FloorTheme(
            index = 9,
            name = "Astral Star Hall",
            subtitle = "Celestial Observatory",
            skyTopHex = 0xFF05081A,
            skyMidHex = 0xFF0E1842,
            skyBotHex = 0xFF060A1E,
            floorBaseHex = 0xFF10193B,
            floorTileHex = 0xFF192659,
            roadFillHex = 0xFF60A5FA,
            roadEdgeHex = 0xFFFDE047,
            wallTopHiHex = 0xFF6383D6,
            wallTopLoHex = 0xFF2B3E80,
            wallFrontHiHex = 0xFF293B78,
            wallFrontLoHex = 0xFF111B3D,
            wallTrimHex = 0xFFFDE047,
            accentHex = 0xFF60A5FA,
            moteHex = 0xFFFEF08A,
        ),
        FloorTheme(
            index = 10,
            name = "Sakura Dusk Roof",
            subtitle = "Blossom Temple Terrace",
            skyTopHex = 0xFF1E0E24,
            skyMidHex = 0xFF3A1A3D,
            skyBotHex = 0xFF1A0C20,
            floorBaseHex = 0xFF2D1833,
            floorTileHex = 0xFF3E2245,
            roadFillHex = 0xFFF472B6,
            roadEdgeHex = 0xFFFBCFE8,
            wallTopHiHex = 0xFFC96A9B,
            wallTopLoHex = 0xFF753156,
            wallFrontHiHex = 0xFF702E52,
            wallFrontLoHex = 0xFF361428,
            wallTrimHex = 0xFFFBCFE8,
            accentHex = 0xFFF472B6,
            moteHex = 0xFFFCE7F3,
        ),
        FloorTheme(
            index = 11,
            name = "Solar Sanctum",
            subtitle = "Radiant Crown Summit",
            skyTopHex = 0xFF1D150A,
            skyMidHex = 0xFF382814,
            skyBotHex = 0xFF171108,
            floorBaseHex = 0xFF33291E,
            floorTileHex = 0xFF453728,
            roadFillHex = 0xFFFDE047,
            roadEdgeHex = 0xFFFFFBEB,
            wallTopHiHex = 0xFFD9B675,
            wallTopLoHex = 0xFF8C6B35,
            wallFrontHiHex = 0xFF856532,
            wallFrontLoHex = 0xFF423117,
            wallTrimHex = 0xFFFFFBEB,
            accentHex = 0xFFFDE047,
            moteHex = 0xFFFFFBEB,
        ),
    )

    fun floorTheme(floor: Int): FloorTheme {
        val idx = (floor - 1).coerceAtLeast(0) % floorThemes.size
        return floorThemes[idx]
    }

    private val biomeThemes = listOf(
        BiomeTheme("Lava Foundry", 0xFF4B1D1D, 0xFFFF6B35, "+14% DMG • Burns Foes"),
        BiomeTheme("Frost Garden", 0xFF163349, 0xFF38BDF8, "Chills Foes -26% SPD"),
        BiomeTheme("Neon Arcade", 0xFF2E1A47, 0xFFC084FC, "+14% ATK SPD • -10% CD"),
        BiomeTheme("Mossy Ruins", 0xFF16382B, 0xFF2ED573, "+1.2 HP/s Regen"),
        BiomeTheme("Crystal Cavern", 0xFF241C42, 0xFFEB59D9, "+12% Crit Chance"),
        BiomeTheme("Desert Oasis", 0xFF5C4526, 0xFFFAC740, "+20% Gold & XP"),
        BiomeTheme("North Citadel", 0xFF2E364D, 0xFFFAD152, "+12% Armor & +15% KB"),
        BiomeTheme("Ember Vault", 0xFF332921, 0xFFF59438, "+12% Speed & +12% Magnet"),
        BiomeTheme("Void Rift", 0xFF1B1033, 0xFFA855F7, "+16% DMG • +8% Crit"),
        BiomeTheme("Solar Dunes", 0xFF543310, 0xFFFBBF24, "+25% Gold • +10% Speed"),
        BiomeTheme("Emerald Sanctum", 0xFF0E3A2F, 0xFF34D399, "+1.8 HP/s Regen • +8% Armor"),
        BiomeTheme("Starlight Spire", 0xFF11264D, 0xFF60A5FA, "+25% XP • -12% CDs"),
    )

    // Active randomly generated floor layout (replaced each time a new floor begins)
    @Volatile
    var arenaHalf: Float = BASE_HALF
        private set

    @Volatile
    var layoutName: String = "Courtyard Sanctum"
        private set

    @Volatile
    var roomWalls: List<RoomWall> = emptyList()
        private set

    @Volatile
    var biomePads: List<BiomePad> = emptyList()
        private set

    @Volatile
    var roomCenters: List<RoomCenter> = emptyList()
        private set

    @Volatile
    var jumpPads: List<JumpPad> = emptyList()
        private set

    @Volatile
    var teleporters: List<Teleporter> = emptyList()
        private set

    private var lastArchetype: Int = -1

    init {
        generateFloorLayout(1, Random(42L))
    }

    fun currentArenaHalf(): Float = arenaHalf

    /**
     * Generates a fresh, connected, playable random layout for the given floor:
     * - Varied arena bounds around ±76..±92
     * - One of 5 randomized structural archetypes (courtyard, pillar hall, crossroads, spiral bastion, twin wings)
     * - Clear spawn sanctuary around (0, 0) for the Center Spawn Portal
     * - Random non-overlapping biome zones (all unlocked from wave 1)
     * - Random jump pads and 2 linked teleporter pairs
     */
    fun generateFloorLayout(floor: Int, rng: Random) {
        val half = 78f + rng.nextInt(4) * 4f // 78, 82, 86, or 90
        arenaHalf = half

        val archetypePool = (0 until 5).filter { it != lastArchetype }
        val archetype = archetypePool[rng.nextInt(archetypePool.size)]
        lastArchetype = archetype

        val walls = ArrayList<RoomWall>(32)

        fun tryAddWall(wx: Float, wz: Float, ww: Float, wd: Float, allowCloseToOthers: Boolean = false): Boolean {
            if (ww < 1.2f || wd < 1.2f) return false
            val margin = 5.5f
            if (abs(wx) + ww * 0.5f > half - margin || abs(wz) + wd * 0.5f > half - margin) return false
            // Always keep the Center Spawn Portal & hero landing zone completely open
            if (hitsBox(0f, 0f, CENTER_CLEAR_RADIUS, wx, wz, ww, wd)) return false
            if (hitsBox(0f, 5.4f, 11f, wx, wz, ww, wd)) return false
            if (!allowCloseToOthers) {
                val pad = 4.6f
                for (i in 0 until walls.size) {
                    val o = walls[i]
                    if (abs(wx - o.x) < (ww + o.w) * 0.5f + pad &&
                        abs(wz - o.z) < (wd + o.d) * 0.5f + pad
                    ) return false
                }
            }
            walls.add(RoomWall(wx, wz, ww, wd))
            return true
        }

        when (archetype) {
            0 -> {
                layoutName = "Courtyard Sanctum"
                val inner = 22f + rng.nextFloat() * 7f
                val gap = 10f + rng.nextFloat() * 5f
                val segLen = 14f + rng.nextFloat() * 10f
                val thick = 1.9f
                // Inner broken courtyard with wide N/S/E/W gateways
                for (sx in listOf(-1f, 1f)) {
                    for (sz in listOf(-1f, 1f)) {
                        if (rng.nextFloat() < 0.85f) {
                            tryAddWall(sx * (gap + segLen * 0.5f), sz * inner, segLen, thick, allowCloseToOthers = true)
                        }
                        if (rng.nextFloat() < 0.85f) {
                            tryAddWall(sx * inner, sz * (gap + segLen * 0.5f), thick, segLen, allowCloseToOthers = true)
                        }
                    }
                }
                // Outer flanking wings with random gaps & lengths
                val outerDist = inner + 22f + rng.nextFloat() * 10f
                for (sign in listOf(-1f, 1f)) {
                    val len = 18f + rng.nextFloat() * 14f
                    val shift = (rng.nextFloat() * 2f - 1f) * 8f
                    tryAddWall(sign * outerDist, -26f + shift, thick, len)
                    tryAddWall(sign * outerDist, 26f - shift, thick, len)
                    tryAddWall(-26f + shift, sign * outerDist, len, thick)
                    tryAddWall(26f - shift, sign * outerDist, len, thick)
                }
            }

            1 -> {
                layoutName = "Pillar Hall"
                val step = 18f + rng.nextFloat() * 5f
                val pSize = 3.2f + rng.nextFloat() * 2.2f
                val gridBound = ((half - 14f) / step).toInt().coerceIn(2, 4)
                val skipChance = 0.25f + rng.nextFloat() * 0.20f
                for (gx in -gridBound..gridBound) {
                    for (gz in -gridBound..gridBound) {
                        if (gx == 0 && gz == 0) continue
                        if (rng.nextFloat() < skipChance) continue
                        val jx = (rng.nextFloat() * 2f - 1f) * 2.8f
                        val jz = (rng.nextFloat() * 2f - 1f) * 2.8f
                        val px = gx * step + jx
                        val pz = gz * step + jz
                        val wide = rng.nextFloat() < 0.28f
                        val w = if (wide) pSize * (2.0f + rng.nextFloat() * 1.6f) else pSize
                        val d = if (!wide && rng.nextFloat() < 0.35f) pSize * (2.0f + rng.nextFloat() * 1.6f) else pSize
                        tryAddWall(px, pz, w, d)
                    }
                }
            }

            2 -> {
                layoutName = "Split Crossroads"
                val thick = 2.0f
                val rotFlip = rng.nextBoolean()
                // Asymmetric L-shaped room dividers across all 4 quadrants
                for (qx in listOf(-1f, 1f)) {
                    for (qz in listOf(-1f, 1f)) {
                        val cx = qx * (30f + rng.nextFloat() * 18f)
                        val cz = qz * (30f + rng.nextFloat() * 18f)
                        val hLen = 16f + rng.nextFloat() * 16f
                        val vLen = 14f + rng.nextFloat() * 16f
                        val offsetSign = if (rotFlip) qx else -qx
                        tryAddWall(cx, cz - qz * (vLen * 0.45f), hLen, thick, allowCloseToOthers = true)
                        tryAddWall(cx + offsetSign * (hLen * 0.45f), cz, thick, vLen, allowCloseToOthers = true)
                    }
                }
                // Extra diagonal-ish stepped cover blocks
                repeat(10) {
                    val a = rng.nextFloat() * 2f * PI.toFloat()
                    val dist = 24f + rng.nextFloat() * (half - 34f)
                    val horiz = rng.nextBoolean()
                    val w = if (horiz) 7f + rng.nextFloat() * 10f else 2.2f
                    val d = if (horiz) 2.2f else 7f + rng.nextFloat() * 10f
                    tryAddWall(cos(a) * dist, sin(a) * dist, w, d)
                }
            }

            3 -> {
                layoutName = "Spiral Bastion"
                val thick = 2.0f
                // Two staggered broken rings around the central hub
                val rings = listOf(26f + rng.nextFloat() * 4f, 48f + rng.nextFloat() * 8f)
                for ((ri, radius) in rings.withIndex()) {
                    val segments = 8
                    val phase = rng.nextFloat() * 0.8f + ri * 0.42f
                    for (k in 0 until segments) {
                        if (rng.nextFloat() < 0.22f) continue // Wide random archway
                        val a = phase + k * (2f * PI.toFloat() / segments)
                        val sx = cos(a) * radius
                        val sz = sin(a) * radius
                        val horiz = abs(sin(a)) >= abs(cos(a))
                        val len = 12f + rng.nextFloat() * 10f
                        val w = if (horiz) len else thick
                        val d = if (horiz) thick else len
                        tryAddWall(sx, sz, w, d)
                    }
                }
            }

            else -> {
                layoutName = "Twin Bastions"
                val vertical = rng.nextBoolean()
                val thick = 2.2f
                val offsets = listOf(-(26f + rng.nextFloat() * 8f), 26f + rng.nextFloat() * 8f)
                for (off in offsets) {
                    val count = 3
                    val span = (half * 2f - 28f) / count
                    for (i in 0 until count) {
                        val center = -(half - 14f) + span * (i + 0.5f)
                        val len = span * (0.48f + rng.nextFloat() * 0.22f)
                        val jitter = (rng.nextFloat() * 2f - 1f) * 3.5f
                        if (vertical) {
                            tryAddWall(off + jitter, center, thick, len)
                        } else {
                            tryAddWall(center, off + jitter, len, thick)
                        }
                    }
                }
                // Scatter tactical bunker pillars in the open lanes
                repeat(12) {
                    val rx = (rng.nextFloat() * 2f - 1f) * (half - 14f)
                    val rz = (rng.nextFloat() * 2f - 1f) * (half - 14f)
                    val w = 3.2f + rng.nextFloat() * 5.0f
                    val d = 3.2f + rng.nextFloat() * 5.0f
                    tryAddWall(rx, rz, w, d)
                }
            }
        }

        // Sprinkle a few random monolith pillars for extra silhouette variety
        val extraCount = 4 + rng.nextInt(5)
        repeat(extraCount * 3) {
            if (walls.size >= 38) return@repeat
            val rx = (rng.nextFloat() * 2f - 1f) * (half - 14f)
            val rz = (rng.nextFloat() * 2f - 1f) * (half - 14f)
            val sz = 2.6f + rng.nextFloat() * 2.4f
            tryAddWall(rx, rz, sz, sz)
        }
        roomWalls = walls

        // Generate 4–6 randomized, non-overlapping Biome Pads across the arena (all open immediately!)
        val shuffledBiomes = biomeThemes.shuffled(rng)
        val padCount = 4 + rng.nextInt(3)
        val pads = ArrayList<BiomePad>(padCount)
        val slotCandidates = listOf(
            -46f to -46f,
            46f to -46f,
            -46f to 46f,
            46f to 46f,
            -48f to 0f,
            48f to 0f,
            0f to -48f,
            0f to 48f,
        ).shuffled(rng)

        for (i in 0 until padCount.coerceAtMost(slotCandidates.size)) {
            val (baseX, baseZ) = slotCandidates[i]
            val theme = shuffledBiomes[i % shuffledBiomes.size]
            val scale = (half / BASE_HALF).coerceIn(0.84f, 1.05f)
            val jx = (rng.nextFloat() * 2f - 1f) * 7f
            val jz = (rng.nextFloat() * 2f - 1f) * 7f
            val pw = (32f + rng.nextFloat() * 14f) * scale
            val pd = (32f + rng.nextFloat() * 14f) * scale
            val px = (baseX * scale + jx).coerceIn(-half + pw * 0.5f + 4f, half - pw * 0.5f - 4f)
            val pz = (baseZ * scale + jz).coerceIn(-half + pd * 0.5f + 4f, half - pd * 0.5f - 4f)
            // Keep central spawn hub clean so floor theme shines around the Center Portal
            val clearOfCenter = abs(px) > pw * 0.5f + 8f || abs(pz) > pd * 0.5f + 8f
            val overlapsPad = pads.any { other ->
                abs(px - other.x) < (pw + other.w) * 0.5f + 4f &&
                    abs(pz - other.z) < (pd + other.d) * 0.5f + 4f
            }
            if (clearOfCenter && !overlapsPad) {
                pads.add(
                    BiomePad(
                        name = theme.name,
                        x = px,
                        z = pz,
                        w = pw,
                        d = pd,
                        floorHex = theme.floorHex,
                        borderHex = theme.borderHex,
                        perkDesc = theme.perkDesc,
                    )
                )
            }
        }
        biomePads = pads

        // Build room centers from placed biomes + fallback cardinal spots for crates/shrines
        val centers = ArrayList<RoomCenter>()
        pads.forEach { centers.add(RoomCenter(it.x, it.z)) }
        if (centers.size < 4) {
            val d = half * 0.54f
            centers.add(RoomCenter(-d, -d))
            centers.add(RoomCenter(d, -d))
            centers.add(RoomCenter(-d, d))
            centers.add(RoomCenter(d, d))
        }
        roomCenters = centers

        // Helper to pick an open point clear of walls, portal, and existing pads/teleporters
        val placedJumpPads = ArrayList<JumpPad>(10)
        val placedTeleporters = ArrayList<Teleporter>(4)

        fun pickOpenSpot(minCenterDist: Float, maxDist: Float, clearance: Float): Pair<Float, Float>? {
            repeat(40) {
                val a = rng.nextFloat() * 2f * PI.toFloat()
                val d = minCenterDist + rng.nextFloat() * (maxDist - minCenterDist)
                val sx = (cos(a) * d).coerceIn(-half + 8f, half - 8f)
                val sz = (sin(a) * d).coerceIn(-half + 8f, half - 8f)
                if (hypot(sx, sz) < minCenterDist) return@repeat
                if (hitsWall(sx, sz, clearance)) return@repeat
                if (placedJumpPads.any { hypot(sx - it.x, sz - it.z) < 11f }) return@repeat
                if (placedTeleporters.any { hypot(sx - it.fromX, sz - it.fromZ) < 13f }) return@repeat
                return sx to sz
            }
            return null
        }

        // Scatter 8–10 Jump Pads
        val jumpCount = 8 + rng.nextInt(3)
        repeat(jumpCount) {
            val spot = pickOpenSpot(minCenterDist = 15f, maxDist = half - 10f, clearance = 3.2f)
            if (spot != null) placedJumpPads.add(JumpPad(spot.first, spot.second))
        }
        jumpPads = placedJumpPads

        // Place 2 linked Teleporter pairs (4 total pads) bridging distant parts of the floor
        val tpColors = listOf(
            0xFFF259E6L to 0xFF40EBE0L,
            0xFFFACC15L to 0xFF34D399L,
        )
        for ((colA, colB) in tpColors) {
            val pA = pickOpenSpot(minCenterDist = 28f, maxDist = half - 12f, clearance = 3.8f) ?: continue
            // Try placing partner near opposite side first, fall back to any far open spot
            var pB: Pair<Float, Float>? = null
            repeat(24) {
                val candX = (-pA.first + (rng.nextFloat() * 2f - 1f) * 18f).coerceIn(-half + 10f, half - 10f)
                val candZ = (-pA.second + (rng.nextFloat() * 2f - 1f) * 18f).coerceIn(-half + 10f, half - 10f)
                if (hypot(candX, candZ) >= 24f &&
                    hypot(candX - pA.first, candZ - pA.second) >= 40f &&
                    !hitsWall(candX, candZ, 3.8f) &&
                    placedJumpPads.none { hypot(candX - it.x, candZ - it.z) < 9f } &&
                    placedTeleporters.none { hypot(candX - it.fromX, candZ - it.fromZ) < 13f }
                ) {
                    pB = candX to candZ
                    return@repeat
                }
            }
            val partner = pB ?: pickOpenSpot(minCenterDist = 28f, maxDist = half - 12f, clearance = 3.8f)
            if (partner != null) {
                placedTeleporters.add(Teleporter(pA.first, pA.second, partner.first, partner.second, colA))
                placedTeleporters.add(Teleporter(partner.first, partner.second, pA.first, pA.second, colB))
            }
        }
        teleporters = placedTeleporters
    }

    fun currentBiomePad(x: Float, z: Float): BiomePad? {
        for (b in biomePads) {
            if (abs(x - b.x) < b.w / 2f && abs(z - b.z) < b.d / 2f) return b
        }
        return null
    }

    fun currentBiomeName(x: Float, z: Float): String {
        currentBiomePad(x, z)?.let { return it.name }
        return when {
            z < -18f -> "North Hall"
            z > 18f -> "South Plaza"
            else -> "Center Courtyard"
        }
    }

    fun currentBiomePerk(x: Float, z: Float): String =
        currentBiomePad(x, z)?.perkDesc ?: layoutName

    private fun hitsBox(x: Float, z: Float, r: Float, bx: Float, bz: Float, bw: Float, bd: Float): Boolean {
        val hw = bw * 0.5f
        val hd = bd * 0.5f
        val cx = x.coerceIn(bx - hw, bx + hw)
        val cz = z.coerceIn(bz - hd, bz + hd)
        val dx = x - cx
        val dz = z - cz
        return dx * dx + dz * dz < r * r
    }

    /** Allocation-free out-parameter holder for hot collision loops. */
    class Vec2Out(var x: Float = 0f, var z: Float = 0f)

    private fun pushOutOfBoxInPlace(
        out: Vec2Out,
        r: Float,
        bx: Float,
        bz: Float,
        bw: Float,
        bd: Float,
    ) {
        val nx = out.x
        val nz = out.z
        val hw = bw * 0.5f
        val hd = bd * 0.5f
        val cx = nx.coerceIn(bx - hw, bx + hw)
        val cz = nz.coerceIn(bz - hd, bz + hd)
        val dx = nx - cx
        val dz = nz - cz
        val dSq = dx * dx + dz * dz
        if (dSq >= r * r) return
        val d = sqrt(dSq)
        if (d > 0.0001f) {
            val push = r - d
            out.x = nx + (dx / d) * push
            out.z = nz + (dz / d) * push
        } else {
            val px = hw + r - abs(nx - bx)
            val pz = hd + r - abs(nz - bz)
            if (px < pz) {
                out.x = nx + if (nx < bx) -px else px
            } else {
                out.z = nz + if (nz < bz) -pz else pz
            }
        }
    }

    fun resolveWalls(x: Float, z: Float, r: Float): Pair<Float, Float> {
        val out = Vec2Out(x, z)
        resolveWallsInPlace(out, r)
        return out.x to out.z
    }

    /**
     * Full collision resolution (outer bounds + active floor interior walls),
     * writing directly into [out] with zero per-wall allocations.
     */
    fun resolveWallsInPlace(out: Vec2Out, r: Float) {
        val half = arenaHalf
        out.x = out.x.coerceIn(-half + r, half - r)
        out.z = out.z.coerceIn(-half + r, half - r)
        val walls = roomWalls
        for (i in 0 until walls.size) {
            val w = walls[i]
            pushOutOfBoxInPlace(out, r, w.x, w.z, w.w, w.d)
        }
    }

    /**
     * Collision resolution for wall-climbing mobs:
     * Mobs are contained by the outer arena boundary, and can climb directly over interior walls.
     */
    fun resolveMobClimbableWallsInPlace(out: Vec2Out, r: Float) {
        val half = arenaHalf
        out.x = out.x.coerceIn(-half + r, half - r)
        out.z = out.z.coerceIn(-half + r, half - r)
    }

    /**
     * Allocation-free check returning true when a mob at (x, z) overlaps an interior room wall
     * so it enters wall-climbing mode (elevated climbY & slower speed).
     */
    fun isOverInteriorWall(x: Float, z: Float, r: Float): Boolean {
        val walls = roomWalls
        for (i in 0 until walls.size) {
            val w = walls[i]
            if (hitsBox(x, z, r, w.x, w.z, w.w, w.d)) return true
        }
        return false
    }

    fun hitsWall(x: Float, z: Float, r: Float): Boolean {
        val half = arenaHalf
        if (abs(x) > half - r || abs(z) > half - r) return true
        val walls = roomWalls
        for (i in 0 until walls.size) {
            val w = walls[i]
            if (hitsBox(x, z, r, w.x, w.z, w.w, w.d)) return true
        }
        return false
    }
}
