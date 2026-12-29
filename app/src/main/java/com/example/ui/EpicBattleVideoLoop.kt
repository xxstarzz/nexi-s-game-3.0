package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.game.HeroType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Live 60fps battle showcase backing the Start Menu (and fullscreen Live Arena view).
 * Delegates simulation to [MenuBattleSim] and rich 2.5D drawing to [MenuBattleRenderer].
 */
@Composable
fun EpicBattleVideoLoop(
    modifier: Modifier = Modifier,
    selectedHero: HeroType = HeroType.NEXI,
    isFullScreen: Boolean = false,
    onToggleFullScreen: (() -> Unit)? = null,
    showControlsOverlay: Boolean = true,
) {
    val showcaseItem = remember(selectedHero) { mutableStateOf(MenuShowcaseEntry.hero(selectedHero)) }
    val showcaseHero = remember(selectedHero) { mutableStateOf(selectedHero) }
    val sim = remember(selectedHero) { MenuBattleSim(selectedHero) { item, hero ->
        showcaseItem.value = item
        showcaseHero.value = hero
    } }
    val frameTick = remember { mutableLongStateOf(0L) }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val inf = rememberInfiniteTransition(label = "live_battle_ui")
    val recPulse by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rec_pulse",
    )

    // 60fps simulation loop — writes frameTick read ONLY inside Canvas draw block (zero menu recomposition!)
    LaunchedEffect(sim) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                sim.step(dt)
                frameTick.longValue++
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color(0xFF060914))
            .testTag("epic_battle_video_loop"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick.longValue

            val w = size.width
            val h = size.height
            val baseUnit = (size.minDimension / 11.2f).coerceIn(28f, 68f)
            val unit = baseUnit * sim.camZoom
            val ySquash = 0.74f

            val shakeX = if (sim.shakeMag > 0.01f) sin(sim.worldTime * 88f) * unit * 0.16f * sim.shakeMag else 0f
            val shakeY = if (sim.shakeMag > 0.01f) cos(sim.worldTime * 76f) * unit * 0.12f * sim.shakeMag else 0f

            val originX = w * 0.50f + shakeX
            val originY = (if (isFullScreen) h * 0.52f else h * 0.40f) + shakeY

            fun sx(wx: Float): Float = originX + (wx - sim.camX) * unit
            fun sy(wz: Float): Float = originY + (wz - sim.camZ) * unit * ySquash

            // 1. Deep obsidian sky-deck backdrop
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF16244A), Color(0xFF0B1126), Color(0xFF050711)),
                    center = Offset(w * 0.5f, originY),
                    radius = size.maxDimension * 0.85f,
                ),
                size = size,
            )

            // 2. Sweeping diagonal nexus light shafts
            val shaftFrac = ((sim.worldTime * 0.11f) % 1.5f) - 0.25f
            val shaftX = shaftFrac * w
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF2CE8F5).copy(alpha = 0.08f),
                        Color(0xFFFFC247).copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                    start = Offset(shaftX - w * 0.22f, 0f),
                    end = Offset(shaftX + w * 0.14f, h),
                ),
                size = size,
            )

            // 3. Reactive 2.5D Hex-Grid Arena Floor + Scorch Decals + Center Portal
            drawHexArenaFloor(sim, unit, ySquash, originX, originY)
            drawGroundDecals(sim, unit, ySquash, ::sx, ::sy)
            drawCenterNexusPortal(sx(0f), sy(0f), unit, ySquash, sim.worldTime)

            // 4. Distant parallax floating crystal shards
            drawAmbientShards(sim, unit, ySquash, ::sx, ::sy)

            // 5. Shockwave & Anticipation Target Rings
            for (r in sim.rings) {
                val p = (1f - (r.life / r.maxLife)).coerceIn(0f, 1f)
                val rad = if (r.shrinking) r.maxR * unit * (1f - p * 0.82f) else r.maxR * unit * p
                val alpha = if (r.shrinking) (0.28f + p * 0.65f) else (1f - p) * (1f - p) * 0.82f
                drawOval(
                    color = Color(r.colorHex).copy(alpha = alpha),
                    topLeft = Offset(sx(r.x) - rad, sy(r.z) - rad * ySquash),
                    size = Size(rad * 2f, rad * 2f * ySquash),
                    style = Stroke(width = if (r.shrinking) 4.0f else (7.5f * (1f - p) + 1.5f).coerceAtLeast(1.5f)),
                )
            }

            // 6. Footstep Dust Puffs
            for (d in sim.dust) {
                val ratio = (d.life / d.maxLife).coerceIn(0f, 1f)
                val rad = d.radius * unit * (1.25f - ratio * 0.4f)
                drawOval(
                    color = Color(0xFF94A3B8).copy(alpha = ratio * 0.34f),
                    topLeft = Offset(sx(d.x) - rad, sy(d.z) - rad * ySquash),
                    size = Size(rad * 2f, rad * 2f * ySquash),
                )
            }

            // 7. Floating XP / Gold Gems
            for (g in sim.gems) {
                val gx = sx(g.x)
                val bob = sin(sim.worldTime * 5.2f + g.x * 1.4f) * unit * 0.08f
                val gy = sy(g.z) - unit * 0.18f + bob
                val col = Color(g.colorHex)
                drawCircle(col.copy(alpha = 0.25f), unit * 0.24f, Offset(gx, gy))
                val gemPath = Path().apply {
                    val gr = unit * 0.14f
                    moveTo(gx, gy - gr * 1.2f)
                    lineTo(gx + gr * 0.85f, gy)
                    lineTo(gx, gy + gr * 1.2f)
                    lineTo(gx - gr * 0.85f, gy)
                    close()
                }
                drawPath(gemPath, col)
                drawPath(gemPath, Color.White.copy(alpha = 0.78f), style = Stroke(1.3f))
            }

            // 8. Dash Afterimage Ghosts
            for (gh in sim.ghosts) {
                val ratio = (gh.life / gh.maxLife).coerceIn(0f, 1f)
                drawNexiGhost(sx(gh.x), sy(gh.z), unit, gh.facing, ratio * 0.44f, Color(gh.colorHex))
            }

            // 9. Depth-sorted Nexi & Enemies (+ sword-tip ribbon behind/over Nexi)
            drawBladeTrailRibbon(sim, unit, ::sx, ::sy)
            val heroZKey = sim.heroZ
            val sortedEnemies = sim.enemies.sortedBy { it.z }
            var heroDrawn = false
            for (e in sortedEnemies) {
                if (!heroDrawn && e.z >= heroZKey) {
                    drawLiveNexi(sim, sx(sim.heroX), sy(sim.heroZ), unit, ySquash, ::sx, ::sy)
                    heroDrawn = true
                }
                drawMenuEnemy(e, sx(e.x), sy(e.z), unit, sim.worldTime)
            }
            if (!heroDrawn) {
                    drawLiveNexi(sim, sx(sim.heroX), sy(sim.heroZ), unit, ySquash, ::sx, ::sy)
            }
            drawHeroPassiveShowcase(sim, sx(sim.heroX), sy(sim.heroZ) - unit * 0.2f, unit)
            drawRelicShowcase(sim, sx(sim.heroX), sy(sim.heroZ), unit)

            // 10. Thunder Slam Vertical Sky-Bolt Pillar
            if (sim.slamPillarLife > 0f) {
                val pRatio = (sim.slamPillarLife / 0.42f).coerceIn(0f, 1f)
                val px = sx(sim.slamPillarX)
                val py = sy(sim.slamPillarZ)
                val beamW = unit * (1.8f * pRatio + 0.3f)
                val abilityColor = Color(sim.hero.abilityColorHex)
                val abilityRadius = unit * (0.55f + pRatio * 1.25f)
                when (sim.hero.abilityIconKey) {
                    "shield", "aegis" -> {
                        drawOval(abilityColor.copy(alpha = pRatio * 0.30f), Offset(px - abilityRadius, py - abilityRadius * ySquash), Size(abilityRadius * 2f, abilityRadius * 2f * ySquash))
                        drawOval(abilityColor.copy(alpha = pRatio), Offset(px - abilityRadius, py - abilityRadius * ySquash), Size(abilityRadius * 2f, abilityRadius * 2f * ySquash), style = Stroke(5f + pRatio * 3f))
                    }
                    "snowflake" -> {
                        repeat(6) { i ->
                            val a = i * (PI.toFloat() / 3f) + sim.worldTime * 1.4f
                            val dx = cos(a) * abilityRadius
                            val dy = sin(a) * abilityRadius
                            drawLine(abilityColor, Offset(px - dx, py - dy), Offset(px + dx, py + dy), 5f * pRatio, StrokeCap.Round)
                        }
                        drawCircle(Color.White, unit * 0.16f * pRatio, Offset(px, py))
                    }
                    "star", "sun", "fire" -> {
                        drawCircle(abilityColor.copy(alpha = pRatio * 0.28f), abilityRadius, Offset(px, py))
                        repeat(8) { i ->
                            val a = i * (PI.toFloat() / 4f) + sim.worldTime * 1.8f
                            drawLine(abilityColor.copy(alpha = pRatio), Offset(px + cos(a) * abilityRadius * 0.52f, py + sin(a) * abilityRadius * 0.52f), Offset(px + cos(a) * abilityRadius * 1.25f, py + sin(a) * abilityRadius * 1.25f), 4f * pRatio, StrokeCap.Round)
                        }
                    }
                    "poison", "heart" -> {
                        repeat(5) { i ->
                            val a = i * (2f * PI.toFloat() / 5f) + sim.worldTime
                            val r = abilityRadius * (0.55f + (i % 2) * 0.22f)
                            drawCircle(abilityColor.copy(alpha = pRatio * 0.78f), unit * (0.09f + pRatio * 0.08f), Offset(px + cos(a) * r, py + sin(a) * r * ySquash))
                        }
                    }
                    "boomerang", "fang", "prism", "gravity" -> {
                        repeat(if (sim.hero.abilityIconKey == "gravity") 3 else 2) { i ->
                            val r = abilityRadius * (0.42f + i * 0.28f)
                            drawOval(abilityColor.copy(alpha = pRatio * (0.85f - i * 0.16f)), Offset(px - r, py - r * ySquash), Size(r * 2f, r * 2f * ySquash), style = Stroke(3.5f))
                        }
                    }
                    "speed", "run" -> {
                        repeat(5) { i ->
                            val x = px - abilityRadius * (0.9f + i * 0.23f)
                            drawLine(abilityColor.copy(alpha = pRatio * (1f - i * 0.12f)), Offset(x, py - unit * (0.35f + i * 0.08f)), Offset(x, py + unit * (0.35f + i * 0.08f)), 3f, StrokeCap.Round)
                        }
                    }
                    else -> {
                        val bolt = Path().apply {
                            moveTo(px - beamW * 0.2f, 0f); lineTo(px + beamW * 0.45f, py * 0.42f)
                            lineTo(px + beamW * 0.06f, py * 0.42f); lineTo(px + beamW * 0.32f, py)
                            lineTo(px - beamW * 0.42f, py * 0.54f); lineTo(px - beamW * 0.02f, py * 0.54f); close()
                        }
                        drawPath(bolt, abilityColor.copy(alpha = pRatio * 0.75f))
                        drawPath(bolt, Color.White.copy(alpha = pRatio * 0.82f), style = Stroke(2f))
                    }
                }
            }

            // 11. Curved Plasma Slash Crescents & 360° Whirlwind Finisher Ring
            for (sl in sim.slashes) {
                val p = (1f - (sl.life / sl.maxLife)).coerceIn(0f, 1f)
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                val cx = sx(sl.x)
                val cy = sy(sl.z) - unit * 0.35f
                val rad = sl.radius * unit
                val deg = sl.angle * 180f / PI.toFloat()
                val col = Color(sl.colorHex)

                if (sl.isFullRing) {
                    drawOval(
                        color = col.copy(alpha = alpha * 0.48f),
                        topLeft = Offset(cx - rad, cy - rad * ySquash),
                        size = Size(rad * 2f, rad * 2f * ySquash),
                        style = Stroke(width = 24f * (1f - p * 0.35f)),
                    )
                    drawOval(
                        color = Color.White.copy(alpha = alpha * 0.92f),
                        topLeft = Offset(cx - rad * 0.97f, cy - rad * 0.97f * ySquash),
                        size = Size(rad * 1.94f, rad * 1.94f * ySquash),
                        style = Stroke(width = 7f * (1f - p * 0.4f)),
                    )
                } else {
                    val startDeg = deg - 76f * sl.sweepDir
                    val sweepDeg = 152f * sl.sweepDir
                    drawArc(
                        color = col.copy(alpha = alpha * 0.46f),
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = Offset(cx - rad, cy - rad * ySquash),
                        size = Size(rad * 2f, rad * 2f * ySquash),
                        style = Stroke(width = (if (sl.isHeavy) 26f else 18f) * (1f - p * 0.4f), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White.copy(alpha = alpha * 0.94f),
                        startAngle = startDeg + 8f * sl.sweepDir,
                        sweepAngle = sweepDeg * 0.85f,
                        useCenter = false,
                        topLeft = Offset(cx - rad * 0.98f, cy - rad * 0.98f * ySquash),
                        size = Size(rad * 1.96f, rad * 1.96f * ySquash),
                        style = Stroke(width = (if (sl.isHeavy) 8.5f else 6f) * (1f - p * 0.45f), cap = StrokeCap.Round),
                    )
                }
            }

            // 12. Branching Chain Lightning Bolts
            for (b in sim.bolts) {
                val alpha = (b.life / b.maxLife).coerceIn(0f, 1f)
                val p1 = Offset(sx(b.x1), sy(b.z1) - unit * 0.4f)
                val p2 = Offset(sx(b.x2), sy(b.z2) - unit * 0.4f)
                val boltPath = Path().apply {
                    moveTo(p1.x, p1.y)
                    val steps = 5
                    for (k in 1 until steps) {
                        val frac = k.toFloat() / steps
                        val jx = sin((b.seed + k * 13 + sim.worldTime * 42f).toDouble()).toFloat() * unit * 0.44f
                        val jy = cos((b.seed + k * 9 + sim.worldTime * 38f).toDouble()).toFloat() * unit * 0.30f
                        lineTo(p1.x + (p2.x - p1.x) * frac + jx, p1.y + (p2.y - p1.y) * frac + jy)
                    }
                    lineTo(p2.x, p2.y)
                }
                drawPath(boltPath, Color(b.colorHex).copy(alpha = alpha * 0.86f), style = Stroke(9.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(boltPath, Color.White.copy(alpha = alpha), style = Stroke(3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // 13. Enemy Plasma Projectiles with Comet Tails
            for (pr in sim.projectiles) {
                val px = sx(pr.x)
                val py = sy(pr.z) - unit * 0.32f
                val col = Color(pr.colorHex)
                drawLine(col.copy(alpha = 0.45f), Offset(px - pr.vx * unit * 0.08f, py - pr.vz * unit * 0.06f), Offset(px, py), unit * 0.22f, StrokeCap.Round)
                drawCircle(col.copy(alpha = 0.28f), unit * 0.34f, Offset(px, py))
                drawCircle(col, unit * 0.16f, Offset(px, py))
                drawCircle(Color.White, unit * 0.08f, Offset(px, py))
            }

            // Showcase attacks use the featured weapon's own delivery pattern.
            for (fx in sim.weaponEffects) {
                val p = (1f - fx.life / fx.maxLife).coerceIn(0f, 1f)
                val alpha = (fx.life / fx.maxLife).coerceIn(0f, 1f)
                val col = Color(fx.colorHex)
                val x1 = sx(fx.x1)
                val y1 = sy(fx.z1) - unit * 0.42f
                val x2 = sx(fx.x2)
                val y2 = sy(fx.z2) - unit * 0.42f
                when (fx.tag) {
                    "ORBIT" -> {
                        val radius = unit * (0.85f + p * 0.60f)
                        drawOval(col.copy(alpha = alpha * 0.75f), Offset(sx(fx.x1) - radius, sy(fx.z1) - radius * 0.72f), Size(radius * 2f, radius * 1.44f), style = Stroke(5f))
                        repeat(3) { i ->
                            val a = sim.worldTime * 9f + i * (2f * PI.toFloat() / 3f)
                            drawCircle(col, unit * 0.17f, Offset(sx(fx.x1) + cos(a) * radius, sy(fx.z1) + sin(a) * radius * 0.72f))
                        }
                    }
                    "CHAIN", "SHOCK", "CLEAVE" -> {
                        val bolt = Path().apply {
                            moveTo(x1, y1)
                            for (i in 1..5) {
                                val t = i / 6f
                                val j = if (i % 2 == 0) 1f else -1f
                                lineTo(x1 + (x2 - x1) * t - j * unit * 0.16f, y1 + (y2 - y1) * t + j * unit * 0.12f)
                            }
                            lineTo(x2, y2)
                        }
                        drawPath(bolt, col.copy(alpha = alpha * 0.9f), style = Stroke(unit * 0.13f, cap = StrokeCap.Round))
                        drawPath(bolt, Color.White.copy(alpha = alpha), style = Stroke(unit * 0.045f, cap = StrokeCap.Round))
                    }
                    "BEAM" -> {
                        drawLine(col.copy(alpha = alpha * 0.42f), Offset(x1, y1), Offset(x2, y2), unit * 0.28f, StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = alpha), Offset(x1, y1), Offset(x2, y2), unit * 0.07f, StrokeCap.Round)
                    }
                    "RETURN" -> {
                        val t = if (p < 0.5f) p * 2f else (1f - p) * 2f
                        val mx = x1 + (x2 - x1) * t
                        val my = y1 + (y2 - y1) * t - sin(t * PI.toFloat()) * unit * 0.72f
                        drawCircle(col.copy(alpha = alpha * 0.3f), unit * 0.29f, Offset(mx, my))
                        drawCircle(col, unit * 0.16f, Offset(mx, my))
                    }
                    "PULSE", "NOVA", "PULL", "TOXIC" -> {
                        val centerX = if (fx.tag == "TOXIC") x1 else x1 + (x2 - x1) * p
                        val centerY = if (fx.tag == "TOXIC") y1 else y1 + (y2 - y1) * p
                        val radius = unit * (0.26f + p * if (fx.tag == "TOXIC") 1.5f else 1.05f)
                        drawOval(col.copy(alpha = alpha * 0.20f), Offset(centerX - radius, centerY - radius * ySquash), Size(radius * 2f, radius * 2f * ySquash))
                        drawOval(col.copy(alpha = alpha), Offset(centerX - radius, centerY - radius * ySquash), Size(radius * 2f, radius * 2f * ySquash), style = Stroke(4f))
                        if (fx.tag == "TOXIC") repeat(4) { i -> drawCircle(col.copy(alpha = alpha * 0.7f), unit * 0.11f, Offset(centerX + cos(sim.worldTime * 4f + i) * radius * 0.5f, centerY + sin(sim.worldTime * 3f + i) * radius * 0.35f)) }
                    }
                    "LASH" -> {
                        val lash = Path().apply { moveTo(x1, y1); quadraticTo((x1 + x2) * 0.5f, (y1 + y2) * 0.5f - unit * 0.7f, x2, y2) }
                        drawPath(lash, col.copy(alpha = alpha), style = Stroke(unit * 0.16f, cap = StrokeCap.Round))
                    }
                    else -> {
                        val t = p.coerceIn(0f, 1f)
                        val px = x1 + (x2 - x1) * t
                        val py = y1 + (y2 - y1) * t
                        if (fx.tag == "METEOR") drawLine(col.copy(alpha = alpha * 0.6f), Offset(px, py - unit * 1.8f), Offset(px, py), unit * 0.2f, StrokeCap.Round)
                        drawLine(col.copy(alpha = alpha * 0.75f), Offset(px - unit * 0.34f, py - unit * 0.22f), Offset(px, py), unit * 0.10f, StrokeCap.Round)
                        drawCircle(col, unit * 0.17f, Offset(px, py))
                        drawCircle(Color.White.copy(alpha = alpha), unit * 0.065f, Offset(px, py))
                    }
                }
            }

            // 14. Spark Velocity Streaks & Impact Particles
            for (pt in sim.particles) {
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val px = sx(pt.x)
                val py = sy(pt.z) - unit * 0.25f * alpha
                val col = Color(pt.colorHex).copy(alpha = alpha)
                if (pt.isStreak) {
                    drawLine(
                        color = col,
                        start = Offset(px - pt.vx * unit * 0.055f, py - pt.vz * unit * 0.042f),
                        end = Offset(px, py),
                        strokeWidth = pt.size * 0.72f,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawCircle(col, pt.size * (0.4f + alpha * 0.6f), Offset(px, py))
                }
            }

            // 15. White Diamond Impact Starbursts on Crits
            for (sp in sim.sparks) {
                val ratio = (sp.life / sp.maxLife).coerceIn(0f, 1f)
                drawImpactStarburst(sx(sp.x), sy(sp.z) - unit * 0.4f, unit * (0.95f - ratio * 0.3f), Color(sp.colorHex), ratio)
            }

            // 16. Floating Combat Damage & Ability Callouts with Crisp Drop Shadow
            val textShadow = Shadow(color = Color(0xCC04060F), offset = Offset(1.5f, 2f), blurRadius = 4f)
            for (pop in sim.pops) {
                val ratio = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                val progress = 1f - ratio
                val alpha = (when {
                    progress < 0.14f -> progress / 0.14f
                    ratio < 0.32f -> ratio / 0.32f
                    else -> 1f
                }) * (if (isFullScreen) 0.98f else 0.84f)
                val popScale = when {
                    progress < 0.12f -> 0.65f + (progress / 0.12f) * 0.52f
                    progress < 0.24f -> 1.17f - ((progress - 0.12f) / 0.12f) * 0.17f
                    else -> 1f
                }
                val basePx = (if (pop.isCrit) unit * 0.31f else unit * 0.24f).coerceIn(13f, 24f)
                val fontSp = with(density) { basePx.toSp() }
                val layout = textMeasurer.measure(
                    text = pop.text,
                    style = TextStyle(
                        color = Color(pop.colorHex),
                        fontSize = fontSp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        shadow = textShadow,
                    ),
                )
                val px = sx(pop.x)
                val py = sy(pop.z) - unit * (0.95f + progress * 1.18f)
                withTransform({ scale(popScale, popScale, pivot = Offset(px, py)) }) {
                    drawText(layout, topLeft = Offset(px - layout.size.width / 2f, py - layout.size.height / 2f), alpha = alpha)
                }
            }

            // 17. Radial Anime Speed Lines on Dashes, Whirlwinds & Thunder Slams
            drawSpeedLines(sim.speedLineAlpha, sim.worldTime)

            // 18. Impact Screen Flash Pulse
            if (sim.flashAlpha > 0.01f) {
                drawRect(Color(0xFF9DF2FF).copy(alpha = sim.flashAlpha), size = size)
            }

            // 19. Soft vignette keeping foreground UI crisp
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.40f to Color.Transparent,
                        1.0f to Color(0xFF04060F).copy(alpha = if (isFullScreen) 0.42f else 0.54f),
                    ),
                    center = Offset(w * 0.5f, originY),
                    radius = size.maxDimension * 0.78f,
                ),
                size = size,
            )
        }

        if (!isFullScreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 16.dp, end = 16.dp, top = 54.dp)
                    .widthIn(max = 420.dp)
                    .background(Color(0xFF070A16).copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(showcaseItem.value.colorHex).copy(alpha = 0.52f), RoundedCornerShape(16.dp))
                    .height(92.dp),
            ) {
                AsyncImage(
                    model = showcaseItem.value.artId,
                    contentDescription = "${showcaseItem.value.title} collection artwork",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alpha = 0.82f,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                )
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE070A16), Color(0x99070A16), Color(0x33070A16))), RoundedCornerShape(16.dp)))
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "${showcaseItem.value.kind.label} SHOWCASE  ${showcaseItem.value.index}/${showcaseItem.value.total}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color(showcaseItem.value.colorHex)),
                    )
                    Text(
                        text = showcaseItem.value.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, color = Color.White),
                        maxLines = 1,
                    )
                    Text(
                        text = showcaseItem.value.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = Color.White.copy(alpha = 0.92f)),
                        maxLines = 1,
                    )
                }
            }
        }

        // Fullscreen Cinematic Controls Overlay
        if (showControlsOverlay) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 18.dp, start = 16.dp)
                    .background(Color(0xFF070A16).copy(alpha = 0.72f), RoundedCornerShape(20.dp))
                    .border(1.dp, Color(0xFF2CE8F5).copy(alpha = 0.48f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer { alpha = recPulse }
                        .background(Color(0xFFFF1744), CircleShape),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "${showcaseItem.value.kind.label} ${showcaseItem.value.index}/${showcaseItem.value.total} // ${showcaseItem.value.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = Color.White,
                    ),
                )
                Spacer(Modifier.width(5.dp))
                Icon(Icons.Default.ElectricBolt, null, tint = Color(showcaseHero.value.accentColor), modifier = Modifier.size(13.dp))
            }

            if (onToggleFullScreen != null) {
                IconButton(
                    onClick = onToggleFullScreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 12.dp)
                        .testTag("toggle_video_fullscreen"),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF070A16).copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color(0xFF2CE8F5).copy(alpha = 0.55f)),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isFullScreen) "Exit Fullscreen Battle" else "Fullscreen Battle Video",
                                tint = Color(0xFF2CE8F5),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            if (isFullScreen) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${showcaseItem.value.kind.label}: ${showcaseItem.value.title.uppercase()}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.4.sp,
                            color = Color(showcaseHero.value.accentColor),
                        ),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (showcaseItem.value.kind == MenuShowcaseKind.HERO) {
                            "${showcaseHero.value.abilityName} • ${sim.showcaseWeapon.displayName} • ${showcaseItem.value.index}/${showcaseItem.value.total}"
                        } else {
                            "${showcaseItem.value.subtitle} • ${showcaseItem.value.index}/${showcaseItem.value.total}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.82f),
                        ),
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        onClick = { onToggleFullScreen?.invoke() },
                        shape = RoundedCornerShape(24.dp),
                        color = Color(showcaseHero.value.accentColor).copy(alpha = 0.20f),
                        border = BorderStroke(1.2.dp, Color(showcaseHero.value.accentColor)),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 24.dp)) {
                            Text(
                                text = "TAP TO RETURN TO MENU",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = 1.2.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
