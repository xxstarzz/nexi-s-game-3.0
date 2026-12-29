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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameCatalog
import com.example.game.Difficulty
import com.example.game.HeroType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NexiCyanDark
import com.example.ui.theme.NightPlum
import com.example.ui.theme.SurfacePlum
import com.example.ui.theme.SurfacePlumElevated
import kotlin.math.roundToInt

@Composable
fun ChampionPickerOverlay(
    ownedHeroes: List<HeroType>,
    selectedHero: HeroType,
    totalHeroes: Int,
    heroLevels: Map<String, Int> = emptyMap(),
    onSelectHero: (HeroType) -> Unit,
    onConfirmPlay: () -> Unit,
    onOpenShop: () -> Unit,
    onDismiss: () -> Unit,
    difficulty: Difficulty,
    onSelectDifficulty: (Difficulty) -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val activeHero = if (selectedHero in ownedHeroes) selectedHero else ownedHeroes.firstOrNull() ?: HeroType.NEXI

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightPlum.copy(alpha = 0.90f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(SurfacePlum.copy(alpha = 0.96f))
                .border(2.5.dp, InkDark, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHOOSE CHAMPION",
                        color = AmberGold,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                        ),
                    )
                    Text(
                        text = "Owned: ${ownedHeroes.size} / $totalHeroes",
                        color = CreamMuted,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .testTag("picker_close_button")
                        .clip(CircleShape)
                        .background(SurfacePlumElevated)
                        .border(2.dp, InkDark, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close champion picker",
                        tint = CreamParchment,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "CHOOSE DIFFICULTY",
                color = CreamMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp),
            )
            Spacer(Modifier.height(6.dp))
            DifficultyBar(difficulty = difficulty, onSelectDifficulty = onSelectDifficulty)
            Spacer(Modifier.height(8.dp))

            // Owned champions list
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ownedHeroes, key = { it.name }) { hero ->
                    val isSelected = hero == activeHero
                    val upgLvl = heroLevels[hero.name] ?: 0
                    val upgStats = GameCatalog.heroUpgradedStats(hero, upgLvl)
                    val border = if (isSelected) Color(hero.accentColor) else InkDark
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("picker_hero_${hero.name.lowercase()}")
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) SurfacePlumElevated else NightPlum.copy(alpha = 0.72f),
                            )
                            .border(if (isSelected) 2.5.dp else 2.dp, border, RoundedCornerShape(16.dp))
                            .clickable { onSelectHero(hero) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroAvatarCanvas(hero = hero, modifier = Modifier.size(52.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = hero.displayName,
                                    color = CreamParchment,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                )
                                RarityPill(hero.title, Color(hero.accentColor))
                                if (upgLvl > 0) {
                                    RarityPill("+$upgLvl", LimeXp)
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (upgLvl > 0) {
                                    "HP ${upgStats.maxHp.roundToInt()} • ${GameCatalog.heroUpgradeSummary(upgLvl)}"
                                } else {
                                    hero.perkSummary
                                },
                                color = if (upgLvl > 0) LimeXp.copy(alpha = 0.9f) else CreamMuted,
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
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = LimeXp,
                                modifier = Modifier.size(24.dp),
                            )
                        } else if (hero.bonusStats.maxShield > 0) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Starts with shield",
                                tint = NexiCyan,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                item(key = "shop_hint") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NightPlum.copy(alpha = 0.55f))
                            .border(1.5.dp, NexiCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (ownedHeroes.size < totalHeroes) {
                                "Open Loot Boxes in the Shop to unlock random champions & weapons!"
                            } else {
                                "Open Loot Boxes to boost your champions' base stats!"
                            },
                            color = CreamMuted,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        ComicButton(
                            text = "LOOT",
                            onClick = onOpenShop,
                            icon = Icons.Rounded.Storefront,
                            containerColor = NexiCyan,
                            shadowColor = NexiCyanDark,
                            height = 48.dp,
                            tag = "picker_go_to_shop",
                            modifier = Modifier.width(106.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Confirm Play CTA
            ComicButton(
                text = "PLAY AS ${activeHero.displayName.uppercase()}",
                onClick = {
                    onSelectHero(activeHero)
                    onConfirmPlay()
                },
                icon = Icons.Rounded.PlayArrow,
                containerColor = AmberGold,
                shadowColor = AmberGoldDark,
                height = 54.dp,
                tag = "picker_confirm_play",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
