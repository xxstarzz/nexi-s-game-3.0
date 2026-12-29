package com.example.ui

import com.example.R
import com.example.game.HeroType
import com.example.game.WeaponType

internal object CollectionArt {
    fun hero(hero: HeroType, variant: Int = 1): Int = when (hero) {
        HeroType.NEXI -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_nexi_v2; 3 -> R.drawable.hero_nexi_v3; else -> R.drawable.hero_nexi }
        HeroType.SPUD -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_spud_v2; 3 -> R.drawable.hero_spud_v3; else -> R.drawable.hero_spud }
        HeroType.CALCIUM -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_calcium_v2; 3 -> R.drawable.hero_calcium_v3; else -> R.drawable.hero_calcium }
        HeroType.MEGACHAD -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_megachad_v2; 3 -> R.drawable.hero_megachad_v3; else -> R.drawable.hero_megachad }
        HeroType.FOX -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_fox_v2; 3 -> R.drawable.hero_fox_v3; else -> R.drawable.hero_fox }
        HeroType.AMOG -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_amog_v2; 3 -> R.drawable.hero_amog_v3; else -> R.drawable.hero_amog }
        HeroType.VALKYRIE -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_valkyrie_v2; 3 -> R.drawable.hero_valkyrie_v3; else -> R.drawable.hero_valkyrie }
        HeroType.FROSTBIT -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_frostbit_v2; 3 -> R.drawable.hero_frostbit_v3; else -> R.drawable.hero_frostbit }
        HeroType.REAPER -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_reaper_v2; 3 -> R.drawable.hero_reaper_v3; else -> R.drawable.hero_reaper }
        HeroType.SOLARIS -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_solaris_v2; 3 -> R.drawable.hero_solaris_v3; else -> R.drawable.hero_solaris }
        HeroType.ARCHER -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_archer_v2; 3 -> R.drawable.hero_archer_v3; else -> R.drawable.hero_archer }
        HeroType.TITAN -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_titan_v2; 3 -> R.drawable.hero_titan_v3; else -> R.drawable.hero_titan }
        HeroType.ALCHEMIST -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_alchemist_v2; 3 -> R.drawable.hero_alchemist_v3; else -> R.drawable.hero_alchemist }
        HeroType.ROGUE -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_rogue_v2; 3 -> R.drawable.hero_rogue_v3; else -> R.drawable.hero_rogue }
        HeroType.PRISM -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_prism_v2; 3 -> R.drawable.hero_prism_v3; else -> R.drawable.hero_prism }
        HeroType.ASTRAL -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_astral_v2; 3 -> R.drawable.hero_astral_v3; else -> R.drawable.hero_astral }
        HeroType.PYRO -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_pyro_v2; 3 -> R.drawable.hero_pyro_v3; else -> R.drawable.hero_pyro }
        HeroType.SHINOBI -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_shinobi_v2; 3 -> R.drawable.hero_shinobi_v3; else -> R.drawable.hero_shinobi }
        HeroType.WARDEN -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_warden_v2; 3 -> R.drawable.hero_warden_v3; else -> R.drawable.hero_warden }
        HeroType.CORSAIR -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_corsair_v2; 3 -> R.drawable.hero_corsair_v3; else -> R.drawable.hero_corsair }
        HeroType.SAMURAI -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_samurai_v2; 3 -> R.drawable.hero_samurai_v3; else -> R.drawable.hero_samurai }
        HeroType.DAWN -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_dawn_v2; 3 -> R.drawable.hero_dawn_v3; else -> R.drawable.hero_dawn }
        HeroType.WARLOCK -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_warlock_v2; 3 -> R.drawable.hero_warlock_v3; else -> R.drawable.hero_warlock }
        HeroType.MECHA -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_mecha_v2; 3 -> R.drawable.hero_mecha_v3; else -> R.drawable.hero_mecha }
        HeroType.GLACIER -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_glacier_v2; 3 -> R.drawable.hero_glacier_v3; else -> R.drawable.hero_glacier }
        HeroType.STORM -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.hero_storm_v2; 3 -> R.drawable.hero_storm_v3; else -> R.drawable.hero_storm }
    }
    fun weapon(weapon: WeaponType, variant: Int = 1): Int = when (weapon) {
        WeaponType.BAT -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_bat_v2; 3 -> R.drawable.weapon_bat_v3; else -> R.drawable.weapon_bat }
        WeaponType.SLINGSHOT -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_slingshot_v2; 3 -> R.drawable.weapon_slingshot_v3; else -> R.drawable.weapon_slingshot }
        WeaponType.AURA -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_aura_v2; 3 -> R.drawable.weapon_aura_v3; else -> R.drawable.weapon_aura }
        WeaponType.BOOMERANG -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_boomerang_v2; 3 -> R.drawable.weapon_boomerang_v3; else -> R.drawable.weapon_boomerang }
        WeaponType.SHOTGUN -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_shotgun_v2; 3 -> R.drawable.weapon_shotgun_v3; else -> R.drawable.weapon_shotgun }
        WeaponType.LIGHTNING -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_lightning_v2; 3 -> R.drawable.weapon_lightning_v3; else -> R.drawable.weapon_lightning }
        WeaponType.FIREWAND -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_firewand_v2; 3 -> R.drawable.weapon_firewand_v3; else -> R.drawable.weapon_firewand }
        WeaponType.SAW -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_saw_v2; 3 -> R.drawable.weapon_saw_v3; else -> R.drawable.weapon_saw }
        WeaponType.SPEAR -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_spear_v2; 3 -> R.drawable.weapon_spear_v3; else -> R.drawable.weapon_spear }
        WeaponType.FROST_STAFF -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_frost_staff_v2; 3 -> R.drawable.weapon_frost_staff_v3; else -> R.drawable.weapon_frost_staff }
        WeaponType.SCYTHE -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_scythe_v2; 3 -> R.drawable.weapon_scythe_v3; else -> R.drawable.weapon_scythe }
        WeaponType.CHAKRAM -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_chakram_v2; 3 -> R.drawable.weapon_chakram_v3; else -> R.drawable.weapon_chakram }
        WeaponType.CROSSBOW -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_crossbow_v2; 3 -> R.drawable.weapon_crossbow_v3; else -> R.drawable.weapon_crossbow }
        WeaponType.HAMMER -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_hammer_v2; 3 -> R.drawable.weapon_hammer_v3; else -> R.drawable.weapon_hammer }
        WeaponType.POISON_FLASK -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_poison_flask_v2; 3 -> R.drawable.weapon_poison_flask_v3; else -> R.drawable.weapon_poison_flask }
        WeaponType.DAGGER -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_dagger_v2; 3 -> R.drawable.weapon_dagger_v3; else -> R.drawable.weapon_dagger }
        WeaponType.LASER_BEAM -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_laser_beam_v2; 3 -> R.drawable.weapon_laser_beam_v3; else -> R.drawable.weapon_laser_beam }
        WeaponType.METEOR_ROD -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_meteor_rod_v2; 3 -> R.drawable.weapon_meteor_rod_v3; else -> R.drawable.weapon_meteor_rod }
        WeaponType.WHIP -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_whip_v2; 3 -> R.drawable.weapon_whip_v3; else -> R.drawable.weapon_whip }
        WeaponType.SHURIKEN -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_shuriken_v2; 3 -> R.drawable.weapon_shuriken_v3; else -> R.drawable.weapon_shuriken }
        WeaponType.SHIELD_BASH -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_shield_bash_v2; 3 -> R.drawable.weapon_shield_bash_v3; else -> R.drawable.weapon_shield_bash }
        WeaponType.CANNON -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_cannon_v2; 3 -> R.drawable.weapon_cannon_v3; else -> R.drawable.weapon_cannon }
        WeaponType.KATANA -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_katana_v2; 3 -> R.drawable.weapon_katana_v3; else -> R.drawable.weapon_katana }
        WeaponType.SOLAR_ORB -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_solar_orb_v2; 3 -> R.drawable.weapon_solar_orb_v3; else -> R.drawable.weapon_solar_orb }
        WeaponType.VOID_TOME -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_void_tome_v2; 3 -> R.drawable.weapon_void_tome_v3; else -> R.drawable.weapon_void_tome }
        WeaponType.DRILL -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_drill_v2; 3 -> R.drawable.weapon_drill_v3; else -> R.drawable.weapon_drill }
        WeaponType.ICE_LANCE -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_ice_lance_v2; 3 -> R.drawable.weapon_ice_lance_v3; else -> R.drawable.weapon_ice_lance }
        WeaponType.THUNDER_AXE -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.weapon_thunder_axe_v2; 3 -> R.drawable.weapon_thunder_axe_v3; else -> R.drawable.weapon_thunder_axe }
    }
    fun relic(id: String, variant: Int = 1): Int = when (id) {
        "phoenix" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_phoenix_v2; 3 -> R.drawable.relic_phoenix_v3; else -> R.drawable.relic_phoenix }
        "storm_heart" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_storm_heart_v2; 3 -> R.drawable.relic_storm_heart_v3; else -> R.drawable.relic_storm_heart }
        "frost_ring" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_frost_ring_v2; 3 -> R.drawable.relic_frost_ring_v3; else -> R.drawable.relic_frost_ring }
        "thorns" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_thorns_v2; 3 -> R.drawable.relic_thorns_v3; else -> R.drawable.relic_thorns }
        "chalice" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_chalice_v2; 3 -> R.drawable.relic_chalice_v3; else -> R.drawable.relic_chalice }
        "idol" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_idol_v2; 3 -> R.drawable.relic_idol_v3; else -> R.drawable.relic_idol }
        "overclock" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_overclock_v2; 3 -> R.drawable.relic_overclock_v3; else -> R.drawable.relic_overclock }
        "meteor_totem" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_meteor_totem_v2; 3 -> R.drawable.relic_meteor_totem_v3; else -> R.drawable.relic_meteor_totem }
        "titan_knuckle" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_titan_knuckle_v2; 3 -> R.drawable.relic_titan_knuckle_v3; else -> R.drawable.relic_titan_knuckle }
        "clover" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_clover_v2; 3 -> R.drawable.relic_clover_v3; else -> R.drawable.relic_clover }
        "hourglass" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_hourglass_v2; 3 -> R.drawable.relic_hourglass_v3; else -> R.drawable.relic_hourglass }
        "golden_crown" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_golden_crown_v2; 3 -> R.drawable.relic_golden_crown_v3; else -> R.drawable.relic_golden_crown }
        "blood_fang" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_blood_fang_v2; 3 -> R.drawable.relic_blood_fang_v3; else -> R.drawable.relic_blood_fang }
        "wind_anklet" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_wind_anklet_v2; 3 -> R.drawable.relic_wind_anklet_v3; else -> R.drawable.relic_wind_anklet }
        "venom_vial" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_venom_vial_v2; 3 -> R.drawable.relic_venom_vial_v3; else -> R.drawable.relic_venom_vial }
        "mirror_prism" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_mirror_prism_v2; 3 -> R.drawable.relic_mirror_prism_v3; else -> R.drawable.relic_mirror_prism }
        "war_drum" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_war_drum_v2; 3 -> R.drawable.relic_war_drum_v3; else -> R.drawable.relic_war_drum }
        "aegis_core" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_aegis_core_v2; 3 -> R.drawable.relic_aegis_core_v3; else -> R.drawable.relic_aegis_core }
        "ember_boots" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_ember_boots_v2; 3 -> R.drawable.relic_ember_boots_v3; else -> R.drawable.relic_ember_boots }
        "gravity_well" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_gravity_well_v2; 3 -> R.drawable.relic_gravity_well_v3; else -> R.drawable.relic_gravity_well }
        "scholar_tome" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_scholar_tome_v2; 3 -> R.drawable.relic_scholar_tome_v3; else -> R.drawable.relic_scholar_tome }
        "medkit" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_medkit_v2; 3 -> R.drawable.relic_medkit_v3; else -> R.drawable.relic_medkit }
        "golden_dice" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_golden_dice_v2; 3 -> R.drawable.relic_golden_dice_v3; else -> R.drawable.relic_golden_dice }
        "sun_dial" -> when (variant.coerceIn(1, 3)) { 2 -> R.drawable.relic_sun_dial_v2; 3 -> R.drawable.relic_sun_dial_v3; else -> R.drawable.relic_sun_dial }
        else -> R.drawable.relic_phoenix
    }
}
