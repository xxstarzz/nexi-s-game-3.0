package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameCatalog
import com.example.game.HudSnapshot
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.SurfacePlum

@Composable
fun GameHud(
    hud: HudSnapshot,
    joyOrigin: Offset?,
    joyKnob: Offset?,
    minimapContent: @Composable (Modifier) -> Unit,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onNextTrack: () -> Unit,
    onDash: () -> Unit,
    onSlam: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val isNarrow = maxWidth < 380.dp
        val isShort = maxHeight < 680.dp

        // Low-HP crimson danger vignette
        val hpRatio = (hud.hp / hud.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        if (hpRatio < 0.32f) {
            val dangerAlpha = ((0.32f - hpRatio) / 0.32f * 0.42f).coerceIn(0f, 0.42f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Transparent, ChiliRed.copy(alpha = dangerAlpha)),
                        ),
                    ),
            )
        }

        // Floating virtual thumbstick indicator / fixed anchor / PC movement badge
        if (joyOrigin != null && joyKnob != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f),
                    radius = 58.dp.toPx(),
                    center = joyOrigin,
                )
                drawCircle(
                    color = NexiCyan.copy(alpha = 0.55f),
                    radius = 58.dp.toPx(),
                    center = joyOrigin,
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 25.dp.toPx(),
                    center = joyKnob,
                )
            }
        } else if (hud.controlMode == "mobile" && hud.joystickFixed) {
            // Semi-transparent fixed stick anchor in bottom-left
            Canvas(modifier = Modifier.fillMaxSize()) {
                val anchor = Offset(72.dp.toPx(), size.height - 72.dp.toPx())
                drawCircle(
                    color = Color.Black.copy(alpha = 0.22f),
                    radius = 52.dp.toPx(),
                    center = anchor,
                )
                drawCircle(
                    color = NexiCyan.copy(alpha = 0.35f),
                    radius = 52.dp.toPx(),
                    center = anchor,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = 22.dp.toPx(),
                    center = anchor,
                )
            }
        } else if (hud.controlMode == "pc" || hud.showKeyHints) {
            // Compact PC keyboard & mouse bar + live aiming mode badge
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, Color(0xFF80D8FF).copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "WASD Move • LMB Aim • RMB Ability • SCROLL Zoom",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF80D8FF)
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                val aimColor = if (hud.autoAim) LimeXp else AmberGold
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, aimColor.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = if (hud.autoAim) "AIM: AUTO [K]" else "AIM: MOUSE [K]",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = aimColor
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        val secsLeft = hud.waveTimeRemaining.toInt().coerceAtLeast(0)
        val mins = secsLeft / 60
        val secs = secsLeft % 60
        val clockText = "$mins:${secs.toString().padStart(2, '0')}"
        val waveDur = GameCatalog.stageSubWaveDuration(hud.wave, hud.stageWave).coerceAtLeast(1f)
        val waveProg = (1f - hud.waveTimeRemaining / waveDur).coerceIn(0f, 1f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (isNarrow) 10.dp else 12.dp, vertical = 6.dp),
        ) {
            if (isLandscape) {
                // Landscape: 3-column arcade header + minimap tucked under right controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).widthIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        HudMeter(
                            ratio = hpRatio,
                            color = ChiliRed,
                            label = "${hud.hp.toInt()}/${hud.maxHp.toInt()}",
                            heightDp = 19,
                        )
                        HudMeter(
                            ratio = (hud.xp / hud.xpToNext.coerceAtLeast(1f)).coerceIn(0f, 1f),
                            color = LimeXp,
                            label = "LV ${hud.level}",
                            heightDp = 13,
                        )
                        StatBadgesRow(hud = hud)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        WaveClockBadge(hud = hud, clockText = clockText, secsLeft = secsLeft, waveProg = waveProg)
                        Spacer(Modifier.height(4.dp))
                        BiomeAndThreatRow(hud = hud)
                        ActiveBuffsRow(hud = hud)
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudActionIcons(
                            hud = hud,
                            onToggleMusic = onToggleMusic,
                            onNextTrack = onNextTrack,
                            onToggleSound = onToggleSound,
                            onPause = onPause,
                        )
                        Box {
                            minimapContent(Modifier.size(if (isShort) 68.dp else 80.dp))
                            if (hud.controlMode == "pc" || hud.showKeyHints) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Black.copy(alpha = 0.85f),
                                    border = BorderStroke(0.8.dp, Color(0xFF80D8FF).copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp),
                                ) {
                                    Text(
                                        text = "TAB",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF80D8FF)
                                        ),
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Mobile Portrait: 2-tier responsive layout so nothing overlaps or squishes on 360dp-412dp screens
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WaveClockCompactPill(
                        hud = hud,
                        clockText = clockText,
                        secsLeft = secsLeft,
                        waveProg = waveProg,
                    )
                    HudActionIcons(
                        hud = hud,
                        onToggleMusic = onToggleMusic,
                        onNextTrack = onNextTrack,
                        onToggleSound = onToggleSound,
                        onPause = onPause,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        HudMeter(
                            ratio = hpRatio,
                            color = ChiliRed,
                            label = "${hud.hp.toInt()}/${hud.maxHp.toInt()}",
                            heightDp = 19,
                        )
                        HudMeter(
                            ratio = (hud.xp / hud.xpToNext.coerceAtLeast(1f)).coerceIn(0f, 1f),
                            color = LimeXp,
                            label = "LV ${hud.level}",
                            heightDp = 13,
                        )
                        StatBadgesRow(hud = hud)
                        BiomeBannerChip(hud = hud)
                    }

                    minimapContent(
                        Modifier.size(if (isNarrow) 72.dp else 84.dp),
                    )
                }

                ActiveBuffsRow(hud = hud)
            }

            // Boss health bar (Wave 5, 10, ...)
            if (hud.bossName != null) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = hud.bossName,
                        color = AmberGold,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    HudMeter(
                        ratio = hud.bossHpRatio,
                        color = Color(0xFFFF4D6D),
                        label = "${(hud.bossHpRatio * 100).toInt()}%",
                        heightDp = 15,
                        modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(if (isLandscape) 0.5f else 0.72f),
                    )
                }
            }

            // Combo banner
            if (hud.combo >= 3) {
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.Start)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfacePlum.copy(alpha = 0.9f))
                        .border(2.dp, AmberGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "x${hud.combo} BONK!",
                        color = AmberGold,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    )
                }
            }

            // Live Toast banner (Warped, Trophy, Boss Wave, Mid-wave Event)
            AnimatedVisibility(
                visible = hud.toastMessage != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(InkDark.copy(alpha = 0.92f))
                        .border(2.dp, AmberGold, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = hud.toastMessage.orEmpty(),
                        color = AmberGold,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom Row: Scrollable equipped weapon strip + Ergonomic Dual Ability Buttons
            val dashSize = if (isNarrow || isShort) 58 else 64
            val slamSize = if (isNarrow || isShort) 72 else 80
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (hud.relics.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            hud.relics.forEach { r ->
                                RelicBadge(
                                    relic = r,
                                    modifier = Modifier.size(if (isNarrow) 26.dp else 28.dp),
                                    iconSize = if (isNarrow) 15.dp else 16.dp,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        hud.weapons.forEach { w ->
                            WeaponGlyphBadge(
                                type = w.type,
                                borderColor = w.rarity.color,
                                modifier = Modifier.size(if (isNarrow) 34.dp else 38.dp),
                                level = w.rarity.tier,
                                isEvolved = w.rarity == com.example.game.Rarity.AWAKENED,
                                animate = true,
                                swingPulse = w.swingProgress,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val showKeys = hud.controlMode == "pc" || hud.showKeyHints
                    AbilityCircleButton(
                        label = stringResource(R.string.action_dash),
                        icon = Icons.Rounded.DirectionsRun,
                        cooldownRatio = hud.dashCooldownRatio,
                        accent = NexiCyan,
                        sizeDp = dashSize,
                        onClick = onDash,
                        tag = "dash_button",
                        keyHint = if (showKeys) "SPACE" else null,
                    )
                    AbilityCircleButton(
                        label = hud.hero.abilityName,
                        icon = upgradeIcon(hud.hero.abilityIconKey),
                        cooldownRatio = hud.slamCooldownRatio,
                        accent = Color(hud.hero.abilityColorHex),
                        sizeDp = slamSize,
                        onClick = onSlam,
                        tag = "slam_button",
                        keyHint = if (showKeys) "E" else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveClockCompactPill(
    hud: HudSnapshot,
    clockText: String,
    secsLeft: Int,
    waveProg: Float,
) {
    val themeAccent = Color(hud.floorThemeAccentHex)
    val threatColor = when {
        hud.mobDamageTier >= 2 || hud.threatMult >= 2.5f -> ChiliRed
        hud.mobDamageTier >= 1 || hud.threatMult >= 1.6f -> AmberGold
        else -> NexiCyan
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfacePlum.copy(alpha = 0.92f))
            .border(2.dp, if (hud.portalOpen) NexiCyan else themeAccent, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "F${hud.wave} • W${hud.stageWave}/${hud.wavesPerStage}",
                    color = themeAccent,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.sp),
                )
                Text(
                    text = if (!hud.portalLocked) "OPEN!" else clockText,
                    color = when {
                        !hud.portalLocked -> NexiCyan
                        secsLeft <= 8 -> ChiliRed
                        else -> CreamParchment
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 14.sp),
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (wIdx in 0 until hud.wavesPerStage) {
                    val cleared = wIdx < hud.stageWavesCleared
                    val active = wIdx == hud.stageWavesCleared && hud.portalLocked
                    Box(
                        modifier = Modifier
                            .width(15.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(InkDark),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (cleared) 1f else if (active) waveProg else 0f)
                                .height(4.dp)
                                .background(if (cleared) AmberGold else themeAccent),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .testTag("hud_threat_pill")
                .clip(CircleShape)
                .background(InkDark.copy(alpha = 0.85f))
                .border(1.dp, threatColor.copy(alpha = 0.75f), CircleShape)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(Icons.Rounded.Whatshot, null, tint = threatColor, modifier = Modifier.size(11.dp))
            Text(
                text = if (hud.mobDamageTier >= 1) "DMG x${"%.2f".format(hud.mobDamageMult)}" else "x${"%.1f".format(hud.threatMult)}",
                color = threatColor,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun WaveClockBadge(
    hud: HudSnapshot,
    clockText: String,
    secsLeft: Int,
    waveProg: Float,
) {
    val themeAccent = Color(hud.floorThemeAccentHex)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF282047), SurfacePlum.copy(alpha = 0.94f)),
                ),
            )
            .border(2.dp, if (!hud.portalLocked) NexiCyan else themeAccent, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 5.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "FLOOR ${hud.wave} • ${hud.floorThemeName.uppercase()}",
                color = themeAccent,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp, fontSize = 10.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (!hud.portalLocked) "PORTAL OPEN!" else "WAVE ${hud.stageWave}/${hud.wavesPerStage} • $clockText",
                color = when {
                    !hud.portalLocked -> NexiCyan
                    secsLeft <= 8 -> ChiliRed
                    else -> CreamParchment
                },
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
            )
            Spacer(Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (wIdx in 0 until hud.wavesPerStage) {
                    val cleared = wIdx < hud.stageWavesCleared
                    val active = wIdx == hud.stageWavesCleared && hud.portalLocked
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(InkDark),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (cleared) 1f else if (active) waveProg else 0f)
                                .height(4.5.dp)
                                .background(if (cleared) AmberGold else themeAccent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BiomeAndThreatRow(hud: HudSnapshot) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF0C0F21).copy(alpha = 0.86f))
                    .border(1.dp, NexiCyan.copy(alpha = 0.6f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(Icons.Rounded.Explore, null, tint = NexiCyan, modifier = Modifier.size(11.dp))
                Text(
                    text = hud.biomeName,
                    color = NexiCyan,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                )
            }
            val dmgColor = when {
                hud.mobDamageTier >= 2 -> ChiliRed
                hud.mobDamageTier >= 1 -> AmberGold
                else -> NexiCyan
            }
            Row(
                modifier = Modifier
                    .testTag("hud_threat_pill")
                    .clip(CircleShape)
                    .background(Color(0xFF0C0F21).copy(alpha = 0.88f))
                    .border(1.dp, dmgColor.copy(alpha = 0.75f), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(Icons.Rounded.Whatshot, null, tint = dmgColor, modifier = Modifier.size(11.dp))
                Text(
                    text = if (hud.mobDamageTier >= 1) "MOB DMG x${"%.2f".format(hud.mobDamageMult)}" else "MOB DMG x1.0",
                    color = dmgColor,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
        val wavesLeft = (hud.wavesPerStage - hud.stageWavesCleared).coerceAtLeast(0)
        val objectiveText = when {
            !hud.portalLocked -> "5/5 Waves Clear! Enter Middle Portal → Floor ${hud.wave + 1}"
            hud.bossLocked && hud.stageWave == hud.wavesPerStage -> "Defeat the Floor Boss to unlock Portal"
            else -> "Portal Sealed • Clear $wavesLeft more wave${if (wavesLeft == 1) "" else "s"} (${hud.stageWavesCleared}/${hud.wavesPerStage})"
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = objectiveText,
            color = if (!hud.portalLocked) NexiCyan else if (hud.bossLocked && hud.stageWave == hud.wavesPerStage) ChiliRed else CreamParchment.copy(alpha = 0.90f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = if (!hud.portalLocked) FontWeight.Bold else FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BiomeBannerChip(hud: HudSnapshot) {
    val themeAccent = Color(hud.floorThemeAccentHex)
    val chipColor = when {
        !hud.portalLocked -> NexiCyan
        hud.bossLocked && hud.stageWave == hud.wavesPerStage -> ChiliRed
        else -> themeAccent
    }
    val label = when {
        !hud.portalLocked -> "${hud.floorThemeName} • Portal Open!"
        hud.bossLocked && hud.stageWave == hud.wavesPerStage -> "${hud.floorThemeName} • Defeat Boss"
        else -> "${hud.floorThemeName} • Portal ${hud.stageWavesCleared}/${hud.wavesPerStage} Waves"
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0C0F21).copy(alpha = 0.84f))
            .border(1.dp, chipColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Rounded.Explore, null, tint = chipColor, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            color = if (hud.portalOpen) NexiCyan else CreamParchment,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = if (hud.portalOpen) FontWeight.Bold else FontWeight.Normal),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatBadgesRow(hud: HudSnapshot) {
    val urgent = hud.waveTimeRemaining <= 12f && hud.enemiesLeft > 0
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatBadge(icon = Icons.Rounded.MonetizationOn, value = "${hud.gold}", tint = AmberGold)
        StatBadge(value = "KO ${hud.kills}", tint = CreamParchment)
        StatBadge(value = "LEFT ${hud.enemiesLeft}", tint = if (urgent) ChiliRed else NexiCyan)
        if (hud.maxShield > 0) {
            StatBadge(icon = Icons.Rounded.Shield, value = "${hud.shield}/${hud.maxShield}", tint = NexiCyan)
        }
    }
}

@Composable
private fun ActiveBuffsRow(hud: HudSnapshot) {
    if (hud.frenzyTimer <= 0f && hud.giantTimer <= 0f && hud.freezeTimer <= 0f) return
    Spacer(Modifier.height(4.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hud.frenzyTimer > 0f) {
            StatBadge(icon = Icons.Rounded.Bolt, value = "FRENZY ${hud.frenzyTimer.toInt() + 1}s", tint = AmberGold)
        }
        if (hud.giantTimer > 0f) {
            StatBadge(value = "GIANT ${hud.giantTimer.toInt() + 1}s", tint = Color(0xFFC084FC))
        }
        if (hud.freezeTimer > 0f) {
            StatBadge(value = "FREEZE ${hud.freezeTimer.toInt() + 1}s", tint = NexiCyan)
        }
    }
}

@Composable
private fun HudActionIcons(
    hud: HudSnapshot,
    onToggleMusic: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleSound: () -> Unit,
    onPause: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (hud.musicEnabled) {
            IconButton(
                onClick = onNextTrack,
                modifier = Modifier
                    .testTag("hud_next_track_button")
                    .clip(CircleShape)
                    .background(SurfacePlum.copy(alpha = 0.86f))
                    .border(1.5.dp, InkDark, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next Music Track",
                    tint = NexiCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        IconButton(
            onClick = onToggleMusic,
            modifier = Modifier
                .testTag("hud_music_button")
                .clip(CircleShape)
                .background(SurfacePlum.copy(alpha = 0.86f))
                .border(1.5.dp, InkDark, CircleShape),
        ) {
            Icon(
                imageVector = if (hud.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                contentDescription = stringResource(R.string.label_music),
                tint = if (hud.musicEnabled) NexiCyan else CreamMuted,
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(
            onClick = onToggleSound,
            modifier = Modifier
                .testTag("hud_sound_button")
                .clip(CircleShape)
                .background(SurfacePlum.copy(alpha = 0.86f))
                .border(1.5.dp, InkDark, CircleShape),
        ) {
            Icon(
                imageVector = if (hud.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.label_sound),
                tint = if (hud.soundEnabled) AmberGold else CreamMuted,
                modifier = Modifier.size(20.dp),
            )
        }
        Box {
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .testTag("pause_button")
                    .clip(CircleShape)
                    .background(SurfacePlum.copy(alpha = 0.86f))
                    .border(1.5.dp, InkDark, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = stringResource(R.string.label_pause),
                    tint = CreamParchment,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (hud.controlMode == "pc" || hud.showKeyHints) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = Color.Black.copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, Color(0xFF80D8FF).copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                ) {
                    Text(
                        text = "ESC",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF80D8FF)
                        ),
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 0.5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudMeter(
    ratio: Float,
    color: Color,
    label: String,
    heightDp: Int,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val lighter = Color(
        red = (color.red + (1f - color.red) * 0.28f).coerceIn(0f, 1f),
        green = (color.green + (1f - color.green) * 0.28f).coerceIn(0f, 1f),
        blue = (color.blue + (1f - color.blue) * 0.28f).coerceIn(0f, 1f),
    )
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(InkDark.copy(alpha = 0.88f))
            .border(1.8.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.CenterStart),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(heightDp.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(lighter, color),
                        ),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((heightDp * 0.35f).dp)
                        .background(Color.White.copy(alpha = 0.20f)),
                )
            }
        }
        Text(
            text = label,
            color = CreamParchment,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun StatBadge(
    value: String,
    tint: Color,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(SurfacePlum.copy(alpha = 0.88f))
            .border(1.5.dp, InkDark, CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
        }
        Text(text = value, color = tint, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp))
    }
}

@Composable
private fun AbilityCircleButton(
    label: String,
    icon: ImageVector,
    cooldownRatio: Float,
    accent: Color,
    sizeDp: Int,
    onClick: () -> Unit,
    tag: String,
    keyHint: String? = null,
) {
    val ready = cooldownRatio <= 0.01f
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag(tag)
            .clip(CircleShape)
            .background(
                if (ready) {
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.42f), InkDark.copy(alpha = 0.82f)),
                    )
                } else {
                    Brush.radialGradient(
                        colors = listOf(InkDark.copy(alpha = 0.82f), InkDark.copy(alpha = 0.92f)),
                    )
                },
            )
            .border(3.dp, if (ready) accent else Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!ready) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                drawArc(
                    color = accent.copy(alpha = 0.7f),
                    startAngle = -90f,
                    sweepAngle = (1f - cooldownRatio) * 360f,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (ready) CreamParchment else CreamMuted,
                modifier = Modifier.size((sizeDp * 0.36f).dp),
            )
            Text(
                text = label,
                color = if (ready) accent else CreamMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
        if (keyHint != null) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.Black.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color(0xFF80D8FF).copy(alpha = 0.8f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            ) {
                Text(
                    text = keyHint,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF80D8FF)
                    ),
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
        }
    }
}
