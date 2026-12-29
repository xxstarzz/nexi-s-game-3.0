package com.example

/**
 * Desktop resource ID table mirroring app/src/main/res/values/strings.xml and drawables
 * so shared Android UI files compile and render unmodified on PC Desktop.
 */
object R {
    object string {
        const val app_name = 1
        const val tagline = 2
        const val action_play = 3
        const val action_retry = 4
        const val action_resume = 5
        const val action_home = 6
        const val action_next_wave = 7
        const val action_endless = 8
        const val action_slam = 9
        const val action_dash = 10
        const val action_bonk_dash = 11
        const val action_reroll = 12
        const val action_merge = 13
        const val action_recycle = 14
        const val action_buy = 15
        const val label_pause = 16
        const val label_sound = 17
        const val label_music = 18
        const val label_best_wave = 19
        const val label_best_kills = 20
        const val label_choose_hero = 21
        const val label_level_up = 22
        const val label_shrine = 23
        const val label_wave_shop = 24
        const val label_paused = 25
        const val label_game_over = 26
        const val label_victory = 27
        const val label_weapons = 28
        const val label_stats = 29

        internal val values: Map<Int, String> = mapOf(
            app_name to "Nexi's Playground",
            tagline to "26 HEROES • 28 WEAPONS • 24 RELICS",
            action_play to "PLAY",
            action_retry to "PLAY AGAIN",
            action_resume to "RESUME",
            action_home to "MENU",
            action_next_wave to "NEXT FLOOR",
            action_endless to "ENDLESS",
            action_slam to "SLAM",
            action_dash to "DASH",
            action_bonk_dash to "SLAM",
            action_reroll to "REROLL",
            action_merge to "MERGE",
            action_recycle to "SELL",
            action_buy to "BUY",
            label_pause to "Pause",
            label_sound to "Sound",
            label_music to "Music",
            label_best_wave to "Best Floor",
            label_best_kills to "Best KOs",
            label_choose_hero to "Heroes",
            label_level_up to "LEVEL UP!",
            label_shrine to "SHRINE BLESSING!",
            label_wave_shop to "TOWER SHOP",
            label_paused to "PAUSED",
            label_game_over to "BONKED!",
            label_victory to "PLAYGROUND CHAMPION!",
            label_weapons to "WEAPONS",
            label_stats to "STATS",
        )
    }

    object drawable {
        const val ic_nexi_fg = 101
        const val img_nexi_banner = 102
        const val img_nexi_battle_loop = 103
        const val img_nexi_epic_battle_1798384561242 = 104

        const val hero_nexi = 200
        const val hero_spud = 201
        const val hero_calcium = 202
        const val hero_megachad = 203
        const val hero_fox = 204
        const val hero_amog = 205
        const val hero_valkyrie = 206
        const val hero_frostbit = 207
        const val hero_reaper = 208
        const val hero_solaris = 209
        const val hero_archer = 210
        const val hero_titan = 211
        const val hero_alchemist = 212
        const val hero_rogue = 213
        const val hero_prism = 214
        const val hero_astral = 215
        const val hero_pyro = 216
        const val hero_shinobi = 217
        const val hero_warden = 218
        const val hero_corsair = 219
        const val hero_samurai = 220
        const val hero_dawn = 221
        const val hero_warlock = 222
        const val hero_mecha = 223
        const val hero_glacier = 224
        const val hero_storm = 225
        const val weapon_bat = 226
        const val weapon_slingshot = 227
        const val weapon_aura = 228
        const val weapon_boomerang = 229
        const val weapon_shotgun = 230
        const val weapon_lightning = 231
        const val weapon_firewand = 232
        const val weapon_saw = 233
        const val weapon_spear = 234
        const val weapon_frost_staff = 235
        const val weapon_scythe = 236
        const val weapon_chakram = 237
        const val weapon_crossbow = 238
        const val weapon_hammer = 239
        const val weapon_poison_flask = 240
        const val weapon_dagger = 241
        const val weapon_laser_beam = 242
        const val weapon_meteor_rod = 243
        const val weapon_whip = 244
        const val weapon_shuriken = 245
        const val weapon_shield_bash = 246
        const val weapon_cannon = 247
        const val weapon_katana = 248
        const val weapon_solar_orb = 249
        const val weapon_void_tome = 250
        const val weapon_drill = 251
        const val weapon_ice_lance = 252
        const val weapon_thunder_axe = 253
        const val relic_phoenix = 254
        const val relic_storm_heart = 255
        const val relic_frost_ring = 256
        const val relic_thorns = 257
        const val relic_chalice = 258
        const val relic_idol = 259
        const val relic_overclock = 260
        const val relic_meteor_totem = 261
        const val relic_titan_knuckle = 262
        const val relic_clover = 263
        const val relic_hourglass = 264
        const val relic_golden_crown = 265
        const val relic_blood_fang = 266
        const val relic_wind_anklet = 267
        const val relic_venom_vial = 268
        const val relic_mirror_prism = 269
        const val relic_war_drum = 270
        const val relic_aegis_core = 271
        const val relic_ember_boots = 272
        const val relic_gravity_well = 273
        const val relic_scholar_tome = 274
        const val relic_medkit = 275
        const val relic_golden_dice = 276
        const val relic_sun_dial = 277

        const val hero_nexi_v2 = 500
        const val hero_nexi_v3 = 501
        const val hero_spud_v2 = 502
        const val hero_spud_v3 = 503
        const val hero_calcium_v2 = 504
        const val hero_calcium_v3 = 505
        const val hero_megachad_v2 = 506
        const val hero_megachad_v3 = 507
        const val hero_fox_v2 = 508
        const val hero_fox_v3 = 509
        const val hero_amog_v2 = 510
        const val hero_amog_v3 = 511
        const val hero_valkyrie_v2 = 512
        const val hero_valkyrie_v3 = 513
        const val hero_frostbit_v2 = 514
        const val hero_frostbit_v3 = 515
        const val hero_reaper_v2 = 516
        const val hero_reaper_v3 = 517
        const val hero_solaris_v2 = 518
        const val hero_solaris_v3 = 519
        const val hero_archer_v2 = 520
        const val hero_archer_v3 = 521
        const val hero_titan_v2 = 522
        const val hero_titan_v3 = 523
        const val hero_alchemist_v2 = 524
        const val hero_alchemist_v3 = 525
        const val hero_rogue_v2 = 526
        const val hero_rogue_v3 = 527
        const val hero_prism_v2 = 528
        const val hero_prism_v3 = 529
        const val hero_astral_v2 = 530
        const val hero_astral_v3 = 531
        const val hero_pyro_v2 = 532
        const val hero_pyro_v3 = 533
        const val hero_shinobi_v2 = 534
        const val hero_shinobi_v3 = 535
        const val hero_warden_v2 = 536
        const val hero_warden_v3 = 537
        const val hero_corsair_v2 = 538
        const val hero_corsair_v3 = 539
        const val hero_samurai_v2 = 540
        const val hero_samurai_v3 = 541
        const val hero_dawn_v2 = 542
        const val hero_dawn_v3 = 543
        const val hero_warlock_v2 = 544
        const val hero_warlock_v3 = 545
        const val hero_mecha_v2 = 546
        const val hero_mecha_v3 = 547
        const val hero_glacier_v2 = 548
        const val hero_glacier_v3 = 549
        const val hero_storm_v2 = 550
        const val hero_storm_v3 = 551
        const val weapon_bat_v2 = 552
        const val weapon_bat_v3 = 553
        const val weapon_slingshot_v2 = 554
        const val weapon_slingshot_v3 = 555
        const val weapon_aura_v2 = 556
        const val weapon_aura_v3 = 557
        const val weapon_boomerang_v2 = 558
        const val weapon_boomerang_v3 = 559
        const val weapon_shotgun_v2 = 560
        const val weapon_shotgun_v3 = 561
        const val weapon_lightning_v2 = 562
        const val weapon_lightning_v3 = 563
        const val weapon_firewand_v2 = 564
        const val weapon_firewand_v3 = 565
        const val weapon_saw_v2 = 566
        const val weapon_saw_v3 = 567
        const val weapon_spear_v2 = 568
        const val weapon_spear_v3 = 569
        const val weapon_frost_staff_v2 = 570
        const val weapon_frost_staff_v3 = 571
        const val weapon_scythe_v2 = 572
        const val weapon_scythe_v3 = 573
        const val weapon_chakram_v2 = 574
        const val weapon_chakram_v3 = 575
        const val weapon_crossbow_v2 = 576
        const val weapon_crossbow_v3 = 577
        const val weapon_hammer_v2 = 578
        const val weapon_hammer_v3 = 579
        const val weapon_poison_flask_v2 = 580
        const val weapon_poison_flask_v3 = 581
        const val weapon_dagger_v2 = 582
        const val weapon_dagger_v3 = 583
        const val weapon_laser_beam_v2 = 584
        const val weapon_laser_beam_v3 = 585
        const val weapon_meteor_rod_v2 = 586
        const val weapon_meteor_rod_v3 = 587
        const val weapon_whip_v2 = 588
        const val weapon_whip_v3 = 589
        const val weapon_shuriken_v2 = 590
        const val weapon_shuriken_v3 = 591
        const val weapon_shield_bash_v2 = 592
        const val weapon_shield_bash_v3 = 593
        const val weapon_cannon_v2 = 594
        const val weapon_cannon_v3 = 595
        const val weapon_katana_v2 = 596
        const val weapon_katana_v3 = 597
        const val weapon_solar_orb_v2 = 598
        const val weapon_solar_orb_v3 = 599
        const val weapon_void_tome_v2 = 600
        const val weapon_void_tome_v3 = 601
        const val weapon_drill_v2 = 602
        const val weapon_drill_v3 = 603
        const val weapon_ice_lance_v2 = 604
        const val weapon_ice_lance_v3 = 605
        const val weapon_thunder_axe_v2 = 606
        const val weapon_thunder_axe_v3 = 607
        const val relic_phoenix_v2 = 608
        const val relic_phoenix_v3 = 609
        const val relic_storm_heart_v2 = 610
        const val relic_storm_heart_v3 = 611
        const val relic_frost_ring_v2 = 612
        const val relic_frost_ring_v3 = 613
        const val relic_thorns_v2 = 614
        const val relic_thorns_v3 = 615
        const val relic_chalice_v2 = 616
        const val relic_chalice_v3 = 617
        const val relic_idol_v2 = 618
        const val relic_idol_v3 = 619
        const val relic_overclock_v2 = 620
        const val relic_overclock_v3 = 621
        const val relic_meteor_totem_v2 = 622
        const val relic_meteor_totem_v3 = 623
        const val relic_titan_knuckle_v2 = 624
        const val relic_titan_knuckle_v3 = 625
        const val relic_clover_v2 = 626
        const val relic_clover_v3 = 627
        const val relic_hourglass_v2 = 628
        const val relic_hourglass_v3 = 629
        const val relic_golden_crown_v2 = 630
        const val relic_golden_crown_v3 = 631
        const val relic_blood_fang_v2 = 632
        const val relic_blood_fang_v3 = 633
        const val relic_wind_anklet_v2 = 634
        const val relic_wind_anklet_v3 = 635
        const val relic_venom_vial_v2 = 636
        const val relic_venom_vial_v3 = 637
        const val relic_mirror_prism_v2 = 638
        const val relic_mirror_prism_v3 = 639
        const val relic_war_drum_v2 = 640
        const val relic_war_drum_v3 = 641
        const val relic_aegis_core_v2 = 642
        const val relic_aegis_core_v3 = 643
        const val relic_ember_boots_v2 = 644
        const val relic_ember_boots_v3 = 645
        const val relic_gravity_well_v2 = 646
        const val relic_gravity_well_v3 = 647
        const val relic_scholar_tome_v2 = 648
        const val relic_scholar_tome_v3 = 649
        const val relic_medkit_v2 = 650
        const val relic_medkit_v3 = 651
        const val relic_golden_dice_v2 = 652
        const val relic_golden_dice_v3 = 653
        const val relic_sun_dial_v2 = 654
        const val relic_sun_dial_v3 = 655
        internal val paths: Map<Int, List<String>> = mapOf(
            ic_nexi_fg to listOf("images/ic_nexi_fg.jpg", "ic_nexi_fg.jpg"),
            img_nexi_banner to listOf("images/img_nexi_banner.jpg", "img_nexi_banner.jpg"),
            img_nexi_battle_loop to listOf("img_nexi_battle_loop.jpg", "images/img_nexi_battle_loop.jpg", "images/img_nexi_banner.jpg"),
            img_nexi_epic_battle_1798384561242 to listOf("img_nexi_epic_battle_1798384561242.jpg", "images/img_nexi_banner.jpg"),
            hero_nexi to listOf("hero_nexi.jpg"),
            hero_spud to listOf("hero_spud.jpg"),
            hero_calcium to listOf("hero_calcium.jpg"),
            hero_megachad to listOf("hero_megachad.jpg"),
            hero_fox to listOf("hero_fox.jpg"),
            hero_amog to listOf("hero_amog.jpg"),
            hero_valkyrie to listOf("hero_valkyrie.jpg"),
            hero_frostbit to listOf("hero_frostbit.jpg"),
            hero_reaper to listOf("hero_reaper.jpg"),
            hero_solaris to listOf("hero_solaris.jpg"),
            hero_archer to listOf("hero_archer.jpg"),
            hero_titan to listOf("hero_titan.jpg"),
            hero_alchemist to listOf("hero_alchemist.jpg"),
            hero_rogue to listOf("hero_rogue.jpg"),
            hero_prism to listOf("hero_prism.jpg"),
            hero_astral to listOf("hero_astral.jpg"),
            hero_pyro to listOf("hero_pyro.jpg"),
            hero_shinobi to listOf("hero_shinobi.jpg"),
            hero_warden to listOf("hero_warden.jpg"),
            hero_corsair to listOf("hero_corsair.jpg"),
            hero_samurai to listOf("hero_samurai.jpg"),
            hero_dawn to listOf("hero_dawn.jpg"),
            hero_warlock to listOf("hero_warlock.jpg"),
            hero_mecha to listOf("hero_mecha.jpg"),
            hero_glacier to listOf("hero_glacier.jpg"),
            hero_storm to listOf("hero_storm.jpg"),
            weapon_bat to listOf("weapon_bat.jpg"),
            weapon_slingshot to listOf("weapon_slingshot.jpg"),
            weapon_aura to listOf("weapon_aura.jpg"),
            weapon_boomerang to listOf("weapon_boomerang.jpg"),
            weapon_shotgun to listOf("weapon_shotgun.jpg"),
            weapon_lightning to listOf("weapon_lightning.jpg"),
            weapon_firewand to listOf("weapon_firewand.jpg"),
            weapon_saw to listOf("weapon_saw.jpg"),
            weapon_spear to listOf("weapon_spear.jpg"),
            weapon_frost_staff to listOf("weapon_frost_staff.jpg"),
            weapon_scythe to listOf("weapon_scythe.jpg"),
            weapon_chakram to listOf("weapon_chakram.jpg"),
            weapon_crossbow to listOf("weapon_crossbow.jpg"),
            weapon_hammer to listOf("weapon_hammer.jpg"),
            weapon_poison_flask to listOf("weapon_poison_flask.jpg"),
            weapon_dagger to listOf("weapon_dagger.jpg"),
            weapon_laser_beam to listOf("weapon_laser_beam.jpg"),
            weapon_meteor_rod to listOf("weapon_meteor_rod.jpg"),
            weapon_whip to listOf("weapon_whip.jpg"),
            weapon_shuriken to listOf("weapon_shuriken.jpg"),
            weapon_shield_bash to listOf("weapon_shield_bash.jpg"),
            weapon_cannon to listOf("weapon_cannon.jpg"),
            weapon_katana to listOf("weapon_katana.jpg"),
            weapon_solar_orb to listOf("weapon_solar_orb.jpg"),
            weapon_void_tome to listOf("weapon_void_tome.jpg"),
            weapon_drill to listOf("weapon_drill.jpg"),
            weapon_ice_lance to listOf("weapon_ice_lance.jpg"),
            weapon_thunder_axe to listOf("weapon_thunder_axe.jpg"),
            relic_phoenix to listOf("relic_phoenix.jpg"),
            relic_storm_heart to listOf("relic_storm_heart.jpg"),
            relic_frost_ring to listOf("relic_frost_ring.jpg"),
            relic_thorns to listOf("relic_thorns.jpg"),
            relic_chalice to listOf("relic_chalice.jpg"),
            relic_idol to listOf("relic_idol.jpg"),
            relic_overclock to listOf("relic_overclock.jpg"),
            relic_meteor_totem to listOf("relic_meteor_totem.jpg"),
            relic_titan_knuckle to listOf("relic_titan_knuckle.jpg"),
            relic_clover to listOf("relic_clover.jpg"),
            relic_hourglass to listOf("relic_hourglass.jpg"),
            relic_golden_crown to listOf("relic_golden_crown.jpg"),
            relic_blood_fang to listOf("relic_blood_fang.jpg"),
            relic_wind_anklet to listOf("relic_wind_anklet.jpg"),
            relic_venom_vial to listOf("relic_venom_vial.jpg"),
            relic_mirror_prism to listOf("relic_mirror_prism.jpg"),
            relic_war_drum to listOf("relic_war_drum.jpg"),
            relic_aegis_core to listOf("relic_aegis_core.jpg"),
            relic_ember_boots to listOf("relic_ember_boots.jpg"),
            relic_gravity_well to listOf("relic_gravity_well.jpg"),
            relic_scholar_tome to listOf("relic_scholar_tome.jpg"),
            relic_medkit to listOf("relic_medkit.jpg"),
            relic_golden_dice to listOf("relic_golden_dice.jpg"),
            relic_sun_dial to listOf("relic_sun_dial.jpg"),
            hero_nexi_v2 to listOf("hero_nexi_v2.jpg"),
            hero_nexi_v3 to listOf("hero_nexi_v3.jpg"),
            hero_spud_v2 to listOf("hero_spud_v2.jpg"),
            hero_spud_v3 to listOf("hero_spud_v3.jpg"),
            hero_calcium_v2 to listOf("hero_calcium_v2.jpg"),
            hero_calcium_v3 to listOf("hero_calcium_v3.jpg"),
            hero_megachad_v2 to listOf("hero_megachad_v2.jpg"),
            hero_megachad_v3 to listOf("hero_megachad_v3.jpg"),
            hero_fox_v2 to listOf("hero_fox_v2.jpg"),
            hero_fox_v3 to listOf("hero_fox_v3.jpg"),
            hero_amog_v2 to listOf("hero_amog_v2.jpg"),
            hero_amog_v3 to listOf("hero_amog_v3.jpg"),
            hero_valkyrie_v2 to listOf("hero_valkyrie_v2.jpg"),
            hero_valkyrie_v3 to listOf("hero_valkyrie_v3.jpg"),
            hero_frostbit_v2 to listOf("hero_frostbit_v2.jpg"),
            hero_frostbit_v3 to listOf("hero_frostbit_v3.jpg"),
            hero_reaper_v2 to listOf("hero_reaper_v2.jpg"),
            hero_reaper_v3 to listOf("hero_reaper_v3.jpg"),
            hero_solaris_v2 to listOf("hero_solaris_v2.jpg"),
            hero_solaris_v3 to listOf("hero_solaris_v3.jpg"),
            hero_archer_v2 to listOf("hero_archer_v2.jpg"),
            hero_archer_v3 to listOf("hero_archer_v3.jpg"),
            hero_titan_v2 to listOf("hero_titan_v2.jpg"),
            hero_titan_v3 to listOf("hero_titan_v3.jpg"),
            hero_alchemist_v2 to listOf("hero_alchemist_v2.jpg"),
            hero_alchemist_v3 to listOf("hero_alchemist_v3.jpg"),
            hero_rogue_v2 to listOf("hero_rogue_v2.jpg"),
            hero_rogue_v3 to listOf("hero_rogue_v3.jpg"),
            hero_prism_v2 to listOf("hero_prism_v2.jpg"),
            hero_prism_v3 to listOf("hero_prism_v3.jpg"),
            hero_astral_v2 to listOf("hero_astral_v2.jpg"),
            hero_astral_v3 to listOf("hero_astral_v3.jpg"),
            hero_pyro_v2 to listOf("hero_pyro_v2.jpg"),
            hero_pyro_v3 to listOf("hero_pyro_v3.jpg"),
            hero_shinobi_v2 to listOf("hero_shinobi_v2.jpg"),
            hero_shinobi_v3 to listOf("hero_shinobi_v3.jpg"),
            hero_warden_v2 to listOf("hero_warden_v2.jpg"),
            hero_warden_v3 to listOf("hero_warden_v3.jpg"),
            hero_corsair_v2 to listOf("hero_corsair_v2.jpg"),
            hero_corsair_v3 to listOf("hero_corsair_v3.jpg"),
            hero_samurai_v2 to listOf("hero_samurai_v2.jpg"),
            hero_samurai_v3 to listOf("hero_samurai_v3.jpg"),
            hero_dawn_v2 to listOf("hero_dawn_v2.jpg"),
            hero_dawn_v3 to listOf("hero_dawn_v3.jpg"),
            hero_warlock_v2 to listOf("hero_warlock_v2.jpg"),
            hero_warlock_v3 to listOf("hero_warlock_v3.jpg"),
            hero_mecha_v2 to listOf("hero_mecha_v2.jpg"),
            hero_mecha_v3 to listOf("hero_mecha_v3.jpg"),
            hero_glacier_v2 to listOf("hero_glacier_v2.jpg"),
            hero_glacier_v3 to listOf("hero_glacier_v3.jpg"),
            hero_storm_v2 to listOf("hero_storm_v2.jpg"),
            hero_storm_v3 to listOf("hero_storm_v3.jpg"),
            weapon_bat_v2 to listOf("weapon_bat_v2.jpg"),
            weapon_bat_v3 to listOf("weapon_bat_v3.jpg"),
            weapon_slingshot_v2 to listOf("weapon_slingshot_v2.jpg"),
            weapon_slingshot_v3 to listOf("weapon_slingshot_v3.jpg"),
            weapon_aura_v2 to listOf("weapon_aura_v2.jpg"),
            weapon_aura_v3 to listOf("weapon_aura_v3.jpg"),
            weapon_boomerang_v2 to listOf("weapon_boomerang_v2.jpg"),
            weapon_boomerang_v3 to listOf("weapon_boomerang_v3.jpg"),
            weapon_shotgun_v2 to listOf("weapon_shotgun_v2.jpg"),
            weapon_shotgun_v3 to listOf("weapon_shotgun_v3.jpg"),
            weapon_lightning_v2 to listOf("weapon_lightning_v2.jpg"),
            weapon_lightning_v3 to listOf("weapon_lightning_v3.jpg"),
            weapon_firewand_v2 to listOf("weapon_firewand_v2.jpg"),
            weapon_firewand_v3 to listOf("weapon_firewand_v3.jpg"),
            weapon_saw_v2 to listOf("weapon_saw_v2.jpg"),
            weapon_saw_v3 to listOf("weapon_saw_v3.jpg"),
            weapon_spear_v2 to listOf("weapon_spear_v2.jpg"),
            weapon_spear_v3 to listOf("weapon_spear_v3.jpg"),
            weapon_frost_staff_v2 to listOf("weapon_frost_staff_v2.jpg"),
            weapon_frost_staff_v3 to listOf("weapon_frost_staff_v3.jpg"),
            weapon_scythe_v2 to listOf("weapon_scythe_v2.jpg"),
            weapon_scythe_v3 to listOf("weapon_scythe_v3.jpg"),
            weapon_chakram_v2 to listOf("weapon_chakram_v2.jpg"),
            weapon_chakram_v3 to listOf("weapon_chakram_v3.jpg"),
            weapon_crossbow_v2 to listOf("weapon_crossbow_v2.jpg"),
            weapon_crossbow_v3 to listOf("weapon_crossbow_v3.jpg"),
            weapon_hammer_v2 to listOf("weapon_hammer_v2.jpg"),
            weapon_hammer_v3 to listOf("weapon_hammer_v3.jpg"),
            weapon_poison_flask_v2 to listOf("weapon_poison_flask_v2.jpg"),
            weapon_poison_flask_v3 to listOf("weapon_poison_flask_v3.jpg"),
            weapon_dagger_v2 to listOf("weapon_dagger_v2.jpg"),
            weapon_dagger_v3 to listOf("weapon_dagger_v3.jpg"),
            weapon_laser_beam_v2 to listOf("weapon_laser_beam_v2.jpg"),
            weapon_laser_beam_v3 to listOf("weapon_laser_beam_v3.jpg"),
            weapon_meteor_rod_v2 to listOf("weapon_meteor_rod_v2.jpg"),
            weapon_meteor_rod_v3 to listOf("weapon_meteor_rod_v3.jpg"),
            weapon_whip_v2 to listOf("weapon_whip_v2.jpg"),
            weapon_whip_v3 to listOf("weapon_whip_v3.jpg"),
            weapon_shuriken_v2 to listOf("weapon_shuriken_v2.jpg"),
            weapon_shuriken_v3 to listOf("weapon_shuriken_v3.jpg"),
            weapon_shield_bash_v2 to listOf("weapon_shield_bash_v2.jpg"),
            weapon_shield_bash_v3 to listOf("weapon_shield_bash_v3.jpg"),
            weapon_cannon_v2 to listOf("weapon_cannon_v2.jpg"),
            weapon_cannon_v3 to listOf("weapon_cannon_v3.jpg"),
            weapon_katana_v2 to listOf("weapon_katana_v2.jpg"),
            weapon_katana_v3 to listOf("weapon_katana_v3.jpg"),
            weapon_solar_orb_v2 to listOf("weapon_solar_orb_v2.jpg"),
            weapon_solar_orb_v3 to listOf("weapon_solar_orb_v3.jpg"),
            weapon_void_tome_v2 to listOf("weapon_void_tome_v2.jpg"),
            weapon_void_tome_v3 to listOf("weapon_void_tome_v3.jpg"),
            weapon_drill_v2 to listOf("weapon_drill_v2.jpg"),
            weapon_drill_v3 to listOf("weapon_drill_v3.jpg"),
            weapon_ice_lance_v2 to listOf("weapon_ice_lance_v2.jpg"),
            weapon_ice_lance_v3 to listOf("weapon_ice_lance_v3.jpg"),
            weapon_thunder_axe_v2 to listOf("weapon_thunder_axe_v2.jpg"),
            weapon_thunder_axe_v3 to listOf("weapon_thunder_axe_v3.jpg"),
            relic_phoenix_v2 to listOf("relic_phoenix_v2.jpg"),
            relic_phoenix_v3 to listOf("relic_phoenix_v3.jpg"),
            relic_storm_heart_v2 to listOf("relic_storm_heart_v2.jpg"),
            relic_storm_heart_v3 to listOf("relic_storm_heart_v3.jpg"),
            relic_frost_ring_v2 to listOf("relic_frost_ring_v2.jpg"),
            relic_frost_ring_v3 to listOf("relic_frost_ring_v3.jpg"),
            relic_thorns_v2 to listOf("relic_thorns_v2.jpg"),
            relic_thorns_v3 to listOf("relic_thorns_v3.jpg"),
            relic_chalice_v2 to listOf("relic_chalice_v2.jpg"),
            relic_chalice_v3 to listOf("relic_chalice_v3.jpg"),
            relic_idol_v2 to listOf("relic_idol_v2.jpg"),
            relic_idol_v3 to listOf("relic_idol_v3.jpg"),
            relic_overclock_v2 to listOf("relic_overclock_v2.jpg"),
            relic_overclock_v3 to listOf("relic_overclock_v3.jpg"),
            relic_meteor_totem_v2 to listOf("relic_meteor_totem_v2.jpg"),
            relic_meteor_totem_v3 to listOf("relic_meteor_totem_v3.jpg"),
            relic_titan_knuckle_v2 to listOf("relic_titan_knuckle_v2.jpg"),
            relic_titan_knuckle_v3 to listOf("relic_titan_knuckle_v3.jpg"),
            relic_clover_v2 to listOf("relic_clover_v2.jpg"),
            relic_clover_v3 to listOf("relic_clover_v3.jpg"),
            relic_hourglass_v2 to listOf("relic_hourglass_v2.jpg"),
            relic_hourglass_v3 to listOf("relic_hourglass_v3.jpg"),
            relic_golden_crown_v2 to listOf("relic_golden_crown_v2.jpg"),
            relic_golden_crown_v3 to listOf("relic_golden_crown_v3.jpg"),
            relic_blood_fang_v2 to listOf("relic_blood_fang_v2.jpg"),
            relic_blood_fang_v3 to listOf("relic_blood_fang_v3.jpg"),
            relic_wind_anklet_v2 to listOf("relic_wind_anklet_v2.jpg"),
            relic_wind_anklet_v3 to listOf("relic_wind_anklet_v3.jpg"),
            relic_venom_vial_v2 to listOf("relic_venom_vial_v2.jpg"),
            relic_venom_vial_v3 to listOf("relic_venom_vial_v3.jpg"),
            relic_mirror_prism_v2 to listOf("relic_mirror_prism_v2.jpg"),
            relic_mirror_prism_v3 to listOf("relic_mirror_prism_v3.jpg"),
            relic_war_drum_v2 to listOf("relic_war_drum_v2.jpg"),
            relic_war_drum_v3 to listOf("relic_war_drum_v3.jpg"),
            relic_aegis_core_v2 to listOf("relic_aegis_core_v2.jpg"),
            relic_aegis_core_v3 to listOf("relic_aegis_core_v3.jpg"),
            relic_ember_boots_v2 to listOf("relic_ember_boots_v2.jpg"),
            relic_ember_boots_v3 to listOf("relic_ember_boots_v3.jpg"),
            relic_gravity_well_v2 to listOf("relic_gravity_well_v2.jpg"),
            relic_gravity_well_v3 to listOf("relic_gravity_well_v3.jpg"),
            relic_scholar_tome_v2 to listOf("relic_scholar_tome_v2.jpg"),
            relic_scholar_tome_v3 to listOf("relic_scholar_tome_v3.jpg"),
            relic_medkit_v2 to listOf("relic_medkit_v2.jpg"),
            relic_medkit_v3 to listOf("relic_medkit_v3.jpg"),
            relic_golden_dice_v2 to listOf("relic_golden_dice_v2.jpg"),
            relic_golden_dice_v3 to listOf("relic_golden_dice_v3.jpg"),
            relic_sun_dial_v2 to listOf("relic_sun_dial_v2.jpg"),
            relic_sun_dial_v3 to listOf("relic_sun_dial_v3.jpg"),

        )
    }
}
