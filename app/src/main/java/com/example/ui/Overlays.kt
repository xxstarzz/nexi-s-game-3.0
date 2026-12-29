package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameCatalog
import com.example.game.HudSnapshot
import com.example.game.PlaygroundWorld
import com.example.game.ShopOffer
import com.example.game.UpgradeCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.LimeXpDark
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NexiCyanDark
import com.example.ui.theme.NightPlum
import com.example.ui.theme.SurfacePlum
import com.example.ui.theme.SurfacePlumElevated

@Composable
private fun KeyCapBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = InkDark.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, NexiCyan.copy(alpha = 0.72f)),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NexiCyan,
            ),
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
        )
    }
}

@Composable
fun DraftOverlay(
    title: String,
    subtitle: String,
    choices: List<UpgradeCard>,
    accent: Color,
    onPick: (UpgradeCard) -> Unit,
    showKeyHints: Boolean = false,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isLandscape = maxWidth > maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isLandscape) 780.dp else 480.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SurfacePlum)
                .border(3.dp, accent, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = title, color = accent, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (showKeyHints) "$subtitle • Press [1] [2] [3]" else subtitle,
                color = CreamMuted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))

            if (isLandscape) {
                // 3 wide side-by-side draft cards for sideways play
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    choices.forEachIndexed { idx, card ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_card_${card.id}")
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfacePlumElevated)
                                .border(2.5.dp, card.rarity.color, RoundedCornerShape(16.dp))
                                .clickable { onPick(card) },
                        ) {
                            if (showKeyHints && idx < 3) {
                                KeyCapBadge(
                                    label = "${idx + 1}",
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(card.rarity.color.copy(alpha = 0.2f))
                                        .border(2.dp, card.rarity.color, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = upgradeIcon(card.iconKey),
                                        contentDescription = card.title,
                                        tint = card.rarity.color,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                RarityPill(card.rarity.label, card.rarity.color)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = card.title,
                                    color = CreamParchment,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = card.subtitle,
                                    color = LimeXp,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    choices.forEachIndexed { idx, card ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_card_${card.id}")
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfacePlumElevated)
                                .border(2.5.dp, card.rarity.color, RoundedCornerShape(16.dp))
                                .clickable { onPick(card) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(card.rarity.color.copy(alpha = 0.2f))
                                    .border(2.dp, card.rarity.color, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = upgradeIcon(card.iconKey),
                                    contentDescription = card.title,
                                    tint = card.rarity.color,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(card.title, color = CreamParchment, style = MaterialTheme.typography.titleMedium)
                                    RarityPill(card.rarity.label, card.rarity.color)
                                    if (showKeyHints && idx < 3) {
                                        KeyCapBadge(label = "${idx + 1}")
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(card.subtitle, color = LimeXp, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopScreen(
    hud: HudSnapshot,
    onBuy: (Int) -> Unit,
    onReroll: () -> Unit,
    onSellWeapon: (Int) -> Unit,
    onNextWave: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        val isLandscape = maxWidth > maxHeight
        val showKeys = hud.controlMode == "pc" || hud.showKeyHints
        if (isLandscape) {
            // Sideways 2-Column Shop Layout
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Left Pane: Header + 2-column Grid of Shop Offers
                Column(
                    modifier = Modifier
                        .weight(0.64f)
                        .fillMaxHeight(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val nextFloor = if (hud.stageWave >= PlaygroundWorld.WAVES_PER_STAGE) hud.wave + 1 else hud.wave
                        val nextTheme = PlaygroundWorld.floorTheme(nextFloor)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.label_wave_shop),
                                color = AmberGold,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            RarityPill("Wave ${hud.stageWave} Cleared!", LimeXp)
                            RarityPill(if (nextFloor > hud.wave) "Next: F$nextFloor • ${nextTheme.name}" else "Floor ${hud.wave} • ${nextTheme.name}", Color(nextTheme.accentHex))
                            if (hud.stageWave >= PlaygroundWorld.WAVES_PER_STAGE) {
                                val mult = PlaygroundWorld.mobDamageTierMultiplier(nextFloor)
                                RarityPill("MOB DMG x${"%.2f".format(mult)}!", ChiliRed)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfacePlum)
                                .border(2.dp, AmberGold, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Text("${hud.gold}", color = AmberGold, style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        hud.shopOffers.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEachIndexed { colIdx, offer ->
                                    val offerIdx = rowIdx * 2 + colIdx
                                    ShopOfferRow(
                                        offer = offer,
                                        hud = hud,
                                        onBuy = onBuy,
                                        hotkeyNumber = if (showKeys && offerIdx < 6) offerIdx + 1 else null,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Right Pane: Stats + Equipped Weapons (Sell) + Reroll & Next Wave
                Column(
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfacePlum)
                        .border(2.dp, InkDark, RoundedCornerShape(18.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfacePlumElevated)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        MiniStat("HP", "${hud.stats.maxHp.toInt()}")
                        MiniStat("DMG", "${(hud.stats.dmgMult * 100).toInt()}%")
                        MiniStat("SPD", "${hud.stats.speed.toInt()}")
                        MiniStat("SHD", "${hud.stats.maxShield}")
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column {
                            Text(
                                text = "WEAPONS (${hud.weapons.size}/${GameCatalog.MAX_WEAPONS}) ${if (hud.controlMode == "pc") "Click=Sell" else "Tap=Sell"}",
                                color = CreamMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                hud.weapons.forEach { w ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sell_weapon_${w.id}")
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfacePlumElevated)
                                            .border(2.dp, w.rarity.color, RoundedCornerShape(10.dp))
                                            .clickable(enabled = hud.weapons.size > 1) { onSellWeapon(w.id) }
                                            .padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        WeaponGlyphBadge(
                                            type = w.type,
                                            borderColor = w.rarity.color,
                                            modifier = Modifier.size(32.dp),
                                            level = w.rarity.tier,
                                            isEvolved = w.rarity == com.example.game.Rarity.AWAKENED,
                                        )
                                        Text(w.rarity.label, color = w.rarity.color, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                                        if (hud.weapons.size > 1) {
                                            Text("+${w.sellValue}", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                                        }
                                    }
                                }
                            }
                        }

                        if (hud.relics.isNotEmpty()) {
                            Column {
                                Text(
                                    text = "RELICS (${hud.relics.size}/${GameCatalog.allRelics.size})",
                                    color = AmberGold,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    hud.relics.forEach { r ->
                                        RelicBadge(relic = r, modifier = Modifier.size(30.dp), iconSize = 17.dp)
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComicButton(
                            text = if (showKeys) "[R] REROLL (${hud.rerollCost})" else "REROLL (${hud.rerollCost})",
                            onClick = onReroll,
                            enabled = hud.gold >= hud.rerollCost,
                            icon = Icons.Rounded.Refresh,
                            containerColor = NexiCyan,
                            shadowColor = NexiCyanDark,
                            height = 48.dp,
                            tag = "reroll_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ComicButton(
                            text = if (showKeys) "${stringResource(R.string.action_next_wave)} [ENTER]" else stringResource(R.string.action_next_wave),
                            onClick = onNextWave,
                            icon = Icons.Rounded.PlayArrow,
                            containerColor = LimeXp,
                            shadowColor = LimeXpDark,
                            height = 50.dp,
                            tag = "next_wave_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else {
            // Portrait Shop Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .align(Alignment.Center),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val nextFloor = if (hud.stageWave >= PlaygroundWorld.WAVES_PER_STAGE) hud.wave + 1 else hud.wave
                    val nextTheme = PlaygroundWorld.floorTheme(nextFloor)
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("WAVE ${hud.stageWave} CLEARED • SHOP", color = AmberGold, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Floor ${hud.wave} Cleared • Next: F$nextFloor (${nextTheme.name})",
                            color = Color(nextTheme.accentHex),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (hud.stageWave >= PlaygroundWorld.WAVES_PER_STAGE) {
                            val mult = PlaygroundWorld.mobDamageTierMultiplier(nextFloor)
                            Text(
                                text = "⚠ Next floor mob damage: x${"%.2f".format(mult)} (+0.2 per floor)",
                                color = ChiliRed,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfacePlum)
                            .border(2.dp, AmberGold, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Text("${hud.gold}", color = AmberGold, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfacePlum)
                            .border(1.5.dp, InkDark, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        MiniStat("HP", "${hud.stats.maxHp.toInt()}")
                        MiniStat("DMG", "${(hud.stats.dmgMult * 100).toInt()}%")
                        MiniStat("SPD", "${hud.stats.speed.toInt()}")
                        MiniStat("CRIT", "${(hud.stats.critChance * 100).toInt()}%")
                        MiniStat("SHD", "${hud.stats.maxShield}")
                    }
                    hud.shopOffers.forEachIndexed { idx, offer ->
                        ShopOfferRow(
                            offer = offer,
                            hud = hud,
                            onBuy = onBuy,
                            hotkeyNumber = if (showKeys && idx < 6) idx + 1 else null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "EQUIPPED (${hud.weapons.size}/${GameCatalog.MAX_WEAPONS}) — ${if (hud.controlMode == "pc") "Click to Sell" else "Tap to Sell"}",
                        color = CreamMuted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        hud.weapons.forEach { w ->
                            Column(
                                modifier = Modifier
                                    .testTag("sell_weapon_${w.id}")
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfacePlumElevated)
                                    .border(2.dp, w.rarity.color, RoundedCornerShape(12.dp))
                                    .clickable(enabled = hud.weapons.size > 1) { onSellWeapon(w.id) }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                WeaponGlyphBadge(
                                    type = w.type,
                                    borderColor = w.rarity.color,
                                    modifier = Modifier.size(38.dp),
                                    level = w.rarity.tier,
                                    isEvolved = w.rarity == com.example.game.Rarity.AWAKENED,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(w.rarity.label, color = w.rarity.color, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp))
                                if (hud.weapons.size > 1) {
                                    Text("+${w.sellValue}", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp))
                                }
                            }
                        }
                    }
                    if (hud.relics.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "RELICS (${hud.relics.size}/${GameCatalog.allRelics.size})",
                            color = AmberGold,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            hud.relics.forEach { r ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfacePlumElevated)
                                        .border(1.5.dp, Color(r.colorHex).copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    RelicBadge(relic = r, modifier = Modifier.size(28.dp), iconSize = 16.dp)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = r.name,
                                        color = CreamParchment,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ComicButton(
                        text = if (showKeys) "[R] REROLL (${hud.rerollCost})" else "REROLL (${hud.rerollCost})",
                        onClick = onReroll,
                        enabled = hud.gold >= hud.rerollCost,
                        icon = Icons.Rounded.Refresh,
                        containerColor = NexiCyan,
                        shadowColor = NexiCyanDark,
                        tag = "reroll_button",
                        modifier = Modifier.weight(1f),
                    )
                    ComicButton(
                        text = if (showKeys) "${stringResource(R.string.action_next_wave)} [ENTER]" else stringResource(R.string.action_next_wave),
                        onClick = onNextWave,
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = LimeXp,
                        shadowColor = LimeXpDark,
                        tag = "next_wave_button",
                        modifier = Modifier.weight(1.25f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopOfferRow(
    offer: ShopOffer,
    hud: HudSnapshot,
    onBuy: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hotkeyNumber: Int? = null,
) {
    val canAfford = !offer.purchased && hud.gold >= offer.price
    val isWeapon = offer is ShopOffer.WeaponOffer
    val canMerge = offer is ShopOffer.WeaponOffer && offer.canMerge
    val isEvoMerge = offer is ShopOffer.WeaponOffer && offer.canMerge && offer.rarity == com.example.game.Rarity.EPIC
    val slotFull = offer is ShopOffer.WeaponOffer && !offer.canMerge && hud.weapons.size >= GameCatalog.MAX_WEAPONS
    val enabled = canAfford && !slotFull

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (offer.purchased) SurfacePlum.copy(alpha = 0.4f) else SurfacePlum)
            .border(
                2.dp,
                when {
                    isEvoMerge && !offer.purchased -> com.example.game.Rarity.AWAKENED.color
                    canMerge && !offer.purchased -> LimeXp
                    offer is ShopOffer.RelicOffer && !offer.purchased -> Color(offer.relic.colorHex)
                    else -> offer.rarity.color.copy(alpha = if (offer.purchased) 0.3f else 0.9f)
                },
                RoundedCornerShape(14.dp),
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (offer) {
            is ShopOffer.WeaponOffer -> {
                WeaponGlyphBadge(
                    type = offer.weaponType,
                    borderColor = offer.rarity.color,
                    modifier = Modifier.size(38.dp),
                    level = offer.rarity.tier,
                    isEvolved = offer.rarity == com.example.game.Rarity.AWAKENED,
                    animate = offer.canMerge,
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            offer.weaponType.displayName,
                            color = CreamParchment,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val pillLabel = when {
                            isEvoMerge && !offer.purchased -> "EVOLVE!"
                            canMerge && !offer.purchased -> "MERGE"
                            else -> offer.rarity.label
                        }
                        val pillColor = when {
                            isEvoMerge && !offer.purchased -> com.example.game.Rarity.AWAKENED.color
                            canMerge && !offer.purchased -> LimeXp
                            else -> offer.rarity.color
                        }
                        RarityPill(pillLabel, pillColor)
                        if (offer.purchaseCount > 0 && !offer.purchased) {
                            RarityPill("x${offer.purchaseCount}", AmberGold)
                        }
                    }
                    Text(
                        offer.weaponType.desc,
                        color = CreamMuted,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            is ShopOffer.ItemOffer -> {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(offer.rarity.color.copy(alpha = 0.2f))
                        .border(2.dp, offer.rarity.color, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(upgradeIcon(offer.item.iconKey), offer.item.name, tint = offer.rarity.color, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            offer.item.name,
                            color = CreamParchment,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        RarityPill(offer.rarity.label, offer.rarity.color)
                        if (offer.purchaseCount > 0 && !offer.purchased) {
                            RarityPill("x${offer.purchaseCount}", AmberGold)
                        }
                    }
                    Text(
                        offer.item.desc,
                        color = LimeXp,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            is ShopOffer.RelicOffer -> {
                val relicColor = Color(offer.relic.colorHex)
                RelicBadge(
                    relic = offer.relic,
                    modifier = Modifier.size(38.dp),
                    iconSize = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            offer.relic.name,
                            color = CreamParchment,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        RarityPill("RELIC", relicColor)
                    }
                    Text(
                        offer.relic.desc,
                        color = AmberGold,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.width(6.dp))

        if (hotkeyNumber != null && !offer.purchased) {
            KeyCapBadge(label = "$hotkeyNumber")
            Spacer(Modifier.width(6.dp))
        }

        ComicButton(
            text = when {
                offer.purchased -> "OWNED"
                slotFull -> "FULL"
                isEvoMerge -> "EVO ${offer.price}"
                isWeapon && canMerge -> "UP ${offer.price}"
                else -> "${offer.price}"
            },
            onClick = { onBuy(offer.id) },
            enabled = enabled,
            containerColor = if (isEvoMerge) com.example.game.Rarity.AWAKENED.color else if (canMerge) LimeXp else AmberGold,
            shadowColor = if (isEvoMerge) ChiliRed else if (canMerge) LimeXpDark else AmberGoldDark,
            height = 48.dp,
            tag = "shop_offer_${offer.id}",
            modifier = Modifier.width(74.dp),
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = CreamMuted, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp))
        Text(value, color = CreamParchment, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
    }
}

@Composable
fun PauseOverlay(
    hud: HudSnapshot,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum.copy(alpha = 0.8f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(24.dp))
                .background(SurfacePlum)
                .border(3.dp, NexiCyan, RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.label_paused), color = NexiCyan, style = MaterialTheme.typography.headlineMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                MiniStat("FLOOR", "${hud.wave}")
                MiniStat("KOs", "${hud.kills}")
                MiniStat("GOLD", "${hud.gold}")
                MiniStat("LVL", "${hud.level}")
            }
            if (hud.relics.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "RELICS (${hud.relics.size}/${GameCatalog.allRelics.size})",
                        color = AmberGold,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        hud.relics.forEach { r ->
                            RelicBadge(relic = r, modifier = Modifier.size(32.dp), iconSize = 18.dp)
                        }
                    }
                }
            }
            val showKeys = hud.controlMode == "pc" || hud.showKeyHints
            ComicButton(
                text = if (showKeys) "${stringResource(R.string.action_resume)} [ESC]" else stringResource(R.string.action_resume),
                onClick = onResume,
                icon = Icons.Rounded.PlayArrow,
                containerColor = LimeXp,
                shadowColor = LimeXpDark,
                height = 50.dp,
                tag = "resume_button",
                modifier = Modifier.fillMaxWidth(),
            )
            ComicButton(
                text = "SETTINGS (PC / MOBILE)",
                onClick = onOpenSettings,
                icon = Icons.Rounded.Settings,
                containerColor = Color(0xFF1E3A8A),
                shadowColor = Color(0xFF0F172A),
                height = 50.dp,
                tag = "pause_settings_button",
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ComicButton(
                    text = if (showKeys) "${stringResource(R.string.action_retry)} [R]" else stringResource(R.string.action_retry),
                    onClick = onRestart,
                    icon = Icons.Rounded.Replay,
                    containerColor = AmberGold,
                    shadowColor = AmberGoldDark,
                    height = 50.dp,
                    tag = "restart_button",
                    modifier = Modifier.weight(1f),
                )
                ComicButton(
                    text = if (showKeys) "${stringResource(R.string.action_home)} [H]" else stringResource(R.string.action_home),
                    onClick = onHome,
                    icon = Icons.Rounded.Close,
                    containerColor = SurfacePlumElevated,
                    shadowColor = InkDark,
                    contentColor = CreamParchment,
                    height = 50.dp,
                    tag = "home_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MobKillScoreChip(id: String, count: Int, modifier: Modifier = Modifier) {
    val def = GameCatalog.allMonsters.firstOrNull { it.id == id }
    val tint = if (def != null) Color(def.bodyHex) else when {
        id == "goblin" -> AmberGold
        id.startsWith("boss_wyrm") -> Color(0xFFFF7043)
        id.startsWith("boss_titan") -> Color(0xFF60A5FA)
        id.startsWith("boss_overlord") -> Color(0xFFEC4899)
        else -> Color(0xFFA78BFA)
    }
    val iconKey = when (def?.shape ?: if (id.startsWith("boss_")) "boss" else id) {
        "blob" -> "vitality"
        "goblin" -> "star"
        "bug" -> "poison"
        "box" -> "diamond"
        "flyer" -> "bolt"
        "golem" -> "shield"
        "knight" -> "hammer"
        "shell" -> "aegis"
        "wisp", "boss" -> "star"
        "wyrm" -> "run"
        else -> "target"
    }
    val label = if (id == "goblin") "Golden Goblin" else id.replace('_', ' ').split(' ').joinToString(" ") { word ->
        word.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(InkDark.copy(alpha = 0.75f))
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(upgradeIcon(iconKey), contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Text(label, color = CreamParchment, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text("$count", color = tint, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold))
    }
}

@Composable
fun EndRunOverlay(
    hud: HudSnapshot,
    onRetry: () -> Unit,
    onHome: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(24.dp))
                .background(SurfacePlum)
                .border(3.dp, ChiliRed, RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.label_game_over),
                    color = ChiliRed,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                )
                if (hud.newRecord) RarityPill("NEW RECORD!", AmberGold)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfacePlumElevated)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                MiniStat("FLOOR", "${hud.wave}")
                MiniStat("KOs", "${hud.kills}")
                MiniStat("LVL", "${hud.level}")
                MiniStat("COMBO", "x${hud.maxCombo}")
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(InkDark)
                        .border(2.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFE2E8F0), modifier = Modifier.size(16.dp))
                    Text(
                        text = "+${hud.silverEarnedLastRun} SILVER",
                        color = CreamParchment,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (hud.synergyCount > 0) {
                    RarityPill("${hud.synergyCount} SYNERGIES", NexiCyan)
                }
                hud.dailyModifierName?.let { modName ->
                    val pct = ((hud.dailySilverMult - 1f) * 100f).toInt()
                    RarityPill("$modName +$pct%", AmberGold)
                }
            }
            val mobScore = hud.monsterKills.entries.filter { it.value > 0 }.sortedByDescending { it.value }
            if (mobScore.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfacePlumElevated)
                        .border(1.5.dp, InkDark, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("KILLS BY MOB", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp))
                        RarityPill("${mobScore.sumOf { it.value }} TOTAL", LimeXp)
                    }
                    mobScore.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            pair.forEach { (id, count) -> MobKillScoreChip(id, count, Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            if (hud.weaponDamageBreakdown.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfacePlumElevated)
                        .border(1.5.dp, InkDark, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "DAMAGE BREAKDOWN",
                        color = AmberGold,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                    )
                    hud.weaponDamageBreakdown.forEach { entry ->
                        val barCol = Color(entry.colorHex)
                        val pct = (entry.shareRatio * 100f).toInt().coerceIn(0, 100)
                        val dmgStr = if (entry.damage >= 1000f) "${"%.1f".format(entry.damage / 1000f)}k" else "${entry.damage.toInt()}"
                        val wt = runCatching { com.example.game.WeaponType.valueOf(entry.key) }.getOrNull()
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (wt != null) {
                                        WeaponIconCanvas(type = wt, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = entry.label,
                                        color = CreamParchment,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "$dmgStr ($pct%)",
                                    color = barCol,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(InkDark),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(entry.shareRatio.coerceIn(0.03f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barCol),
                                )
                            }
                        }
                    }
                }
            }
            val showKeys = hud.controlMode == "pc" || hud.showKeyHints
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ComicButton(
                    text = if (showKeys) "${stringResource(R.string.action_retry)} [R]" else stringResource(R.string.action_retry),
                    onClick = onRetry,
                    icon = Icons.Rounded.Replay,
                    containerColor = AmberGold,
                    shadowColor = AmberGoldDark,
                    height = 50.dp,
                    tag = "retry_button",
                    modifier = Modifier.weight(1.2f),
                )
                ComicButton(
                    text = if (showKeys) "${stringResource(R.string.action_home)} [H]" else stringResource(R.string.action_home),
                    onClick = onHome,
                    icon = Icons.Rounded.Close,
                    containerColor = SurfacePlumElevated,
                    shadowColor = InkDark,
                    contentColor = CreamParchment,
                    height = 50.dp,
                    tag = "gameover_home_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
