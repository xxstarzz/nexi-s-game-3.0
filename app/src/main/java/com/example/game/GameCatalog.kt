package com.example.game

import kotlin.random.Random

object GameCatalog {
    const val MAX_WEAPONS = 5
    const val LOOT_BOX_COST = 180
    const val UPGRADE_LOOT_BOX_COST = 160
    const val MAX_HERO_STAT_LEVEL = 10

    const val HERO_UPGRADE_HP_PCT = 6
    const val HERO_UPGRADE_DMG_PCT = 5
    const val HERO_UPGRADE_SPD_PCT = 2
    const val HERO_UPGRADE_ATK_PCT = 3

    fun heroUpgradedStats(hero: HeroType, upgradeLevel: Int): PlayerStats {
        val lvl = upgradeLevel.coerceIn(0, MAX_HERO_STAT_LEVEL)
        if (lvl == 0) return hero.bonusStats
        val b = hero.bonusStats
        return b.copy(
            maxHp = b.maxHp * (1f + lvl * (HERO_UPGRADE_HP_PCT / 100f)),
            dmgMult = b.dmgMult + lvl * (HERO_UPGRADE_DMG_PCT / 100f),
            speed = b.speed * (1f + lvl * (HERO_UPGRADE_SPD_PCT / 100f)),
            atkSpd = b.atkSpd + lvl * (HERO_UPGRADE_ATK_PCT / 100f),
            critChance = (b.critChance + (lvl / 2) * 0.01f).coerceAtMost(0.60f),
        )
    }

    fun heroUpgradeSummary(upgradeLevel: Int): String {
        val lvl = upgradeLevel.coerceIn(0, MAX_HERO_STAT_LEVEL)
        if (lvl == 0) return "Base Stats"
        val critBonus = lvl / 2
        val base = "+${lvl * HERO_UPGRADE_HP_PCT}% HP • +${lvl * HERO_UPGRADE_DMG_PCT}% DMG • +${lvl * HERO_UPGRADE_ATK_PCT}% ATK"
        return if (critBonus > 0) "$base • +${critBonus}% CRIT" else base
    }

    val metaUpgrades = listOf(
        MetaUpgradeDef("hp", "Vitality", 55, 5, "+8% Max HP per level"),
        MetaUpgradeDef("dmg", "Brute Force", 75, 5, "+6% Damage per level"),
        MetaUpgradeDef("spd", "Quick Feet", 65, 5, "+5% Move Speed per level"),
        MetaUpgradeDef("gold", "Golden Touch", 60, 5, "+10% Gold Gain per level"),
    )

    val trophies = listOf(
        TrophyDef("first", "First Bonk", "Defeat your first enemy"),
        TrophyDef("crates", "Crate Smasher", "Smash 10 crates or chests"),
        TrophyDef("shrine", "Shrine Master", "Charge a room shrine"),
        TrophyDef("combo25", "Combo King", "Reach a x25 bonk combo"),
        TrophyDef("wave5", "Boss Slayer", "Defeat a Wave 5+ Boss"),
        TrophyDef("rich", "Gold Hoarder", "Hold 120+ gold in a run"),
        TrophyDef("goblin", "Goblin Hunter", "Catch a Golden Loot Goblin", 8),
        TrophyDef("evolve", "Awakened Arsenal", "Evolve any weapon to EVO", 10),
        TrophyDef("frenzy", "Overdrive", "Grab a Frenzy or Giant orb", 6),
        TrophyDef("wave10", "Apex Legend", "Clear Wave 10", 15),
        TrophyDef("relics", "Relic Collector", "Hold 4+ Relics in a run", 10),
    )

    // Full arena roster, including the new late-floor elite silhouettes below.
    val allMonsters = listOf(
        MonsterDef("blob", "Blob", 1, 0.70f, 0xFF84CC16, 22f, 3.2f, 8f, 14, 4, "blob"),
        MonsterDef("dasher", "Dasher", 1, 0.60f, 0xFFF97316, 16f, 5.4f, 10f, 15, 4, "dasher"),
        MonsterDef("spitter", "Spitter", 1, 0.65f, 0xFFA855F7, 22f, 2.9f, 9f, 18, 5, "spitter", ranged = true),
        MonsterDef("brute", "Brute", 2, 0.95f, 0xFFEF4444, 68f, 2.4f, 15f, 30, 8, "brute", armored = true),
        MonsterDef("phantom", "Phantom", 3, 0.80f, 0xFF38BDF8, 42f, 4.0f, 12f, 26, 7, "phantom"),
        MonsterDef("bomber", "Bomber", 2, 0.70f, 0xFF64748B, 26f, 3.6f, 18f, 22, 6, "bomber", explodes = true),
        MonsterDef("frost_imp", "Frost Imp", 1, 0.54f, 0xFF7DD3FC, 18f, 4.0f, 7f, 12, 3, "flyer", ranged = true),
        MonsterDef("ember_mite", "Ember Mite", 1, 0.44f, 0xFFFB923C, 12f, 4.6f, 6f, 9, 2, "bug"),
        MonsterDef("moss_crab", "Moss Crab", 1, 0.68f, 0xFF4ADE80, 34f, 2.5f, 9f, 14, 4, "shell", armored = true),
        MonsterDef("spark_bug", "Spark Bug", 1, 0.46f, 0xFFFACC15, 14f, 4.2f, 7f, 10, 3, "bug", ranged = true),
        MonsterDef("toxic_shroom", "Toxic Shroom", 1, 0.62f, 0xFFA3E635, 26f, 2.4f, 8f, 13, 4, "box", ranged = true),
        MonsterDef("stone_golem", "Stone Golem", 2, 0.90f, 0xFF94A3B8, 75f, 2.0f, 16f, 34, 9, "golem", armored = true),
        MonsterDef("shadow_bat", "Shadow Bat", 2, 0.48f, 0xFF6366F1, 18f, 5.2f, 8f, 14, 4, "flyer"),
        MonsterDef("crystal_spider", "Crystal Spider", 2, 0.62f, 0xFF22D3EE, 36f, 3.4f, 10f, 18, 5, "bug", armored = true),
        MonsterDef("lava_slime", "Lava Slime", 2, 0.78f, 0xFFF43F5E, 46f, 2.6f, 12f, 20, 6, "box"),
        MonsterDef("neon_wisp", "Neon Wisp", 2, 0.42f, 0xFFE879F9, 18f, 4.6f, 8f, 13, 4, "wisp", ranged = true),
        MonsterDef("rattle_box", "Rattle Box", 2, 0.60f, 0xFFD97706, 44f, 2.4f, 11f, 22, 7, "box", armored = true),
        MonsterDef("ice_knight", "Ice Knight", 3, 0.85f, 0xFFBAE6FD, 66f, 2.8f, 14f, 30, 8, "knight", armored = true),
        MonsterDef("bone_mage", "Bone Mage", 3, 0.72f, 0xFFF1F5F9, 38f, 2.8f, 12f, 26, 7, "knight", ranged = true),
        MonsterDef("magma_hound", "Magma Hound", 3, 0.60f, 0xFFFB7185, 40f, 4.8f, 13f, 24, 6, "wyrm"),
        MonsterDef("thunder_drone", "Thunder Drone", 3, 0.52f, 0xFF7DD3FC, 30f, 4.2f, 10f, 22, 6, "drone", ranged = true),
        MonsterDef("ghost_wisp", "Ghost Wisp", 3, 0.48f, 0xFFC4B5FD, 24f, 4.4f, 9f, 20, 6, "wisp", ranged = true),
        MonsterDef("plasma_orb", "Plasma Orb", 3, 0.50f, 0xFFF0ABFC, 28f, 3.4f, 11f, 24, 7, "wisp", ranged = true),
        MonsterDef("frost_giant", "Frost Giant", 4, 1.0f, 0xFF60A5FA, 110f, 1.9f, 20f, 44, 12, "golem", armored = true),
        MonsterDef("sand_wyrm", "Sand Wyrm", 4, 0.78f, 0xFFFBBF24, 72f, 3.2f, 15f, 34, 9, "wyrm"),
        MonsterDef("violet_imp", "Violet Imp", 4, 0.58f, 0xFFA78BFA, 42f, 4.5f, 12f, 26, 8, "flyer", ranged = true),
        MonsterDef("obsidian_brute", "Obsidian Brute", 4, 1.0f, 0xFF475569, 120f, 2.2f, 22f, 48, 13, "golem", armored = true),
        MonsterDef("blood_bat", "Blood Bat", 4, 0.50f, 0xFFEF4444, 34f, 5.4f, 12f, 24, 7, "flyer"),
        MonsterDef("dire_wolf", "Dire Wolf", 4, 0.72f, 0xFFCBD5E1, 58f, 5.0f, 15f, 32, 9, "wyrm"),
        MonsterDef("verdant_treant", "Verdant Treant", 5, 1.05f, 0xFF22C55E, 140f, 1.8f, 24f, 55, 15, "golem", armored = true),
        MonsterDef("storm_caller", "Storm Caller", 5, 0.78f, 0xFF818CF8, 70f, 2.6f, 16f, 44, 12, "wisp", ranged = true),
        MonsterDef("hex_reaver", "Hex Reaver", 2, 0.82f, 0xFFDC4B91, 52f, 3.0f, 12f, 28, 8, "knight", stunsPlayer = true),
        MonsterDef("rune_warden", "Rune Warden", 5, 0.88f, 0xFF4F8BFF, 88f, 2.35f, 17f, 40, 11, "knight", armored = true),
        MonsterDef("ash_stalker", "Ash Stalker", 5, 0.66f, 0xFFEA6B47, 62f, 5.15f, 18f, 37, 10, "wyrm"),
        MonsterDef("comet_wisp", "Comet Wisp", 6, 0.58f, 0xFFB86BFF, 54f, 3.4f, 15f, 42, 12, "wisp", ranged = true),
        MonsterDef("glass_mimic", "Glass Mimic", 6, 0.74f, 0xFF45D6C8, 76f, 2.8f, 21f, 46, 14, "box", armored = true, explodes = true),
    )

    val levelUpgrades = listOf(
        UpgradeCard("dmg", "Bonk Power", "+8% Damage", Rarity.COMMON, "hammer") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.08f) to sh
        },
        UpgradeCard("atk", "Turbo Arms", "+7% Attack Speed", Rarity.COMMON, "speed") { s, sh ->
            s.copy(atkSpd = s.atkSpd + 0.07f) to sh
        },
        UpgradeCard("hp", "Chunky HP", "+14 Max HP & Heal", Rarity.COMMON, "heart") { s, sh ->
            s.copy(maxHp = s.maxHp + 14f) to sh
        },
        UpgradeCard("spd", "Zoomies", "+7% Move Speed", Rarity.COMMON, "boot") { s, sh ->
            s.copy(speed = s.speed + 0.50f) to sh
        },
        UpgradeCard("crit", "Lucky Bonk", "+5% Crit Chance", Rarity.UNCOMMON, "star") { s, sh ->
            s.copy(critChance = (s.critChance + 0.05f).coerceAtMost(0.55f)) to sh
        },
        UpgradeCard("kb", "Mega Knock", "+15% Knockback", Rarity.COMMON, "wave") { s, sh ->
            s.copy(knockbackMult = s.knockbackMult + 0.15f) to sh
        },
        UpgradeCard("aoe", "Big Hitbox", "+8% Size & Range", Rarity.UNCOMMON, "target") { s, sh ->
            s.copy(aoe = s.aoe + 0.08f) to sh
        },
        UpgradeCard("regen", "Cozy Regen", "+0.8 HP/sec", Rarity.UNCOMMON, "heal") { s, sh ->
            s.copy(hpRegen = s.hpRegen + 0.8f) to sh
        },
        UpgradeCard("life", "Vampire Bite", "+2% Life Steal", Rarity.RARE, "heart") { s, sh ->
            s.copy(lifeSteal = (s.lifeSteal + 0.02f).coerceAtMost(0.14f)) to sh
        },
        UpgradeCard("mag", "XP Magnet", "+25% Pickup Range", Rarity.COMMON, "magnet") { s, sh ->
            s.copy(magnet = s.magnet + 1.0f) to sh
        },
        UpgradeCard("shield", "Bubble Shield", "+1 Max Shield Charge", Rarity.RARE, "shield") { s, sh ->
            s.copy(maxShield = s.maxShield + 1) to (sh + 1)
        },
        UpgradeCard("luck", "Four-Leaf", "+10% Luck", Rarity.UNCOMMON, "star") { s, sh ->
            s.copy(luck = s.luck + 0.10f) to sh
        },
    )

    val shrineBoons = listOf(
        UpgradeCard("s_might", "Shrine of Might", "+12% DMG & +10% KB", Rarity.EPIC, "hammer") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.12f, knockbackMult = s.knockbackMult + 0.10f) to sh
        },
        UpgradeCard("s_haste", "Shrine of Haste", "+10% Atk Spd • -10% CD", Rarity.EPIC, "bolt") { s, sh ->
            s.copy(atkSpd = s.atkSpd + 0.10f, slamCdMult = s.slamCdMult * 0.90f, dashCdMult = s.dashCdMult * 0.90f) to sh
        },
        UpgradeCard("s_aegis", "Shrine of Aegis", "+1 Max Shield Charge", Rarity.EPIC, "shield") { s, sh ->
            s.copy(maxShield = s.maxShield + 1) to (sh + 1)
        },
        UpgradeCard("s_greed", "Shrine of Greed", "+20% Gold & XP Gain", Rarity.EPIC, "star") { s, sh ->
            s.copy(goldMult = s.goldMult + 0.20f, xpMult = s.xpMult + 0.20f) to sh
        },
        UpgradeCard("s_crit", "Shrine of Crit", "+8% Crit • +18% Crit DMG", Rarity.EPIC, "target") { s, sh ->
            s.copy(critChance = (s.critChance + 0.08f).coerceAtMost(0.60f), critDmg = s.critDmg + 0.18f) to sh
        },
    )

    val shopItems = listOf(
        ShopItemDef("protein", "Bonk Shake", "+7% DMG • +8 Max HP", Rarity.COMMON, 20, "heart") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.07f, maxHp = s.maxHp + 8f) to sh
        },
        ShopItemDef("boots", "Spring Boots", "+8% Speed • -8% CD", Rarity.UNCOMMON, 19, "boot") { s, sh ->
            s.copy(speed = s.speed + 0.52f, slamCdMult = s.slamCdMult * 0.92f, dashCdMult = s.dashCdMult * 0.92f) to sh
        },
        ShopItemDef("armor", "Spud Helmet", "+6% Armor • +10 Max HP", Rarity.COMMON, 22, "shield") { s, sh ->
            s.copy(armor = (s.armor + 0.06f).coerceAtMost(0.48f), maxHp = s.maxHp + 10f) to sh
        },
        ShopItemDef("cheese", "Moldy Cheese", "+3% Lifesteal • +8% Luck", Rarity.UNCOMMON, 24, "heal") { s, sh ->
            s.copy(lifeSteal = (s.lifeSteal + 0.03f).coerceAtMost(0.14f), luck = s.luck + 0.08f) to sh
        },
        ShopItemDef("gloves", "Boxing Gloves", "+18% KB • +5% Crit", Rarity.UNCOMMON, 21, "hammer") { s, sh ->
            s.copy(knockbackMult = s.knockbackMult + 0.18f, critChance = (s.critChance + 0.05f).coerceAtMost(0.55f)) to sh
        },
        ShopItemDef("coil", "Turbo Coil", "+9% Atk Spd • +7% Size", Rarity.RARE, 26, "speed") { s, sh ->
            s.copy(atkSpd = s.atkSpd + 0.09f, aoe = s.aoe + 0.07f) to sh
        },
        ShopItemDef("shield_orb", "Aegis Orb", "+1 Max Shield Charge", Rarity.RARE, 32, "shield") { s, sh ->
            s.copy(maxShield = s.maxShield + 1) to (s.maxShield + 1)
        },
        ShopItemDef("crown", "Greed Crown", "+15% Gold & XP Gain", Rarity.EPIC, 25, "star") { s, sh ->
            s.copy(goldMult = s.goldMult + 0.15f, xpMult = s.xpMult + 0.15f) to sh
        },
        ShopItemDef("vial", "Berserk Vial", "+11% DMG • +6% Atk Spd", Rarity.RARE, 29, "fire") { s, sh ->
            s.copy(dmgMult = s.dmgMult + 0.11f, atkSpd = s.atkSpd + 0.06f) to sh
        },
        ShopItemDef("lens", "Eagle Lens", "+6% Crit • +15% Crit DMG", Rarity.RARE, 26, "target") { s, sh ->
            s.copy(critChance = (s.critChance + 0.06f).coerceAtMost(0.60f), critDmg = s.critDmg + 0.15f) to sh
        },
        ShopItemDef("charm", "Lucky Charm", "+14% Luck • +10% Gold", Rarity.UNCOMMON, 21, "star") { s, sh ->
            s.copy(luck = s.luck + 0.14f, goldMult = s.goldMult + 0.10f) to sh
        },
        ShopItemDef("belt", "Titan Belt", "+20 Max HP • +1 HP/sec", Rarity.UNCOMMON, 24, "heal") { s, sh ->
            s.copy(maxHp = s.maxHp + 20f, hpRegen = s.hpRegen + 1.0f) to sh
        },
    )

    val allRelics = listOf(
        RelicDef("phoenix", "Phoenix Feather", "Revive once at 35% HP + fire blast", Rarity.EPIC, 46, "phoenix", 0xFFFF6B35, unlockCost = 420),
        RelicDef("storm_heart", "Storm Heart", "Auto-zaps 3 foes every 6.5s", Rarity.RARE, 38, "bolt", 0xFF38BDF8, unlockCost = 250),
        RelicDef("frost_ring", "Frost Nova Ring", "Freezes nearby foes when hit", Rarity.RARE, 36, "snowflake", 0xFF7DD3FC, unlockCost = 220),
        RelicDef("thorns", "Thorns Carapace", "Reflects 110% DMG • +5% Armor", Rarity.UNCOMMON, 32, "shield", 0xFF4ADE80, unlockCost = 0),
        RelicDef("chalice", "Vampiric Chalice", "Heal 4% HP per 12 KOs • +3% Steal", Rarity.RARE, 38, "heart", 0xFFFF4D6D, unlockCost = 250),
        RelicDef("idol", "Coin Magnet Idol", "1.5x Magnet Range • +15% Gold", Rarity.UNCOMMON, 32, "magnet", 0xFFFDE047, unlockCost = 0),
        RelicDef("overclock", "Overclock Gear", "-12% Cooldowns • +8% Atk Spd", Rarity.RARE, 40, "speed", 0xFF22D3EE, unlockCost = 280),
        RelicDef("meteor_totem", "Meteor Totem", "Drops explosive meteor every 8s", Rarity.EPIC, 45, "fire", 0xFFFB923C, unlockCost = 380),
        RelicDef("titan_knuckle", "Titan Knuckle", "+22% KB • +12% Size • +10% DMG", Rarity.UNCOMMON, 36, "hammer", 0xFFC084FC, unlockCost = 190),
        RelicDef("clover", "Lucky Clover", "+18% Luck • +7% Crit Chance", Rarity.UNCOMMON, 34, "star", 0xFF84CC16, unlockCost = 0),
        RelicDef("hourglass", "Chrono Hourglass", "Dash freezes nearby foes briefly", Rarity.EPIC, 42, "hourglass", 0xFFA78BFA, unlockCost = 340),
        RelicDef("golden_crown", "Golden Crown", "+25% XP & Gold • Bonus Elite loot", Rarity.EPIC, 48, "crown", 0xFFFBBF24, unlockCost = 460),
        RelicDef("blood_fang", "Crimson Fang", "+25% Crit DMG • +10% vs Elites", Rarity.UNCOMMON, 34, "fang", 0xFFEF4444, unlockCost = 160),
        RelicDef("wind_anklet", "Gale Anklet", "+12% Move Spd • -14% Dash CD", Rarity.UNCOMMON, 32, "run", 0xFF34D399, unlockCost = 130),
        RelicDef("venom_vial", "Venom Vial", "Toxic cloud burst on KOs", Rarity.RARE, 38, "poison", 0xFF84CC16, unlockCost = 220),
        RelicDef("mirror_prism", "Mirror Prism", "15% chance hits chain lightning", Rarity.RARE, 40, "prism", 0xFFE879F9, unlockCost = 280),
        RelicDef("war_drum", "War Drum", "2s Frenzy per wave • +6% Atk Spd", Rarity.RARE, 38, "drum", 0xFFF59E0B, unlockCost = 250),
        RelicDef("aegis_core", "Aegis Core", "+1 Max Shield • Faster recharge", Rarity.EPIC, 46, "aegis", 0xFF60A5FA, unlockCost = 380),
        RelicDef("ember_boots", "Ember Boots", "Dash leaves burning fire blast", Rarity.UNCOMMON, 35, "ember", 0xFFF97316, unlockCost = 160),
        RelicDef("gravity_well", "Gravity Well", "Pulls & crushes foes every 9s", Rarity.EPIC, 44, "gravity", 0xFF8B5CF6, unlockCost = 380),
        RelicDef("scholar_tome", "Scholar's Tome", "+20% XP Gain • +12% Magnet", Rarity.RARE, 36, "book", 0xFF38BDF8, unlockCost = 190),
        RelicDef("medkit", "Field Medkit", "+25 Max HP • +1.5 HP/s Regen", Rarity.UNCOMMON, 34, "medkit", 0xFF2DD4BF, unlockCost = 160),
        RelicDef("golden_dice", "Loaded Dice", "+25% Luck • Bonus crate gold", Rarity.RARE, 38, "dice", 0xFFFACC15, unlockCost = 220),
        RelicDef("sun_dial", "Solar Sundial", "Solar wave on Slam • -10% Slam CD", Rarity.EPIC, 46, "sun", 0xFFFBBF24, unlockCost = 420),
    )

    fun pickEnemyDef(wave: Int, rng: Random): MonsterDef {
        val pool = allMonsters.filter { it.minWave <= wave }
        val rangedPool = pool.filter { it.ranged }
        val meleePool = pool.filter { !it.ranged }
        // Exact 1/5 (20%) chance for ranged attackers
        val chosen = if (rangedPool.isNotEmpty() && (meleePool.isEmpty() || rng.nextFloat() < 0.20f)) {
            rangedPool
        } else {
            meleePool
        }
        val weighted = ArrayList<MonsterDef>(chosen.size * 4)
        for (e in chosen) {
            val tierBoost = if (wave >= 3) (e.minWave * 2).coerceAtMost(8) else 1
            val earlyFade = ((wave - e.minWave) / 2).coerceAtLeast(0)
            val w = (4 + tierBoost - earlyFade).coerceAtLeast(1)
            repeat(w) { weighted.add(e) }
        }
        return weighted[rng.nextInt(weighted.size)]
    }

    fun scaledItemPrice(item: ShopItemDef, timesBought: Int): Int {
        val count = timesBought.coerceAtLeast(0)
        return (item.price * (1f + count * 0.50f)).toInt()
    }

    fun scaledWeaponPrice(wt: WeaponType, rarity: Rarity, timesBought: Int): Int {
        val count = timesBought.coerceAtLeast(0)
        return (wt.basePrice * rarity.priceMult * (1f + count * 0.25f)).toInt()
    }

    fun generateShopOffers(
        weapons: List<WeaponInstance>,
        ownedRelicIds: Set<String>,
        unlockedWeaponIds: Set<String>,
        unlockedRelicIds: Set<String>,
        itemPurchaseCounts: Map<String, Int>,
        weaponPurchaseCounts: Map<WeaponType, Int>,
        wave: Int,
        nextOfferId: () -> Int,
        rng: Random,
    ): List<ShopOffer> {
        val offers = mutableListOf<ShopOffer>()
        // 2 weapons from unlocked pool (plus already-equipped weapons for merging)
        val unlockedPool = WeaponType.entries.filter {
            it.name in unlockedWeaponIds || weapons.any { eq -> eq.type == it }
        }.ifEmpty { listOf(WeaponType.BAT) }
        val wPool = unlockedPool.shuffled(rng)
        val pickedTypes = mutableListOf<WeaponType>()
        if (weapons.isNotEmpty() && rng.nextFloat() < 0.38f) {
            pickedTypes.add(weapons.random(rng).type)
        }
        for (wt in wPool) {
            if (pickedTypes.size >= 2) break
            if (wt !in pickedTypes) pickedTypes.add(wt)
        }
        for (wt in pickedTypes) {
            val match = weapons.firstOrNull { it.type == wt && it.rarity.next() != null }
            val canMerge = match != null
            val rarity = if (canMerge && match != null) match.rarity else Rarity.COMMON
            val boughtCount = weaponPurchaseCounts[wt] ?: 0
            val price = scaledWeaponPrice(wt, rarity, boughtCount)
            offers.add(ShopOffer.WeaponOffer(nextOfferId(), wt, rarity, price, false, canMerge, boughtCount))
        }
        // 1 unlocked unowned Relic per shop roll (chance for a 2nd starting at Wave 4)
        val availableRelics = allRelics.filter { it.id in unlockedRelicIds && it.id !in ownedRelicIds }.shuffled(rng)
        val relicSlots = if (wave >= 4 && availableRelics.size >= 2 && rng.nextFloat() < 0.35f) 2 else 1
        availableRelics.take(relicSlots).forEach { r ->
            offers.add(ShopOffer.RelicOffer(nextOfferId(), r, r.price, r.rarity, false))
        }
        // Fill remaining slots with stat items up to 6 total shop cards
        val itemCount = (6 - offers.size).coerceAtLeast(2)
        shopItems.shuffled(rng).take(itemCount).forEach { item ->
            val boughtCount = itemPurchaseCounts[item.id] ?: 0
            val price = scaledItemPrice(item, boughtCount)
            offers.add(ShopOffer.ItemOffer(nextOfferId(), item, price, item.rarity, false, boughtCount))
        }
        return offers
    }

    fun waveSpawnCount(wave: Int): Int {
        val idx = (wave - 1).coerceAtLeast(0)
        return 50 + idx * 18
    }

    /** Continuous 1-based wave number across all floors so scaling never resets on a new floor. */
    fun cumulativeWaveNumber(floor: Int, subWave: Int): Int {
        val fIdx = (floor - 1).coerceAtLeast(0)
        val wIdx = (subWave - 1).coerceIn(0, PlaygroundWorld.WAVES_PER_STAGE - 1)
        return fIdx * PlaygroundWorld.WAVES_PER_STAGE + wIdx + 1
    }

    fun stageSubWaveSpawnCount(floor: Int, subWave: Int): Int {
        val totalWaveIdx = (cumulativeWaveNumber(floor, subWave) - 1).coerceAtLeast(0)
        return 50 + totalWaveIdx * 10
    }

    fun stageSubWaveDuration(floor: Int, subWave: Int): Float {
        val totalWaveIdx = (cumulativeWaveNumber(floor, subWave) - 1).coerceAtLeast(0)
        return (28f + totalWaveIdx * 2f).coerceAtMost(55f)
    }

    fun waveDuration(wave: Int): Float = 60f
}
