package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerRecords
import com.example.game.DailyAndCodex
import com.example.game.DailyModifier
import com.example.game.DailyQuestDef
import com.example.game.GameCatalog
import com.example.game.HeroType
import com.example.game.WeaponElement
import com.example.game.WeaponType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.LimeXpDark
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfacePlum
import com.example.ui.theme.SurfacePlumElevated

@Composable
fun DailyQuestsDialog(
    records: PlayerRecords,
    dailyChallengeEnabled: Boolean,
    modifier: DailyModifier = DailyAndCodex.dailyModifierForDay(),
    quests: List<DailyQuestDef> = DailyAndCodex.dailyQuestsForDay(),
    onToggleDailyChallenge: () -> Unit,
    onClaimQuest: (DailyQuestDef) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val dayKey = DailyAndCodex.currentDayKey()
    val effectiveProgress = if (records.dailyDayKey == dayKey) records.dailyProgress else emptyMap()
    val effectiveClaimed = if (records.dailyDayKey == dayKey) records.dailyClaimedIds else emptySet()
    val modCol = Color(modifier.accentHex)
    val bonusPct = ((modifier.silverBonusMult - 1f) * 100f).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.86f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SurfacePlum)
                .border(2.5.dp, NexiCyan, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.TaskAlt, null, tint = NexiCyan, modifier = Modifier.size(22.dp))
                    Text(
                        text = "DAILY QUESTS",
                        color = CreamParchment,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).testTag("close_daily_quests"),
                ) {
                    Icon(Icons.Rounded.Close, "Close daily quests", tint = CreamMuted)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Daily Challenge Modifier Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(modCol.copy(alpha = 0.22f), SurfacePlumElevated),
                            ),
                        )
                        .border(
                            width = if (dailyChallengeEnabled) 2.5.dp else 1.5.dp,
                            color = if (dailyChallengeEnabled) modCol else modCol.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Bolt, null, tint = modCol, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "DAILY: ${modifier.label}",
                                    color = modCol,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                    ),
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = modifier.desc,
                                color = CreamParchment,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            )
                        }
                        RarityPill("+$bonusPct% SILVER", AmberGold)
                    }
                    ComicButton(
                        text = if (dailyChallengeEnabled) "CHALLENGE ACTIVE" else "ENABLE CHALLENGE",
                        onClick = onToggleDailyChallenge,
                        icon = if (dailyChallengeEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Bolt,
                        containerColor = if (dailyChallengeEnabled) LimeXp else modCol,
                        shadowColor = if (dailyChallengeEnabled) LimeXpDark else InkDark,
                        height = 48.dp,
                        tag = "daily_challenge_toggle",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 3 Daily Quest Rows
                quests.forEach { quest ->
                    val current = (effectiveProgress[quest.metric] ?: 0).coerceAtMost(quest.target)
                    val ratio = (current.toFloat() / quest.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val claimed = quest.id in effectiveClaimed
                    val completed = current >= quest.target

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfacePlumElevated)
                            .border(
                                1.8.dp,
                                when {
                                    claimed -> LimeXp.copy(alpha = 0.45f)
                                    completed -> AmberGold
                                    else -> InkDark
                                },
                                RoundedCornerShape(14.dp),
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = quest.title,
                                color = if (claimed) CreamMuted else CreamParchment,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(InkDark),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (current > 0) ratio.coerceAtLeast(0.05f) else 0f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (completed) LimeXp else NexiCyan),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$current / ${quest.target}",
                                    color = if (completed) LimeXp else CreamMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                                Text(
                                    text = "+${quest.rewardSilver} SILVER",
                                    color = AmberGold,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        when {
                            claimed -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(LimeXp.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = LimeXp, modifier = Modifier.size(16.dp))
                                    Text("DONE", color = LimeXp, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                            completed -> {
                                ComicButton(
                                    text = "CLAIM",
                                    onClick = { onClaimQuest(quest) },
                                    containerColor = AmberGold,
                                    shadowColor = AmberGoldDark,
                                    height = 48.dp,
                                    tag = "claim_quest_${quest.id}",
                                    modifier = Modifier.width(86.dp),
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(InkDark)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Text("IN PLAY", color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Elemental Synergies Cheat-Sheet
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(InkDark.copy(alpha = 0.72f))
                        .border(1.dp, NexiCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = AmberGold, modifier = Modifier.size(14.dp))
                        Text(
                            text = "ELEMENTAL SYNERGIES",
                            color = AmberGold,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                    SynergyRow("Frost + Shock", "SHATTER!", Color(0xFF38BDF8))
                    SynergyRow("Fire + Venom", "TOXIC BLAST!", Color(0xFF84CC16))
                    SynergyRow("Fire + Shock", "OVERLOAD!", Color(0xFFFF6B35))
                    SynergyRow("Void + Frost", "ZERO NOVA!", Color(0xFFA855F7))
                }
            }
        }
    }
}

@Composable
private fun SynergyRow(combo: String, result: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(combo, color = CreamMuted, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp))
        Text(result, color = color, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
fun CodexOverlay(
    records: PlayerRecords,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }
    var tab by remember { mutableIntStateOf(0) } // 0 = Monsters, 1 = Weapons, 2 = Heroes

    val discoveredMonsters = remember(records.codexKills) {
        GameCatalog.allMonsters.count { (records.codexKills[it.id] ?: 0) > 0 }
    }
    val unlockedWeapons = remember(records.unlockedWeapons) {
        WeaponType.entries.count { it.name in records.unlockedWeapons }
    }
    val unlockedHeroes = remember(records.unlockedHeroes) {
        HeroType.entries.count { it.name in records.unlockedHeroes }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SurfacePlum)
                .border(2.5.dp, AmberGold, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MenuBook, null, tint = AmberGold, modifier = Modifier.size(22.dp))
                    Text(
                        text = "CODEX",
                        color = CreamParchment,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).testTag("close_codex"),
                ) {
                    Icon(Icons.Rounded.Close, "Close codex", tint = CreamMuted)
                }
            }

            // Tab switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CodexTabChip(
                    label = "FOES $discoveredMonsters/${GameCatalog.allMonsters.size}",
                    selected = tab == 0,
                    accent = ChiliRed,
                    tag = "codex_tab_monsters",
                    onClick = { tab = 0 },
                    modifier = Modifier.weight(1f),
                )
                CodexTabChip(
                    label = "WEAPONS $unlockedWeapons/${WeaponType.entries.size}",
                    selected = tab == 1,
                    accent = NexiCyan,
                    tag = "codex_tab_weapons",
                    onClick = { tab = 1 },
                    modifier = Modifier.weight(1f),
                )
                CodexTabChip(
                    label = "HEROES $unlockedHeroes/${HeroType.entries.size}",
                    selected = tab == 2,
                    accent = AmberGold,
                    tag = "codex_tab_heroes",
                    onClick = { tab = 2 },
                    modifier = Modifier.weight(1f),
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (tab) {
                    0 -> {
                        items(GameCatalog.allMonsters, key = { it.id }) { m ->
                            val kills = records.codexKills[m.id] ?: 0
                            val seen = kills > 0
                            val mCol = Color(m.bodyHex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfacePlumElevated)
                                    .border(1.2.dp, if (seen) mCol.copy(alpha = 0.65f) else InkDark, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (seen) mCol else InkDark)
                                        .border(2.dp, if (seen) mCol.copy(alpha = 0.9f) else CreamMuted.copy(alpha = 0.3f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!seen) {
                                        Text("?", color = CreamMuted, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (seen) m.name else "Undiscovered",
                                        color = if (seen) CreamParchment else CreamMuted,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    val traits = buildList {
                                        add("F${m.minWave}+")
                                        if (m.ranged) add("Ranged")
                                        if (m.armored) add("Armored")
                                        if (m.explodes) add("Explosive")
                                    }.joinToString(" • ")
                                    Text(
                                        text = traits,
                                        color = CreamMuted,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    )
                                }
                                RarityPill(
                                    label = if (seen) "$kills KOs" else "NEW",
                                    color = if (seen) LimeXp else CreamMuted,
                                )
                            }
                        }
                    }

                    1 -> {
                        items(WeaponType.entries, key = { it.name }) { wt ->
                            val unlocked = wt.name in records.unlockedWeapons
                            val elem = DailyAndCodex.weaponElement(wt)
                            val wCol = Color(wt.accentHex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfacePlumElevated)
                                    .border(1.2.dp, if (unlocked) wCol.copy(alpha = 0.7f) else InkDark, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                WeaponGlyphBadge(wt, if (unlocked) wCol else CreamMuted.copy(alpha = 0.4f), Modifier.size(38.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = wt.displayName,
                                            color = if (unlocked) CreamParchment else CreamMuted,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (elem != WeaponElement.NONE) {
                                            RarityPill(elem.label.uppercase(), Color(elem.colorHex))
                                        }
                                    }
                                    Text(
                                        text = wt.desc,
                                        color = CreamMuted,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (unlocked) {
                                    Icon(Icons.Rounded.CheckCircle, "Unlocked", tint = LimeXp, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Rounded.Lock, "Locked", tint = CreamMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    else -> {
                        items(HeroType.entries, key = { it.name }) { h ->
                            val unlocked = h.name in records.unlockedHeroes
                            val lvl = records.heroUpgradeLevel(h.name)
                            val hCol = Color(h.accentColor)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfacePlumElevated)
                                    .border(1.2.dp, if (unlocked) hCol.copy(alpha = 0.7f) else InkDark, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HeroAvatarCanvas(hero = h, modifier = Modifier.size(44.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = h.displayName,
                                        color = if (unlocked) CreamParchment else CreamMuted,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "${h.abilityName} • ${if (lvl > 0) "Lv $lvl/${GameCatalog.MAX_HERO_STAT_LEVEL}" else h.perkSummary}",
                                        color = CreamMuted,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (unlocked) {
                                    RarityPill(if (lvl > 0) "LV $lvl" else "OWNED", hCol)
                                } else {
                                    Icon(Icons.Rounded.Lock, "Locked", tint = CreamMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodexTabChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else NightPlum)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else InkDark, RoundedCornerShape(12.dp))
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) accent else CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
