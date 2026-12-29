package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameCatalog
import com.example.game.HeroType
import com.example.game.LootBoxReward
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NexiCyanDark
import com.example.ui.theme.ObsidianVoid
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable animated cyber-nexus Loot Crate drawn on Canvas.
 * Used both in the Shop Loot Box showcase and the fullscreen reveal sequence.
 */
@Composable
fun LootCrateCanvas(
    accent: Color,
    secondaryAccent: Color = NexiCyan,
    shakePhase: Float = 0f,
    openProgress: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "loot_crate_idle")
    val ringRot by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Restart),
        label = "crate_ring_rot",
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "crate_glow",
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val s = size.minDimension

        // Radial halo behind crate
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = (0.38f + openProgress * 0.25f) * glowPulse),
                    secondaryAccent.copy(alpha = 0.16f * glowPulse),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = s * 0.56f,
            ),
            radius = s * 0.56f,
            center = Offset(cx, cy),
        )

        // Rotating segmented energy halo
        val ringR = s * 0.44f
        withTransform({ rotate(ringRot, pivot = Offset(cx, cy)) }) {
            for (k in 0 until 4) {
                drawArc(
                    color = (if (k % 2 == 0) accent else secondaryAccent).copy(alpha = 0.55f * glowPulse),
                    startAngle = k * 90f + 14f,
                    sweepAngle = 52f,
                    useCenter = false,
                    topLeft = Offset(cx - ringR, cy - ringR),
                    size = Size(ringR * 2f, ringR * 2f),
                    style = Stroke(width = (s * 0.018f).coerceAtLeast(2f), cap = StrokeCap.Round),
                )
            }
        }

        // Orbiting spark motes
        for (i in 0 until 4) {
            val a = (ringRot * PI.toFloat() / 180f) * (if (i % 2 == 0) 1.3f else -1.0f) + i * (PI.toFloat() / 2f)
            val ox = cx + cos(a) * ringR * 1.03f
            val oy = cy + sin(a) * ringR * 1.03f
            drawCircle(
                color = if (i % 2 == 0) accent else Color.White.copy(alpha = 0.9f),
                radius = (s * 0.022f).coerceAtLeast(2.5f),
                center = Offset(ox, oy),
            )
        }

        val shakeAngle = sin(shakePhase * 34f) * (shakePhase * 11f)
        val shakeX = sin(shakePhase * 48f) * (shakePhase * s * 0.032f)
        val squash = 1f + shakePhase * 0.06f

        withTransform({
            translate(left = shakeX, top = 0f)
            rotate(shakeAngle, pivot = Offset(cx, cy + s * 0.04f))
            scale(scaleX = squash, scaleY = 1f / squash, pivot = Offset(cx, cy + s * 0.14f))
        }) {
            val boxW = s * 0.54f
            val boxH = s * 0.36f
            val boxLeft = cx - boxW / 2f
            val boxTop = cy - boxH * 0.25f

            // Ground shadow oval
            drawOval(
                color = ObsidianVoid.copy(alpha = 0.58f),
                topLeft = Offset(cx - boxW * 0.56f, boxTop + boxH - s * 0.02f),
                size = Size(boxW * 1.12f, s * 0.09f),
            )

            // Inner glowing beam spilling out when cracked/opening
            if (openProgress > 0.02f || shakePhase > 0.1f) {
                val beamAlpha = (shakePhase * 0.45f + openProgress * 0.85f).coerceIn(0f, 1f)
                val beamPath = Path().apply {
                    moveTo(boxLeft + boxW * 0.08f, boxTop + 2f)
                    lineTo(cx - boxW * 0.65f, boxTop - s * 0.38f)
                    lineTo(cx + boxW * 0.65f, boxTop - s * 0.38f)
                    lineTo(boxLeft + boxW * 0.92f, boxTop + 2f)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = beamAlpha * 0.65f), Color.White.copy(alpha = beamAlpha * 0.9f)),
                        startY = boxTop - s * 0.38f,
                        endY = boxTop + 4f,
                    ),
                )
            }

            // Crate lower body
            val bodyBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1F2B4D), Color(0xFF10172D)),
                startY = boxTop,
                endY = boxTop + boxH,
            )
            drawRoundRect(
                brush = bodyBrush,
                topLeft = Offset(boxLeft, boxTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(s * 0.045f),
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.82f),
                topLeft = Offset(boxLeft, boxTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(s * 0.045f),
                style = Stroke(width = (s * 0.018f).coerceAtLeast(2f)),
            )

            // Metallic center band + glowing vertical energy seam
            val bandW = boxW * 0.22f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(accent.copy(alpha = 0.65f), lighten(accent, 0.25f), accent.copy(alpha = 0.65f)),
                    startX = cx - bandW / 2f,
                    endX = cx + bandW / 2f,
                ),
                topLeft = Offset(cx - bandW / 2f, boxTop),
                size = Size(bandW, boxH),
            )

            // Glowing side corner struts
            drawLine(
                color = secondaryAccent.copy(alpha = 0.72f * glowPulse),
                start = Offset(boxLeft + boxW * 0.16f, boxTop + boxH * 0.18f),
                end = Offset(boxLeft + boxW * 0.16f, boxTop + boxH * 0.82f),
                strokeWidth = (s * 0.016f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = secondaryAccent.copy(alpha = 0.72f * glowPulse),
                start = Offset(boxLeft + boxW * 0.84f, boxTop + boxH * 0.18f),
                end = Offset(boxLeft + boxW * 0.84f, boxTop + boxH * 0.82f),
                strokeWidth = (s * 0.016f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round,
            )

            // Crate lid (tilts upward smoothly as openProgress grows)
            val lidLift = openProgress * s * 0.16f + shakePhase * s * 0.025f
            val lidTilt = -openProgress * 24f
            val lidH = boxH * 0.42f
            val lidTop = boxTop - lidH * 0.72f - lidLift
            withTransform({
                rotate(lidTilt, pivot = Offset(boxLeft, lidTop + lidH))
            }) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF2B3B66), Color(0xFF17203D)),
                        startY = lidTop,
                        endY = lidTop + lidH,
                    ),
                    topLeft = Offset(boxLeft - s * 0.02f, lidTop),
                    size = Size(boxW + s * 0.04f, lidH),
                    cornerRadius = CornerRadius(s * 0.04f),
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(boxLeft - s * 0.02f, lidTop),
                    size = Size(boxW + s * 0.04f, lidH),
                    cornerRadius = CornerRadius(s * 0.04f),
                    style = Stroke(width = (s * 0.018f).coerceAtLeast(2f)),
                )
                // Lid top highlight stripe
                drawLine(
                    color = Color.White.copy(alpha = 0.52f),
                    start = Offset(boxLeft + s * 0.04f, lidTop + s * 0.016f),
                    end = Offset(boxLeft + boxW - s * 0.04f, lidTop + s * 0.016f),
                    strokeWidth = (s * 0.012f).coerceAtLeast(1.5f),
                    cap = StrokeCap.Round,
                )
                // Lid center latch band
                drawRect(
                    color = accent,
                    topLeft = Offset(cx - bandW / 2f, lidTop),
                    size = Size(bandW, lidH),
                )
            }

            // Center diamond core clasp
            val claspY = boxTop + boxH * 0.06f
            val claspR = s * 0.072f
            val claspPath = Path().apply {
                moveTo(cx, claspY - claspR)
                lineTo(cx + claspR * 0.9f, claspY)
                lineTo(cx, claspY + claspR)
                lineTo(cx - claspR * 0.9f, claspY)
                close()
            }
            drawPath(claspPath, Color(0xFF0A0F1F))
            drawPath(claspPath, lighten(accent, 0.35f), style = Stroke(width = (s * 0.018f).coerceAtLeast(2f)))
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * glowPulse),
                radius = claspR * 0.34f,
                center = Offset(cx, claspY),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LootBoxOverlay(
    reward: LootBoxReward,
    canOpenAgain: Boolean,
    openAgainCost: Int,
    onEquipHero: (HeroType) -> Unit,
    onOpenAgain: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Phases: 0 = charging/shaking, 1 = burst flash, 2 = revealed
    var phase by remember(reward) { mutableIntStateOf(0) }
    val shakeAnim = remember(reward) { Animatable(0f) }
    val burstAnim = remember(reward) { Animatable(0f) }

    val accent = when (reward) {
        is LootBoxReward.HeroUnlock -> Color(reward.hero.accentColor)
        is LootBoxReward.WeaponUnlock -> Color(reward.weapon.accentHex)
        is LootBoxReward.HeroUpgrade -> LimeXp
    }
    val secondaryAccent = when (reward) {
        is LootBoxReward.HeroUnlock -> AmberGold
        is LootBoxReward.WeaponUnlock -> NexiCyan
        is LootBoxReward.HeroUpgrade -> Color(reward.hero.accentColor)
    }

    LaunchedEffect(reward) {
        phase = 0
        shakeAnim.snapTo(0f)
        burstAnim.snapTo(0f)
        shakeAnim.animateTo(1f, tween(980, easing = FastOutSlowInEasing))
        phase = 1
        burstAnim.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        phase = 2
    }

    BackHandler(enabled = true) {
        if (phase < 2) {
            phase = 2
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.92f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (phase < 2) phase = 2
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .testTag("loot_box_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Expanding radial shockwave & spark burst during phase 1 & 2
        if (phase >= 1) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val p = burstAnim.value
                val maxR = size.minDimension * 0.65f
                if (p < 1f) {
                    drawCircle(
                        color = accent.copy(alpha = (1f - p) * 0.45f),
                        radius = maxR * p,
                        center = c,
                        style = Stroke(width = 18f * (1f - p) + 2f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - p) * 0.35f),
                        radius = maxR * p * 0.72f,
                        center = c,
                    )
                }
                for (i in 0 until 20) {
                    val a = i * (2f * PI.toFloat() / 20f) + 0.15f
                    val dist = maxR * (0.28f + p * 0.56f) * (if (i % 2 == 0) 1f else 0.78f)
                    val sx = c.x + cos(a) * dist
                    val sy = c.y + sin(a) * dist
                    drawCircle(
                        color = (if (i % 3 == 0) Color.White else if (i % 2 == 0) accent else secondaryAccent)
                            .copy(alpha = (1f - p * 0.72f).coerceAtLeast(0.18f)),
                        radius = (if (i % 2 == 0) 7f else 4.5f) * (1f - p * 0.4f),
                        center = Offset(sx, sy),
                    )
                }
            }
        }

        if (phase < 2) {
            // Charging / shaking crate phase
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                LootCrateCanvas(
                    accent = if (phase == 1) Color.White else AmberGold,
                    secondaryAccent = NexiCyan,
                    shakePhase = shakeAnim.value,
                    openProgress = burstAnim.value,
                    modifier = Modifier.size(210.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "OPENING LOOT BOX...",
                    color = AmberGold,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.2.sp,
                        fontSize = 16.sp,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Click or tap to reveal",
                    color = CreamMuted.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                )
            }
        } else {
            // Revealed Reward Card
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(240)) + scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 360f),
                ),
            ) {
                val cardShape = RoundedCornerShape(26.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(GlassPanelElevated.copy(alpha = 0.96f), GlassDeep.copy(alpha = 0.98f)),
                            ),
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(accent, GlassBorder, secondaryAccent, accent)),
                            shape = cardShape,
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                        .testTag("loot_reward_card"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Reward Category Badge
                    val badgeLabel = when (reward) {
                        is LootBoxReward.HeroUnlock -> "NEW CHAMPION UNLOCKED"
                        is LootBoxReward.WeaponUnlock -> "NEW WEAPON UNLOCKED"
                        is LootBoxReward.HeroUpgrade -> "CHAMPION STAT UPGRADE"
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.65f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = when (reward) {
                                is LootBoxReward.HeroUnlock -> Icons.Rounded.AutoAwesome
                                is LootBoxReward.WeaponUnlock -> Icons.Rounded.CardGiftcard
                                is LootBoxReward.HeroUpgrade -> Icons.Rounded.Upgrade
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = badgeLabel,
                            color = lighten(accent, 0.25f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp,
                                fontSize = 10.5.sp,
                            ),
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Central Hero / Weapon Showcase
                    when (reward) {
                        is LootBoxReward.HeroUnlock -> {
                            val h = reward.hero
                            Box(
                                modifier = Modifier.size(124.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)),
                                            CircleShape,
                                        ),
                                )
                                HeroAvatarCanvas(hero = h, modifier = Modifier.size(100.dp), showPedestalGlow = false)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = h.displayName.uppercase(),
                                color = CreamParchment,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 24.sp,
                                ),
                            )
                            Spacer(Modifier.height(4.dp))
                            RarityPill(h.title, accent)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = h.perkSummary,
                                color = CreamMuted,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.7f))
                                    .border(1.dp, Color(h.abilityColorHex).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = upgradeIcon(h.abilityIconKey),
                                    contentDescription = h.abilityName,
                                    tint = Color(h.abilityColorHex),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "${h.abilityName}: ${h.abilityDesc}",
                                    color = lighten(Color(h.abilityColorHex), 0.2f),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        is LootBoxReward.WeaponUnlock -> {
                            val w = reward.weapon
                            WeaponGlyphBadge(
                                type = w,
                                borderColor = accent,
                                modifier = Modifier.size(104.dp),
                                animate = true,
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = w.displayName.uppercase(),
                                color = CreamParchment,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 23.sp,
                                ),
                            )
                            Spacer(Modifier.height(4.dp))
                            RarityPill(w.tag, accent)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${w.desc} • ${w.dmg.toInt()} Base DMG",
                                color = CreamMuted,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Now available in your run shops!",
                                color = NexiCyan.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            )
                        }

                        is LootBoxReward.HeroUpgrade -> {
                            val h = reward.hero
                            Box(
                                modifier = Modifier.size(116.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(listOf(LimeXp.copy(alpha = 0.30f), Color.Transparent)),
                                            CircleShape,
                                        ),
                                )
                                HeroAvatarCanvas(hero = h, modifier = Modifier.size(92.dp), showPedestalGlow = false)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = h.displayName.uppercase(),
                                    color = CreamParchment,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 22.sp,
                                    ),
                                )
                                RarityPill("LV +${reward.newLevel}/${GameCatalog.MAX_HERO_STAT_LEVEL}", LimeXp)
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                LootStatDeltaChip(Icons.Rounded.Favorite, "+${reward.hpBonusPct}% HP", Color(0xFFFF6B8B))
                                LootStatDeltaChip(Icons.Rounded.Hardware, "+${reward.dmgBonusPct}% DMG", AmberGold)
                                LootStatDeltaChip(Icons.Rounded.Speed, "+${reward.spdBonusPct}% SPD", LimeXp)
                                LootStatDeltaChip(Icons.Rounded.AutoAwesome, "+${reward.atkSpdBonusPct}% ATK", NexiCyan)
                                if (reward.newLevel % 2 == 0) {
                                    LootStatDeltaChip(Icons.Rounded.Star, "+1% CRIT", EpicViolet)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Total: ${GameCatalog.heroUpgradeSummary(reward.newLevel)}",
                                color = CreamMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Action Buttons
                    when (reward) {
                        is LootBoxReward.HeroUnlock -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ComicButton(
                                    text = "EQUIP",
                                    onClick = { onEquipHero(reward.hero) },
                                    icon = Icons.Rounded.Check,
                                    containerColor = accent,
                                    shadowColor = accent.copy(alpha = 0.72f),
                                    height = 50.dp,
                                    tag = "loot_equip_hero_button",
                                    modifier = Modifier.weight(1f),
                                )
                                ComicButton(
                                    text = if (canOpenAgain) "NEXT ($openAgainCost)" else "DONE",
                                    onClick = if (canOpenAgain) onOpenAgain else onDismiss,
                                    containerColor = if (canOpenAgain) AmberGold else NexiCyan,
                                    shadowColor = if (canOpenAgain) AmberGoldDark else NexiCyanDark,
                                    height = 50.dp,
                                    tag = if (canOpenAgain) "loot_open_again_button" else "loot_done_button",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (canOpenAgain) {
                                    ComicButton(
                                        text = "OPEN ($openAgainCost)",
                                        onClick = onOpenAgain,
                                        icon = Icons.Rounded.CardGiftcard,
                                        containerColor = AmberGold,
                                        shadowColor = AmberGoldDark,
                                        height = 50.dp,
                                        tag = "loot_open_again_button",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                ComicButton(
                                    text = "DONE",
                                    onClick = onDismiss,
                                    containerColor = NexiCyan,
                                    shadowColor = NexiCyanDark,
                                    height = 50.dp,
                                    tag = "loot_done_button",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LootStatDeltaChip(
    icon: ImageVector,
    label: String,
    tint: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            color = lighten(tint, 0.25f),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
            ),
        )
    }
}
