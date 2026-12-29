package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerRecords
import com.example.game.GameCatalog
import com.example.game.HeroType
import com.example.game.RelicDef
import com.example.game.WeaponType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NexiCyanDark
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfacePlum
import com.example.ui.theme.SurfacePlumElevated
import kotlin.math.roundToInt

@Composable
fun TitleShopArea(
    activeTab: Int,
    onSelectTab: (Int) -> Unit,
    selectedHero: HeroType,
    records: PlayerRecords,
    lootBoxCost: Int,
    onSelectHero: (HeroType) -> Unit,
    onOpenLootBox: () -> Unit,
    onUnlockRelic: (RelicDef) -> Unit,
    onBuyMetaUpgrade: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalHeroUpgrades = HeroType.entries.sumOf { records.heroUpgradeLevel(it.name) }
    val maxHeroUpgrades = HeroType.entries.size * GameCatalog.MAX_HERO_STAT_LEVEL

    Column(modifier = modifier) {
        // Shop header summary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "SHOP",
                    color = AmberGold,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        letterSpacing = 2.sp,
                    ),
                )
                Text(
                    text = "Heroes ${records.unlockedHeroes.size}/${HeroType.entries.size} • " +
                        "Weapons ${records.unlockedWeapons.size}/${WeaponType.entries.size} • " +
                        "Stat Lv $totalHeroUpgrades/$maxHeroUpgrades",
                    color = CreamMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Scrollable 6-tab bar (Loot Box leads!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ShopTabChip("Loot Box", activeTab == 0, { onSelectTab(0) }, "tab_loot_box", AmberGold)
            ShopTabChip("Champions", activeTab == 1, { onSelectTab(1) }, "tab_heroes")
            ShopTabChip("Weapons", activeTab == 2, { onSelectTab(2) }, "tab_weapons")
            ShopTabChip("Relics", activeTab == 3, { onSelectTab(3) }, "tab_relics")
            ShopTabChip("Upgrades", activeTab == 4, { onSelectTab(4) }, "tab_upgrades")
            ShopTabChip(
                "Trophies (${records.trophies.size}/${GameCatalog.trophies.size})",
                activeTab == 5,
                { onSelectTab(5) },
                "tab_trophies",
            )
        }

        Spacer(Modifier.height(10.dp))

        // Scrollable catalog list
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (activeTab) {
                0 -> {
                    LootBoxShopPanel(
                        records = records,
                        cost = lootBoxCost,
                        onOpenLootBox = onOpenLootBox,
                    )
                }

                1 -> {
                    HeroType.entries.forEach { hero ->
                        val unlocked = hero.name in records.unlockedHeroes
                        val upgLevel = records.heroUpgradeLevel(hero.name)
                        ShopHeroRowCard(
                            hero = hero,
                            upgradeLevel = upgLevel,
                            selected = unlocked && hero == selectedHero,
                            unlocked = unlocked,
                            onSelect = { onSelectHero(hero) },
                            onGoToLootBox = { onSelectTab(0) },
                        )
                    }
                }

                2 -> {
                    WeaponType.entries.forEach { weapon ->
                        val unlocked = weapon.name in records.unlockedWeapons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weapon_card_${weapon.name.lowercase()}")
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (unlocked) SurfacePlumElevated.copy(alpha = 0.94f) else SurfacePlum.copy(alpha = 0.80f))
                                .border(2.dp, if (unlocked) Color(weapon.accentHex) else InkDark, RoundedCornerShape(14.dp))
                                .clickable(enabled = !unlocked) { onSelectTab(0) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WeaponGlyphBadge(type = weapon, borderColor = if (unlocked) Color(weapon.accentHex) else InkDark)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = weapon.displayName,
                                        color = if (unlocked) CreamParchment else CreamMuted,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold),
                                    )
                                    RarityPill(weapon.tag, Color(weapon.accentHex))
                                }
                                Text(
                                    text = "${weapon.desc} • ${weapon.dmg.toInt()} DMG",
                                    color = CreamMuted,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (unlocked) {
                                Text("OWNED", color = LimeXp, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp))
                            } else {
                                LootBoxTagPill(onClick = { onSelectTab(0) }, tag = "goto_loot_weapon_${weapon.name.lowercase()}")
                            }
                        }
                    }
                }

                3 -> {
                    GameCatalog.allRelics.forEach { relic ->
                        val unlocked = relic.id in records.unlockedRelics
                        val affordable = !unlocked && records.silver >= relic.unlockCost
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("relic_unlock_card_${relic.id}")
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (unlocked) SurfacePlumElevated.copy(alpha = 0.94f) else SurfacePlum.copy(alpha = 0.80f))
                                .border(2.dp, if (unlocked) Color(relic.colorHex) else InkDark, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RelicBadge(relic = relic, modifier = Modifier.size(40.dp), iconSize = 22.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = relic.name,
                                        color = if (unlocked) CreamParchment else CreamMuted,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    RarityPill(relic.rarity.label, relic.rarity.color)
                                }
                                Text(
                                    text = relic.desc,
                                    color = CreamMuted,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (unlocked) {
                                Text("OWNED", color = LimeXp, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp))
                            } else {
                                ComicButton(
                                    text = "${relic.unlockCost}",
                                    onClick = { onUnlockRelic(relic) },
                                    enabled = affordable,
                                    icon = Icons.Rounded.Lock,
                                    containerColor = AmberGold,
                                    shadowColor = AmberGoldDark,
                                    height = 48.dp,
                                    tag = "unlock_relic_${relic.id}",
                                    modifier = Modifier.width(88.dp),
                                )
                            }
                        }
                    }
                }

                4 -> {
                    GameCatalog.metaUpgrades.forEach { upg ->
                        val lvl = when (upg.id) {
                            "hp" -> records.metaHp
                            "dmg" -> records.metaDmg
                            "spd" -> records.metaSpd
                            else -> records.metaGold
                        }
                        val maxed = lvl >= upg.maxLevel
                        val cost = upg.baseCost * (lvl + 1)
                        val affordable = !maxed && records.silver >= cost
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfacePlum.copy(alpha = 0.94f))
                                .border(2.dp, if (affordable) NexiCyan else InkDark, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfacePlumElevated),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(upgradeIcon(upg.id), contentDescription = upg.name, tint = NexiCyan)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${upg.name}  Lv $lvl/${upg.maxLevel}",
                                        color = CreamParchment,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    )
                                    Text(
                                        text = upg.desc,
                                        color = CreamMuted,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    )
                                }
                            }
                            ComicButton(
                                text = if (maxed) "MAX" else "$cost",
                                onClick = { onBuyMetaUpgrade(upg.id) },
                                enabled = affordable,
                                containerColor = NexiCyan,
                                shadowColor = NexiCyanDark,
                                height = 48.dp,
                                tag = "buy_meta_${upg.id}",
                                modifier = Modifier.width(86.dp),
                            )
                        }
                    }
                }

                else -> {
                    GameCatalog.trophies.forEach { t ->
                        val unlocked = t.id in records.trophies
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (unlocked) SurfacePlumElevated.copy(alpha = 0.95f)
                                    else SurfacePlum.copy(alpha = 0.72f),
                                )
                                .border(2.dp, if (unlocked) AmberGold else InkDark, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = t.name,
                                tint = if (unlocked) AmberGold else CreamMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t.name,
                                    color = if (unlocked) CreamParchment else CreamMuted,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                )
                                Text(
                                    text = t.desc,
                                    color = CreamMuted,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                )
                            }
                            Text(
                                text = if (unlocked) "EARNED" else "+${t.rewardSilver}",
                                color = if (unlocked) LimeXp else AmberGold,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LootBoxShopPanel(
    records: PlayerRecords,
    cost: Int,
    onOpenLootBox: () -> Unit,
) {
    val lockedHeroesCount = HeroType.entries.count { it.name !in records.unlockedHeroes }
    val lockedWeaponsCount = WeaponType.entries.count { it.name !in records.unlockedWeapons }
    val upgradeableHeroesCount = HeroType.entries.count {
        it.name in records.unlockedHeroes && records.heroUpgradeLevel(it.name) < GameCatalog.MAX_HERO_STAT_LEVEL
    }
    val allHeroesUnlocked = lockedHeroesCount == 0
    val allMaxed = allHeroesUnlocked && lockedWeaponsCount == 0 && upgradeableHeroesCount == 0
    val canAfford = !allMaxed && records.silver >= cost

    val primaryAccent = if (allHeroesUnlocked) LimeXp else AmberGold
    val secondaryAccent = if (allHeroesUnlocked) NexiCyan else Color(0xFF818CF8)

    val inf = rememberInfiniteTransition(label = "loot_panel_float")
    val bobY by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "crate_bob",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(GlassPanelElevated.copy(alpha = 0.94f), GlassDeep.copy(alpha = 0.96f)),
                ),
            )
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(listOf(primaryAccent.copy(alpha = 0.85f), GlassBorder, secondaryAccent.copy(alpha = 0.65f))),
                shape = RoundedCornerShape(22.dp),
            )
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag("loot_box_panel"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Mode Header Pill
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(primaryAccent.copy(alpha = 0.16f))
                .border(1.dp, primaryAccent.copy(alpha = 0.6f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (allHeroesUnlocked) Icons.Rounded.Upgrade else Icons.Rounded.CardGiftcard,
                contentDescription = null,
                tint = primaryAccent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = when {
                    allMaxed -> "ALL UNLOCKED & MAXED"
                    allHeroesUnlocked -> "ALL CHAMPIONS UNLOCKED"
                    else -> "RANDOM UNLOCK CRATE"
                },
                color = lighten(primaryAccent, 0.25f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    fontSize = 10.sp,
                ),
            )
        }

        Spacer(Modifier.height(10.dp))

        // Floating animated crate visual
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center,
        ) {
            LootCrateCanvas(
                accent = primaryAccent,
                secondaryAccent = secondaryAccent,
                modifier = Modifier
                    .size(160.dp)
                    .offset(y = bobY.dp),
            )
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = if (allHeroesUnlocked) "CHAMPION UPGRADE BOX" else "MYSTERY LOOT BOX",
            color = CreamParchment,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                fontSize = 20.sp,
            ),
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = when {
                allMaxed -> "You unlocked every champion, weapon, and max base stat level!"
                allHeroesUnlocked -> "Boosts a random champion's base stats permanently (+${GameCatalog.HERO_UPGRADE_HP_PCT}% HP, +${GameCatalog.HERO_UPGRADE_DMG_PCT}% DMG, +${GameCatalog.HERO_UPGRADE_SPD_PCT}% SPD, +${GameCatalog.HERO_UPGRADE_ATK_PCT}% ATK)."
                else -> "Unlocks a random locked champion or weapon. Once all champions are unlocked, boxes upgrade their base stats!"
            },
            color = CreamMuted,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )

        Spacer(Modifier.height(12.dp))

        // Live Odds Chips
        if (!allMaxed) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                when {
                    !allHeroesUnlocked && lockedWeaponsCount > 0 -> {
                        LootOddsPill("55% CHAMPION", "$lockedHeroesCount left", AmberGold)
                        LootOddsPill("45% WEAPON", "$lockedWeaponsCount left", NexiCyan)
                    }
                    !allHeroesUnlocked -> {
                        LootOddsPill("100% CHAMPION", "$lockedHeroesCount left", AmberGold)
                    }
                    lockedWeaponsCount > 0 && upgradeableHeroesCount > 0 -> {
                        LootOddsPill("75% STAT UPGRADE", "$upgradeableHeroesCount heroes", LimeXp)
                        LootOddsPill("25% WEAPON", "$lockedWeaponsCount left", NexiCyan)
                    }
                    upgradeableHeroesCount > 0 -> {
                        LootOddsPill("100% STAT UPGRADE", "$upgradeableHeroesCount heroes", LimeXp)
                    }
                    else -> {
                        LootOddsPill("100% WEAPON", "$lockedWeaponsCount left", NexiCyan)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Open Box Primary Button
        ComicButton(
            text = when {
                allMaxed -> "ALL MAXED"
                else -> "OPEN BOX • $cost SILVER"
            },
            onClick = onOpenLootBox,
            enabled = canAfford,
            icon = if (allMaxed) Icons.Rounded.CheckCircle else Icons.Rounded.Diamond,
            containerColor = if (allHeroesUnlocked) LimeXp else AmberGold,
            shadowColor = if (allHeroesUnlocked) Color(0xFF1CA660) else AmberGoldDark,
            height = 54.dp,
            tag = "open_loot_box_button",
            modifier = Modifier.fillMaxWidth(),
        )

        if (!allMaxed && !canAfford) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Need ${cost - records.silver} more Silver",
                color = CreamMuted.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    // Compact collection progress summary card
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfacePlum.copy(alpha = 0.88f))
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CollectionMiniCounter(
            label = "CHAMPIONS",
            value = "${records.unlockedHeroes.size}/${HeroType.entries.size}",
            accent = AmberGold,
        )
        CollectionMiniCounter(
            label = "WEAPONS",
            value = "${records.unlockedWeapons.size}/${WeaponType.entries.size}",
            accent = NexiCyan,
        )
        CollectionMiniCounter(
            label = "STAT UPGRADES",
            value = "${HeroType.entries.sumOf { records.heroUpgradeLevel(it.name) }}",
            accent = LimeXp,
        )
    }
}

@Composable
private fun LootOddsPill(
    title: String,
    subtitle: String,
    accent: Color,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            color = lighten(accent, 0.25f),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp),
        )
        Text(
            text = subtitle,
            color = CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
        )
    }
}

@Composable
private fun CollectionMiniCounter(
    label: String,
    value: String,
    accent: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = accent,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum",
            ),
        )
        Text(
            text = label,
            color = CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
        )
    }
}

@Composable
private fun LootBoxTagPill(
    onClick: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AmberGold.copy(alpha = 0.14f))
                .border(1.dp, AmberGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Rounded.CardGiftcard, contentDescription = "Open Loot Box", tint = AmberGold, modifier = Modifier.size(13.dp))
            Text(
                text = "LOOT BOX",
                color = AmberGold,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ShopTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    activeColor: Color = NexiCyan,
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SurfacePlumElevated else SurfacePlum.copy(alpha = 0.85f))
            .border(2.dp, if (selected) activeColor else InkDark, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) activeColor else CreamMuted,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ShopHeroRowCard(
    hero: HeroType,
    upgradeLevel: Int,
    selected: Boolean,
    unlocked: Boolean,
    onSelect: () -> Unit,
    onGoToLootBox: () -> Unit,
) {
    val border = if (selected) Color(hero.accentColor) else InkDark
    val upgStats = GameCatalog.heroUpgradedStats(hero, upgradeLevel)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_card_${hero.name.lowercase()}")
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    selected -> SurfacePlumElevated.copy(alpha = 0.96f)
                    unlocked -> SurfacePlum.copy(alpha = 0.92f)
                    else -> SurfacePlum.copy(alpha = 0.72f)
                },
            )
            .border(if (selected) 2.5.dp else 2.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = if (unlocked) onSelect else onGoToLootBox)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            HeroAvatarCanvas(hero = hero, modifier = Modifier.size(48.dp))
            if (!unlocked) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(InkDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = AmberGold, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = hero.displayName,
                    color = if (unlocked) CreamParchment else CreamMuted,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
                RarityPill(hero.title, Color(hero.accentColor))
                if (unlocked && upgradeLevel > 0) {
                    RarityPill("+$upgradeLevel", LimeXp)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (unlocked && upgradeLevel > 0) {
                    "HP ${upgStats.maxHp.roundToInt()} • ${GameCatalog.heroUpgradeSummary(upgradeLevel)}"
                } else {
                    hero.perkSummary
                },
                color = if (unlocked && upgradeLevel > 0) LimeXp.copy(alpha = 0.9f) else CreamMuted,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = upgradeIcon(hero.abilityIconKey),
                    contentDescription = hero.abilityName,
                    tint = Color(hero.abilityColorHex),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "${hero.abilityName}: ${hero.abilityDesc}",
                    color = Color(hero.abilityColorHex),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        if (!unlocked) {
            LootBoxTagPill(onClick = onGoToLootBox, tag = "goto_loot_hero_${hero.name.lowercase()}")
        } else if (selected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Equipped",
                tint = LimeXp,
                modifier = Modifier.size(22.dp),
            )
        } else if (hero.bonusStats.maxShield > 0) {
            Icon(Icons.Rounded.Shield, "Starts with shield", tint = NexiCyan, modifier = Modifier.size(18.dp))
        } else {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Owned",
                tint = CreamMuted.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
