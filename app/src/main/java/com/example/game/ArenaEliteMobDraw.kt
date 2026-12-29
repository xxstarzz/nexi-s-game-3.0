package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Physical mutations make an elite trait readable directly on the creature silhouette. */
internal fun DrawScope.drawEliteMutation(e: Enemy, cx: Float, cy: Float, r: Float, worldTime: Float) {
    if (!e.isElite || e.isBoss) return
    val trait = e.eliteTrait ?: return
    val tint = Color(trait.colorHex)
    val pulse = 0.72f + 0.28f * sin(worldTime * 6.2f + e.id)
    val scale = r.coerceAtLeast(8f)
    fun spike(x: Float, height: Float, width: Float, lean: Float = 0f) {
        val horn = Path().apply {
            moveTo(x - width, cy - scale * 0.40f)
            quadraticTo(x - width * 0.75f + lean, cy - scale * (0.60f + height * 0.54f), x + lean, cy - scale * (0.60f + height))
            quadraticTo(x + width * 0.80f + lean, cy - scale * (0.60f + height * 0.50f), x + width, cy - scale * 0.40f)
            close()
        }
        drawPath(horn, Brush.horizontalGradient(listOf(tint.mobShade(0.58f), tint.mobTint(0.30f), tint.mobShade(0.72f)), x - width, x + width))
        drawPath(horn, MobInk, style = Stroke((scale * 0.035f).coerceAtLeast(1.2f), join = StrokeJoin.Round))
        drawLine(Color.White.copy(alpha = 0.42f * pulse), Offset(x - width * 0.28f, cy - scale * 0.53f), Offset(x + lean * 0.72f, cy - scale * (0.60f + height * 0.80f)), (scale * 0.025f).coerceAtLeast(0.9f), StrokeCap.Round)
    }
    when (trait) {
        EliteTrait.BERSERKER -> {
            spike(cx - scale * 0.40f, 0.36f, scale * 0.17f, -scale * 0.08f)
            spike(cx, 0.52f + pulse * 0.05f, scale * 0.20f)
            spike(cx + scale * 0.40f, 0.36f, scale * 0.17f, scale * 0.08f)
            drawLine(Color(0xFFFFA36C).copy(alpha = 0.52f * pulse), Offset(cx - scale * 0.48f, cy - scale * 0.05f), Offset(cx + scale * 0.48f, cy - scale * 0.05f), scale * 0.045f, StrokeCap.Round)
        }
        EliteTrait.FROSTBORN -> {
            for (side in listOf(-1f, 1f)) {
                val px = cx + side * scale * 0.72f
                val crystal = Path().apply {
                    moveTo(px, cy - scale * 0.22f)
                    lineTo(px + side * scale * 0.10f, cy - scale * (0.88f + pulse * 0.08f))
                    lineTo(px + side * scale * 0.32f, cy - scale * 0.46f)
                    lineTo(px + side * scale * 0.16f, cy - scale * 0.18f)
                    close()
                }
                drawPath(crystal, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.92f), tint, tint.mobShade(0.58f)), Offset(px, cy - scale * 0.90f), Offset(px + side * scale * 0.28f, cy - scale * 0.18f)))
                drawPath(crystal, MobInk.copy(alpha = 0.78f), style = Stroke((scale * 0.028f).coerceAtLeast(1f), join = StrokeJoin.Round))
            }
            drawArc(tint.copy(alpha = 0.62f * pulse), 202f, 136f, false, Offset(cx - scale * 0.68f, cy - scale * 0.66f), Size(scale * 1.36f, scale * 0.74f), style = Stroke((scale * 0.045f).coerceAtLeast(1.3f), cap = StrokeCap.Round))
        }
        EliteTrait.STORMLORD -> {
            for (side in listOf(-1f, 1f)) {
                val x = cx + side * scale * 0.36f
                val y0 = cy - scale * 0.44f
                val y1 = cy - scale * (0.93f + pulse * 0.08f)
                drawLine(MobInk, Offset(x, y0), Offset(x + side * scale * 0.12f, y1), (scale * 0.13f).coerceAtLeast(2f), StrokeCap.Round)
                drawLine(tint, Offset(x, y0), Offset(x + side * scale * 0.12f, y1), (scale * 0.075f).coerceAtLeast(1.5f), StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.85f * pulse), Offset(x + side * scale * 0.10f, y1), Offset(x + side * scale * 0.32f, y1 - scale * 0.12f), (scale * 0.035f).coerceAtLeast(1f), StrokeCap.Round)
            }
        }
        EliteTrait.IRONCLAD -> {
            for (side in listOf(-1f, 1f)) {
                val plate = Path().apply {
                    moveTo(cx + side * scale * 0.34f, cy - scale * 0.48f)
                    lineTo(cx + side * scale * 0.86f, cy - scale * 0.62f)
                    lineTo(cx + side * scale * 1.00f, cy - scale * 0.15f)
                    lineTo(cx + side * scale * 0.76f, cy + scale * 0.02f)
                    lineTo(cx + side * scale * 0.38f, cy - scale * 0.10f)
                    close()
                }
                drawPath(plate, Brush.linearGradient(listOf(tint.mobTint(0.35f), tint, tint.mobShade(0.48f)), Offset(cx, cy - scale * 0.55f), Offset(cx + side * scale, cy)))
                drawPath(plate, MobInk, style = Stroke((scale * 0.04f).coerceAtLeast(1.4f), join = StrokeJoin.Round))
                drawCircle(Color.White.copy(alpha = 0.72f * pulse), (scale * 0.045f).coerceAtLeast(1.5f), Offset(cx + side * scale * 0.73f, cy - scale * 0.31f))
            }
            drawRoundRect(tint.copy(alpha = 0.42f), Offset(cx - scale * 0.28f, cy - scale * 0.30f), Size(scale * 0.56f, scale * 0.14f), CornerRadius(scale * 0.06f))
        }
    }
}

internal fun DrawScope.drawIceKnight(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    facingSign: Float,
    worldTime: Float,
) {
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    val bob = sin(e.walkPhase * 2f) * r * 0.05f * e.moveRatio.coerceAtMost(1f)
    val cy = y + bob
    val strideSway = sin(e.walkPhase) * r * 0.12f * e.moveRatio.coerceAtMost(1f)
    drawArticulatedBipedLegs(e, sx, cy, r, dark.mobShade(0.85f), Color(0xFF1E3A8A), hipSpread = 0.34f, legLen = 0.78f)

    // Articulated sword arm + frost broadsword (pulls back on windup, slashes down on attack, sways with stride)
    val swShoulder = Offset(sx + facingSign * r * 0.66f, cy - r * 0.24f)
    val swElbow = Offset(
        swShoulder.x + facingSign * r * (0.30f - windup * 0.14f + atk * 0.22f),
        swShoulder.y + r * (0.14f - windup * 0.26f + atk * 0.24f) + strideSway * 0.4f,
    )
    val swHand = Offset(
        swElbow.x + facingSign * r * (0.16f + atk * 0.22f),
        swElbow.y - r * (0.10f + windup * 0.20f - atk * 0.32f) + strideSway * 0.7f,
    )
    drawArticulatedArm(swShoulder, swElbow, swHand, base, light, Color(0xFFBAE6FD), r * 0.22f, r * 0.15f)
    val bladeDeg = facingSign * (-28f - windup * 44f + atk * 108f) + strideSway / r * 14f
    withTransform({ rotate(bladeDeg, swHand) }) {
        val blade = Path().apply {
            moveTo(swHand.x - r * 0.08f, swHand.y)
            lineTo(swHand.x - r * 0.11f, swHand.y - r * 0.88f)
            lineTo(swHand.x, swHand.y - r * 1.12f)
            lineTo(swHand.x + r * 0.11f, swHand.y - r * 0.88f)
            lineTo(swHand.x + r * 0.08f, swHand.y)
            close()
        }
        drawPath(blade, Brush.verticalGradient(listOf(Color.White, Color(0xFF7DD3FC), Color(0xFF0284C7)), swHand.y - r * 1.12f, swHand.y))
        drawPath(blade, MobInk, style = Stroke(2f, join = StrokeJoin.Round))
        drawRoundRect(Color(0xFFFBBF24), Offset(swHand.x - r * 0.22f, swHand.y - r * 0.06f), Size(r * 0.44f, r * 0.12f), CornerRadius(3f))
        drawRoundRect(MobInk, Offset(swHand.x - r * 0.22f, swHand.y - r * 0.06f), Size(r * 0.44f, r * 0.12f), CornerRadius(3f), style = Stroke(1.6f))
    }

    // Glacial breastplate & layered pauldrons
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), cy - r, cy + r * 0.6f), Offset(sx - r * 0.72f, cy - r * 0.56f), Size(r * 1.44f, r * 1.06f), CornerRadius(r * 0.24f))
    drawRoundRect(MobInk, Offset(sx - r * 0.72f, cy - r * 0.56f), Size(r * 1.44f, r * 1.06f), CornerRadius(r * 0.24f), style = Stroke(2.6f))
    // Chest frost crest
    drawLine(Color(0xFFE0F2FE), Offset(sx, cy - r * 0.34f), Offset(sx, cy + r * 0.22f), 2.8f, StrokeCap.Round)
    drawLine(Color(0xFFE0F2FE), Offset(sx - r * 0.24f, cy - r * 0.06f), Offset(sx + r * 0.24f, cy - r * 0.06f), 2.8f, StrokeCap.Round)
    for (side in listOf(-1f, 1f)) {
        drawOval(dark.mobShade(0.8f), Offset(sx + side * r * 0.62f - r * 0.26f, cy - r * 0.56f), Size(r * 0.52f, r * 0.40f))
        drawOval(MobInk, Offset(sx + side * r * 0.62f - r * 0.26f, cy - r * 0.56f), Size(r * 0.52f, r * 0.40f), style = Stroke(2.1f))
    }

    // Crested glacial knight helm + fluttering plume
    val plumeWave = sin(worldTime * 9f + e.id) * r * 0.10f
    val plume = Path().apply {
        moveTo(sx, cy - r * 0.94f)
        quadraticTo(sx - facingSign * r * 0.52f, cy - r * 1.56f + plumeWave, sx - facingSign * r * 0.72f, cy - r * 1.06f + plumeWave)
        quadraticTo(sx - facingSign * r * 0.26f, cy - r * 1.10f, sx, cy - r * 0.86f)
        close()
    }
    drawPath(plume, Color(0xFF38BDF8))
    drawPath(plume, MobInk, style = Stroke(2f, join = StrokeJoin.Round))
    drawRoundRect(Brush.verticalGradient(listOf(light, base), cy - r * 1.0f, cy - r * 0.35f), Offset(sx - r * 0.54f, cy - r * 0.98f), Size(r * 1.08f, r * 0.64f), CornerRadius(r * 0.26f))
    drawRoundRect(MobInk, Offset(sx - r * 0.54f, cy - r * 0.98f), Size(r * 1.08f, r * 0.64f), CornerRadius(r * 0.26f), style = Stroke(2.4f))
    drawRoundRect(Color(0xFF0F172A), Offset(sx - r * 0.40f, cy - r * 0.72f), Size(r * 0.80f, r * 0.24f), CornerRadius(5f))
    drawTrackingEyes(e, sx, cy - r * 0.60f, r * 0.76f, Color(0xFF38BDF8), angry = true, glowPupil = true)

    // Off-hand frosted heater shield (braces forward during attack/walk)
    val shX = sx - facingSign * r * (0.76f - atk * 0.14f)
    val shY = cy - r * 0.04f - strideSway * 0.5f
    val shield = Path().apply {
        moveTo(shX - r * 0.26f, shY - r * 0.34f)
        lineTo(shX + r * 0.26f, shY - r * 0.34f)
        lineTo(shX + r * 0.24f, shY + r * 0.18f)
        lineTo(shX, shY + r * 0.44f)
        lineTo(shX - r * 0.24f, shY + r * 0.18f)
        close()
    }
    drawPath(shield, Color(0xFF0284C7))
    drawPath(shield, MobInk, style = Stroke(2.2f, join = StrokeJoin.Round))
    drawCircle(Color(0xFFE0F2FE), radius = r * 0.10f, center = Offset(shX, shY))
}

internal fun DrawScope.drawBoneMage(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    facingSign: Float,
    worldTime: Float,
) {
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    val hover = sin(worldTime * 4.5f + e.id) * r * 0.06f
    val cy = y + hover
    val move = e.moveRatio.coerceAtMost(1f)
    val robeFlutter = sin(worldTime * 8f + e.walkPhase) * r * 0.08f * move
    val robeTrail = -facingSign * r * 0.18f * move
    drawArticulatedBipedLegs(e, sx, cy, r, Color(0xFFCBD5E1), Color(0xFF334155), hipSpread = 0.28f, legLen = 0.76f)

    // Tattered necromancer robe + bone ribcage front (flutters backwards when gliding)
    val robe = Path().apply {
        moveTo(sx - r * 0.56f, cy - r * 0.46f)
        lineTo(sx + r * 0.56f, cy - r * 0.46f)
        lineTo(sx + r * 0.80f + robeTrail, cy + r * 0.56f + robeFlutter)
        lineTo(sx + r * 0.30f + robeTrail * 0.7f, cy + r * 0.40f)
        lineTo(sx + robeTrail * 0.5f, cy + r * 0.62f + robeFlutter)
        lineTo(sx - r * 0.30f + robeTrail * 0.7f, cy + r * 0.40f)
        lineTo(sx - r * 0.80f + robeTrail, cy + r * 0.56f - robeFlutter)
        close()
    }
    drawPath(robe, Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)), cy - r * 0.5f, cy + r * 0.65f))
    drawPath(robe, MobInk, style = Stroke(2.4f, join = StrokeJoin.Round))
    for (rib in 0..2) {
        val ry = cy - r * 0.24f + rib * r * 0.16f
        drawLine(Color(0xFFF1F5F9), Offset(sx - r * 0.28f, ry), Offset(sx + r * 0.28f, ry), 2.8f, StrokeCap.Round)
    }

    // Articulated bony casting arm + skull orb staff
    val lift = (windup * 0.24f + atk * 0.32f) * r
    val stShoulder = Offset(sx + facingSign * r * 0.54f, cy - r * 0.26f)
    val stElbow = Offset(stShoulder.x + facingSign * r * 0.26f, stShoulder.y + r * 0.16f - lift * 0.4f)
    val stHand = Offset(stShoulder.x + facingSign * r * 0.38f, stShoulder.y - r * 0.08f - lift)
    drawArticulatedArm(stShoulder, stElbow, stHand, Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFFF8FAFC), r * 0.15f, r * 0.12f)
    drawLine(Color(0xFF78350F), Offset(stHand.x, stHand.y + r * 0.52f), Offset(stHand.x, stHand.y - r * 0.72f), 4.2f, StrokeCap.Round)
    drawLine(MobInk, Offset(stHand.x, stHand.y + r * 0.52f), Offset(stHand.x, stHand.y - r * 0.72f), 1.6f, StrokeCap.Round)
    val orbR = r * (0.24f + windup * 0.14f + atk * 0.14f)
    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.38f), radius = orbR * 1.45f, center = Offset(stHand.x, stHand.y - r * 0.80f))
    drawCircle(Color(0xFF7DD3FC), radius = orbR, center = Offset(stHand.x, stHand.y - r * 0.80f))
    drawCircle(MobInk, radius = orbR, center = Offset(stHand.x, stHand.y - r * 0.80f), style = Stroke(2f))

    // Floating open spellbook on off-hand side
    val bkX = sx - facingSign * r * 0.76f
    val bkY = cy - r * 0.05f + sin(worldTime * 6f + e.id) * r * 0.08f
    drawRoundRect(Color(0xFF7C3AED), Offset(bkX - r * 0.24f, bkY - r * 0.18f), Size(r * 0.48f, r * 0.36f), CornerRadius(4f))
    drawRoundRect(Color(0xFFF8FAFC), Offset(bkX - r * 0.18f, bkY - r * 0.12f), Size(r * 0.36f, r * 0.24f), CornerRadius(2f))
    drawRoundRect(MobInk, Offset(bkX - r * 0.24f, bkY - r * 0.18f), Size(r * 0.48f, r * 0.36f), CornerRadius(4f), style = Stroke(1.8f))

    // Hooded horned skull
    val hood = Path().apply {
        moveTo(sx - r * 0.62f, cy - r * 0.36f)
        cubicTo(sx - r * 0.64f, cy - r * 1.24f, sx + r * 0.64f, cy - r * 1.24f, sx + r * 0.62f, cy - r * 0.36f)
        close()
    }
    drawPath(hood, Color(0xFF334155))
    drawPath(hood, MobInk, style = Stroke(2.4f))
    drawCircle(Brush.radialGradient(listOf(Color.White, light, base), Offset(sx - r * 0.1f, cy - r * 0.68f), r * 0.5f), radius = r * 0.44f, center = Offset(sx, cy - r * 0.62f))
    drawCircle(MobInk, radius = r * 0.44f, center = Offset(sx, cy - r * 0.62f), style = Stroke(2.2f))
    drawTrackingEyes(e, sx, cy - r * 0.64f, r * 0.72f, Color(0xFF38BDF8), angry = true, glowPupil = true)
}

internal fun DrawScope.drawIronBrute(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    facingSign: Float,
) {
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    val bob = sin(e.walkPhase * 2f) * r * 0.05f * e.moveRatio.coerceAtMost(1f)
    val cy = y + bob
    val bruteSway = cos(e.walkPhase) * r * 0.15f * e.moveRatio.coerceAtMost(1f)
    drawArticulatedBipedLegs(e, sx, cy, r, dark.mobShade(0.72f), Color(0xFF334155), hipSpread = 0.42f, legLen = 0.76f)

    // Back-hand fist counter-sways with stride
    val offSh = Offset(sx - facingSign * r * 0.76f, cy - r * 0.28f)
    val offEl = Offset(offSh.x - facingSign * r * 0.20f, offSh.y + r * 0.22f - bruteSway * 0.4f)
    val offHd = Offset(offEl.x - facingSign * r * 0.06f, offEl.y + r * 0.22f - bruteSway * 0.7f)
    drawArticulatedArm(offSh, offEl, offHd, base, dark, Color(0xFF64748B), r * 0.26f, r * 0.20f)

    // Hulking strapped torso + spiked iron shoulder pauldrons
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), cy - r, cy + r * 0.65f), Offset(sx - r * 0.84f, cy - r * 0.72f), Size(r * 1.68f, r * 1.28f), CornerRadius(r * 0.28f))
    drawRoundRect(MobInk, Offset(sx - r * 0.84f, cy - r * 0.72f), Size(r * 1.68f, r * 1.28f), CornerRadius(r * 0.28f), style = Stroke(2.8f))
    // Iron chest harness + belt buckle
    drawLine(Color(0xFF475569), Offset(sx - r * 0.74f, cy - r * 0.56f), Offset(sx + r * 0.74f, cy + r * 0.14f), r * 0.14f, StrokeCap.Round)
    drawRect(Color(0xFF334155), Offset(sx - r * 0.82f, cy + r * 0.18f), Size(r * 1.64f, r * 0.22f))
    drawCircle(Color(0xFFFBBF24), radius = r * 0.14f, center = Offset(sx, cy + r * 0.29f))
    for (side in listOf(-1f, 1f)) {
        val px = sx + side * r * 0.82f
        val py = cy - r * 0.44f
        drawOval(Color(0xFF475569), Offset(px - r * 0.30f, py - r * 0.24f), Size(r * 0.60f, r * 0.48f))
        drawOval(MobInk, Offset(px - r * 0.30f, py - r * 0.24f), Size(r * 0.60f, r * 0.48f), style = Stroke(2.2f))
        val sp = Path().apply { moveTo(px - r * 0.10f, py - r * 0.20f); lineTo(px + side * r * 0.14f, py - r * 0.52f); lineTo(px + r * 0.10f, py - r * 0.20f); close() }
        drawPath(sp, Color(0xFFE2E8F0)); drawPath(sp, MobInk, style = Stroke(1.8f))
    }

    // Minotaur bull horns + tusks
    val hl = Path().apply { moveTo(sx - r * 0.50f, cy - r * 0.68f); quadraticTo(sx - r * 1.05f, cy - r * 1.02f, sx - r * 0.86f, cy - r * 1.32f); lineTo(sx - r * 0.28f, cy - r * 0.74f); close() }
    val hr = Path().apply { moveTo(sx + r * 0.50f, cy - r * 0.68f); quadraticTo(sx + r * 1.05f, cy - r * 1.02f, sx + r * 0.86f, cy - r * 1.32f); lineTo(sx + r * 0.28f, cy - r * 0.74f); close() }
    drawPath(hl, Color(0xFFF1F5F9)); drawPath(hl, MobInk, style = Stroke(2.2f))
    drawPath(hr, Color(0xFFF1F5F9)); drawPath(hr, MobInk, style = Stroke(2.2f))
    drawTrackingEyes(e, sx, cy - r * 0.34f, r, Color(0xFFFDE047), angry = true)

    // Articulated weapon arm + double-headed war axe
    val axeSh = Offset(sx + facingSign * r * 0.78f, cy - r * 0.26f)
    val axeEl = Offset(axeSh.x + facingSign * r * (0.28f - windup * 0.16f + atk * 0.20f), axeSh.y + r * (0.12f - windup * 0.24f + atk * 0.24f) + bruteSway * 0.4f)
    val axeHd = Offset(axeEl.x + facingSign * r * (0.16f + atk * 0.18f), axeEl.y - r * (0.06f + windup * 0.22f - atk * 0.30f) + bruteSway * 0.7f)
    drawArticulatedArm(axeSh, axeEl, axeHd, base, dark, Color(0xFF475569), r * 0.26f, r * 0.20f)
    withTransform({ rotate(facingSign * (-22f - windup * 48f + atk * 112f) + bruteSway / r * 12f, axeHd) }) {
        drawLine(Color(0xFF78350F), Offset(axeHd.x, axeHd.y + r * 0.28f), Offset(axeHd.x, axeHd.y - r * 0.96f), 5.2f, StrokeCap.Round)
        val axeHead = Path().apply {
            moveTo(axeHd.x - r * 0.42f, axeHd.y - r * 0.96f)
            quadraticTo(axeHd.x, axeHd.y - r * 0.78f, axeHd.x + r * 0.42f, axeHd.y - r * 0.96f)
            lineTo(axeHd.x + r * 0.34f, axeHd.y - r * 0.50f)
            quadraticTo(axeHd.x, axeHd.y - r * 0.66f, axeHd.x - r * 0.34f, axeHd.y - r * 0.50f)
            close()
        }
        drawPath(axeHead, Color(0xFFCBD5E1))
        drawPath(axeHead, MobInk, style = Stroke(2.2f, join = StrokeJoin.Round))
    }
}

internal fun DrawScope.drawObsidianBrute(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    facingSign: Float,
    worldTime: Float,
) {
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    val bob = sin(e.walkPhase * 2f) * r * 0.05f * e.moveRatio.coerceAtMost(1f)
    val cy = y + bob
    val hammerSway = cos(e.walkPhase) * r * 0.14f * e.moveRatio.coerceAtMost(1f)
    val magmaPulse = 0.85f + sin(worldTime * 7f + e.id) * 0.15f
    drawArticulatedBipedLegs(e, sx, cy, r, Color(0xFF1E293B), Color(0xFF0F172A), hipSpread = 0.42f, legLen = 0.78f)

    // Jagged volcanic obsidian hull + glowing magma chest furnace
    val torso = Path().apply {
        moveTo(sx - r * 0.92f, cy - r * 0.54f)
        lineTo(sx - r * 0.52f, cy - r * 0.88f)
        lineTo(sx + r * 0.52f, cy - r * 0.88f)
        lineTo(sx + r * 0.92f, cy - r * 0.54f)
        lineTo(sx + r * 0.78f, cy + r * 0.56f)
        lineTo(sx - r * 0.78f, cy + r * 0.56f)
        close()
    }
    drawPath(torso, Brush.verticalGradient(listOf(light, base, dark), cy - r, cy + r * 0.6f))
    drawPath(torso, MobInk, style = Stroke(3f, join = StrokeJoin.Round))
    // Glowing magma veins & chest core
    drawLine(Color(0xFFFF6B35), Offset(sx - r * 0.46f, cy - r * 0.10f), Offset(sx - r * 0.18f, cy + r * 0.12f), 3.4f, StrokeCap.Round)
    drawLine(Color(0xFFFF6B35), Offset(sx + r * 0.46f, cy - r * 0.10f), Offset(sx + r * 0.18f, cy + r * 0.12f), 3.4f, StrokeCap.Round)
    drawCircle(Color(0xFFFF6B35), radius = r * 0.25f * magmaPulse, center = Offset(sx, cy + r * 0.12f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.13f * magmaPulse, center = Offset(sx, cy + r * 0.12f))

    // Jagged basalt crystal horns
    for (side in listOf(-1f, 1f)) {
        val h = Path().apply {
            moveTo(sx + side * r * 0.44f, cy - r * 0.82f)
            lineTo(sx + side * r * 0.96f, cy - r * 1.38f)
            lineTo(sx + side * r * 0.20f, cy - r * 0.86f)
            close()
        }
        drawPath(h, Color(0xFFFF6B35))
        drawPath(h, MobInk, style = Stroke(2f, join = StrokeJoin.Round))
    }
    drawTrackingEyes(e, sx, cy - r * 0.36f, r, Color(0xFFFF6B35), angry = true, glowPupil = true)

    // Articulated arm swinging molten magma great-hammer
    val hmSh = Offset(sx + facingSign * r * 0.82f, cy - r * 0.28f)
    val hmEl = Offset(hmSh.x + facingSign * r * (0.26f - windup * 0.14f + atk * 0.22f), hmSh.y + r * (0.10f - windup * 0.24f + atk * 0.26f) + hammerSway * 0.4f)
    val hmHd = Offset(hmEl.x + facingSign * r * (0.14f + atk * 0.18f), hmEl.y - r * (0.06f + windup * 0.22f - atk * 0.32f) + hammerSway * 0.7f)
    drawArticulatedArm(hmSh, hmEl, hmHd, base, dark, Color(0xFF0F172A), r * 0.26f, r * 0.20f)
    withTransform({ rotate(facingSign * (-18f - windup * 52f + atk * 116f) + hammerSway / r * 12f, hmHd) }) {
        drawLine(Color(0xFF334155), Offset(hmHd.x, hmHd.y + r * 0.24f), Offset(hmHd.x, hmHd.y - r * 0.90f), 5.2f, StrokeCap.Round)
        drawRoundRect(Color(0xFF1E293B), Offset(hmHd.x - r * 0.36f, hmHd.y - r * 1.12f), Size(r * 0.72f, r * 0.44f), CornerRadius(6f))
        drawRoundRect(Color(0xFFFF6B35), Offset(hmHd.x - r * 0.24f, hmHd.y - r * 1.00f), Size(r * 0.48f, r * 0.20f), CornerRadius(4f))
        drawRoundRect(MobInk, Offset(hmHd.x - r * 0.36f, hmHd.y - r * 1.12f), Size(r * 0.72f, r * 0.44f), CornerRadius(6f), style = Stroke(2.2f))
    }
}

internal fun DrawScope.drawStoneGolem(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
) {
    val hover = sin(worldTime * 4.2f + e.id) * r * 0.06f
    val cy = y + hover
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    drawArticulatedBipedLegs(e, sx, cy, r, dark, Color(0xFF334155), hipSpread = 0.44f, legLen = 0.74f, strideScale = 0.8f)

    // Floating boulder fists (alternating stride rhythm + punch lunge)
    for (side in listOf(-1f, 1f)) {
        val punch = atk * r * 0.44f - windup * r * 0.22f
        val fx = sx + side * r * 1.18f + sin(e.facing) * punch * 0.55f
        val fy = cy + r * 0.06f + sin(e.walkPhase) * side * r * 0.20f * e.moveRatio.coerceAtMost(1f) + punch * 0.35f
        drawRoundRect(dark, Offset(fx - r * 0.28f, fy - r * 0.28f), Size(r * 0.56f, r * 0.56f), CornerRadius(r * 0.14f))
        drawCircle(Color(0xFFF59E0B), radius = r * 0.09f, center = Offset(fx, fy))
        drawRoundRect(MobInk, Offset(fx - r * 0.28f, fy - r * 0.28f), Size(r * 0.56f, r * 0.56f), CornerRadius(r * 0.14f), style = Stroke(2.4f))
    }

    // Faceted rock monolith + floating shoulder stones
    val rock = Path().apply {
        moveTo(sx - r * 0.90f, cy - r * 0.34f)
        lineTo(sx - r * 0.66f, cy - r * 0.96f)
        lineTo(sx + r * 0.66f, cy - r * 0.96f)
        lineTo(sx + r * 0.90f, cy - r * 0.34f)
        lineTo(sx + r * 0.72f, cy + r * 0.56f)
        lineTo(sx - r * 0.72f, cy + r * 0.56f)
        close()
    }
    drawPath(rock, Brush.verticalGradient(listOf(light, base, dark), cy - r, cy + r * 0.6f))
    drawPath(rock, MobInk, style = Stroke(2.8f, join = StrokeJoin.Round))
    drawLine(MobInk.copy(alpha = 0.45f), Offset(sx - r * 0.52f, cy - r * 0.68f), Offset(sx - r * 0.18f, cy - r * 0.32f), 2.4f)
    drawCircle(Color(0xFFF59E0B), radius = r * 0.22f, center = Offset(sx, cy + r * 0.12f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.11f, center = Offset(sx, cy + r * 0.12f))
    drawTrackingEyes(e, sx, cy - r * 0.38f, r, Color(0xFFFDE047), angry = true, glowPupil = true)
}

internal fun DrawScope.drawFrostGiant(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    facingSign: Float,
    worldTime: Float,
) {
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    val bob = sin(e.walkPhase * 2f) * r * 0.05f * e.moveRatio.coerceAtMost(1f)
    val cy = y + bob
    val maulSway = cos(e.walkPhase) * r * 0.15f * e.moveRatio.coerceAtMost(1f)
    drawArticulatedBipedLegs(e, sx, cy, r, dark, Color(0xFF0369A1), hipSpread = 0.44f, legLen = 0.78f, strideScale = 0.82f)

    // Glacial torso + icicle shoulder armor
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), cy - r, cy + r * 0.65f), Offset(sx - r * 0.88f, cy - r * 0.86f), Size(r * 1.76f, r * 1.44f), CornerRadius(r * 0.24f))
    drawRoundRect(MobInk, Offset(sx - r * 0.88f, cy - r * 0.86f), Size(r * 1.76f, r * 1.44f), CornerRadius(r * 0.24f), style = Stroke(2.8f))
    // Frozen beard/jaw crest & permafrost core
    val beard = Path().apply {
        moveTo(sx - r * 0.48f, cy - r * 0.14f)
        lineTo(sx - r * 0.28f, cy + r * 0.26f)
        lineTo(sx, cy + r * 0.04f)
        lineTo(sx + r * 0.28f, cy + r * 0.26f)
        lineTo(sx + r * 0.48f, cy - r * 0.14f)
        close()
    }
    drawPath(beard, Color(0xFFE0F2FE)); drawPath(beard, MobInk, style = Stroke(1.8f))
    val crown = Path().apply {
        moveTo(sx - r * 0.66f, cy - r * 0.84f)
        lineTo(sx - r * 0.42f, cy - r * 1.38f)
        lineTo(sx, cy - r * 0.98f)
        lineTo(sx + r * 0.42f, cy - r * 1.38f)
        lineTo(sx + r * 0.66f, cy - r * 0.84f)
        close()
    }
    drawPath(crown, Color(0xFFBAE6FD)); drawPath(crown, MobInk, style = Stroke(2.2f))
    drawTrackingEyes(e, sx, cy - r * 0.44f, r, Color(0xFF38BDF8), angry = true, glowPupil = true)

    // Articulated giant arm swinging jagged ice maul
    val maulSh = Offset(sx + facingSign * r * 0.84f, cy - r * 0.30f)
    val maulEl = Offset(maulSh.x + facingSign * r * (0.28f - windup * 0.14f + atk * 0.20f), maulSh.y + r * (0.14f - windup * 0.24f + atk * 0.24f) + maulSway * 0.4f)
    val maulHd = Offset(maulEl.x + facingSign * r * (0.12f + atk * 0.18f), maulEl.y - r * (0.04f + windup * 0.20f - atk * 0.30f) + maulSway * 0.7f)
    drawArticulatedArm(maulSh, maulEl, maulHd, base, dark, Color(0xFFBAE6FD), r * 0.24f, r * 0.18f)
    withTransform({ rotate(facingSign * (-16f - windup * 44f + atk * 108f) + maulSway / r * 12f, maulHd) }) {
        drawLine(Color(0xFF0369A1), Offset(maulHd.x, maulHd.y + r * 0.22f), Offset(maulHd.x, maulHd.y - r * 0.88f), 5f, StrokeCap.Round)
        drawRoundRect(Color(0xFF7DD3FC), Offset(maulHd.x - r * 0.34f, maulHd.y - r * 1.10f), Size(r * 0.68f, r * 0.42f), CornerRadius(6f))
        drawRoundRect(MobInk, Offset(maulHd.x - r * 0.34f, maulHd.y - r * 1.10f), Size(r * 0.68f, r * 0.42f), CornerRadius(6f), style = Stroke(2f))
    }
}

internal fun DrawScope.drawVerdantTreant(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    worldTime: Float,
) {
    val sway = sin(worldTime * 3.8f + e.id) * r * 0.05f
    val bob = sin(e.walkPhase * 2f) * r * 0.04f * e.moveRatio.coerceAtMost(1f)
    val cy = y + sway + bob
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    drawArticulatedBipedLegs(e, sx, cy, r, Color(0xFF78350F), Color(0xFF451A03), hipSpread = 0.40f, legLen = 0.78f, strideScale = 0.85f)

    // Articulated vine-wrapped branch fists
    for (side in listOf(-1f, 1f)) {
        val reach = atk * r * 0.40f - windup * r * 0.18f
        val branchSway = cos(e.walkPhase) * side * r * 0.16f * e.moveRatio.coerceAtMost(1f)
        val sh = Offset(sx + side * r * 0.76f, cy - r * 0.24f)
        val el = Offset(sh.x + side * r * 0.26f, sh.y + r * 0.14f + reach * 0.25f + branchSway * 0.4f)
        val hd = Offset(el.x + side * r * 0.14f, el.y + r * 0.20f + reach * 0.35f + branchSway * 0.7f)
        drawArticulatedArm(sh, el, hd, Color(0xFF78350F), Color(0xFF92400E), Color(0xFF15803D), r * 0.22f, r * 0.20f)
    }

    // Gnarled bark trunk + amber sap heartwood core
    drawRoundRect(Brush.verticalGradient(listOf(light, base, dark), cy - r * 0.9f, cy + r * 0.6f), Offset(sx - r * 0.76f, cy - r * 0.84f), Size(r * 1.52f, r * 1.44f), CornerRadius(r * 0.28f))
    drawRoundRect(MobInk, Offset(sx - r * 0.76f, cy - r * 0.84f), Size(r * 1.52f, r * 1.44f), CornerRadius(r * 0.28f), style = Stroke(2.6f))
    drawCircle(Color(0xFF4ADE80), radius = r * 0.20f, center = Offset(sx, cy + r * 0.16f))
    drawCircle(Color(0xFFFEF08A), radius = r * 0.10f, center = Offset(sx, cy + r * 0.16f))

    // Antler branches + layered lush canopy + blossoms
    drawLine(Color(0xFF78350F), Offset(sx - r * 0.42f, cy - r * 0.82f), Offset(sx - r * 0.86f, cy - r * 1.24f), 4.6f, StrokeCap.Round)
    drawLine(Color(0xFF78350F), Offset(sx + r * 0.42f, cy - r * 0.82f), Offset(sx + r * 0.86f, cy - r * 1.24f), 4.6f, StrokeCap.Round)
    drawCircle(Color(0xFF15803D), radius = r * 0.50f, center = Offset(sx - r * 0.42f, cy - r * 0.98f))
    drawCircle(Color(0xFF16A34A), radius = r * 0.50f, center = Offset(sx + r * 0.42f, cy - r * 0.98f))
    drawCircle(Color(0xFF4ADE80), radius = r * 0.56f, center = Offset(sx, cy - r * 1.14f))
    drawCircle(Color(0xFFF472B6), radius = r * 0.12f, center = Offset(sx - r * 0.26f, cy - r * 1.16f))
    drawCircle(Color(0xFFFDE047), radius = r * 0.11f, center = Offset(sx + r * 0.34f, cy - r * 0.96f))
    drawTrackingEyes(e, sx, cy - r * 0.34f, r, Color(0xFFA3E635), angry = true, glowPupil = true)
}

internal fun DrawScope.drawGoldenGoblin(
    e: Enemy,
    sx: Float,
    sy: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    facingSign: Float,
    worldTime: Float,
) {
    val pulse = 1.0f + sin(worldTime * 10f) * 0.08f
    val move = e.moveRatio.coerceAtMost(1.2f)
    val bob = sin(e.walkPhase * 2f) * r * 0.08f * move
    val cy = y + bob
    val sprintLean = facingSign * 16f * move

    drawOval(
        color = Color(0xFFFFD43B).copy(alpha = 0.88f),
        topLeft = Offset(sx - r * 1.28f * pulse, sy - r * 0.34f * pulse),
        size = Size(r * 2.56f * pulse, r * 0.68f * pulse),
        style = Stroke(3.2f),
    )
    drawArticulatedBipedLegs(e, sx, cy, r, Color(0xFF15803D), Color(0xFF92400E), hipSpread = 0.34f, legLen = 0.76f, strideScale = 1.35f)

    withTransform({ rotate(sprintLean, Offset(sx, cy)) }) {
        // Bulging overflowing treasure sack bouncing on back
        val sackBob = abs(sin(e.walkPhase)) * r * 0.14f * move
        val sackCenter = Offset(sx - facingSign * r * 0.56f, cy - r * 0.16f - sackBob)
        drawCircle(Color(0xFFB45309), radius = r * 0.72f, center = sackCenter)
        drawCircle(Color(0xFFFDE047), radius = r * 0.24f, center = Offset(sackCenter.x - facingSign * r * 0.06f, sackCenter.y - r * 0.32f))
        drawCircle(Color(0xFF38BDF8), radius = r * 0.14f, center = Offset(sackCenter.x + facingSign * r * 0.16f, sackCenter.y - r * 0.26f))
        drawCircle(MobInk, radius = r * 0.72f, center = sackCenter, style = Stroke(2.4f))

        // Long pointed goblin ears wiggling as it sprints
        val earWig = sin(worldTime * 14f + e.id) * r * 0.08f
        val earL = Path().apply { moveTo(sx - r * 0.54f, cy - r * 0.30f); lineTo(sx - r * 1.30f, cy - r * 0.74f + earWig); lineTo(sx - r * 0.30f, cy - r * 0.56f); close() }
        val earR = Path().apply { moveTo(sx + r * 0.54f, cy - r * 0.30f); lineTo(sx + r * 1.30f, cy - r * 0.74f - earWig); lineTo(sx + r * 0.30f, cy - r * 0.56f); close() }
        drawPath(earL, Color(0xFF4ADE80)); drawPath(earL, MobInk, style = Stroke(2.2f))
        drawPath(earR, Color(0xFF4ADE80)); drawPath(earR, MobInk, style = Stroke(2.2f))

        // Tunic & grinning goblin head + clutched golden dagger
        drawOval(Brush.radialGradient(listOf(Color(0xFFFEF08A), base, dark), Offset(sx - r * 0.2f, cy - r * 0.25f), r * 1.1f), Offset(sx - r * 0.80f, cy - r * 0.76f), Size(r * 1.60f, r * 1.42f))
        drawOval(MobInk, Offset(sx - r * 0.80f, cy - r * 0.76f), Size(r * 1.60f, r * 1.42f), style = Stroke(2.6f))
        drawTrackingEyes(e, sx, cy - r * 0.22f, r * 0.9f, MobEyeDark, angry = true)
        // Gold monocle rim & greedy grin
        drawCircle(Color(0xFFFDE047), radius = r * 0.19f, center = Offset(sx + r * 0.25f, cy - r * 0.22f), style = Stroke(2f))

        // Pumping dagger arm
        val daggerSwing = cos(e.walkPhase) * r * 0.18f * move
        val armSh = Offset(sx + facingSign * r * 0.62f, cy + r * 0.04f)
        val armEl = Offset(armSh.x + facingSign * r * 0.24f, armSh.y + r * 0.10f + daggerSwing * 0.4f)
        val armHd = Offset(armEl.x + facingSign * r * 0.16f, armEl.y - r * 0.10f + daggerSwing * 0.7f)
        drawArticulatedArm(armSh, armEl, armHd, Color(0xFF4ADE80), Color(0xFF22C55E), Color(0xFF4ADE80), r * 0.16f, r * 0.12f)
        drawLine(Color(0xFFFDE047), armHd, Offset(armHd.x + facingSign * r * 0.26f, armHd.y - r * 0.24f), 3.4f, StrokeCap.Round)
    }
}

internal fun DrawScope.drawDetailedBoss(
    e: Enemy,
    sx: Float,
    y: Float,
    r: Float,
    base: Color,
    dark: Color,
    light: Color,
    facingSign: Float,
    worldTime: Float,
) {
    val pulse = 1f + sin(worldTime * 4f) * 0.04f
    val br = r * pulse
    val atk = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    val move = e.moveRatio.coerceIn(0f, 1.3f)
    val bossBrush = Brush.radialGradient(
        colors = listOf(light, base, dark),
        center = Offset(sx - br * 0.28f, y - br * 0.30f),
        radius = br * 1.25f,
    )

    when (e.def.id) {
        "boss_wyrm" -> {
            val tailSway = sin(e.walkPhase) * br * 0.38f * move + sin(worldTime * 7f) * br * 0.14f * (1f - move)
            val bossBob = sin(e.walkPhase * 2f) * br * 0.05f * move
            val cy = y + bossBob

            val tail = Path().apply {
                moveTo(sx - facingSign * br * 0.70f, cy + br * 0.18f)
                quadraticTo(sx - facingSign * br * 1.50f, cy + br * 0.30f + tailSway, sx - facingSign * br * 2.05f, cy + br * 0.10f + tailSway * 1.2f)
                lineTo(sx - facingSign * br * 1.40f, cy + br * 0.50f)
                close()
            }
            drawPath(tail, Color(0xFFC2410C))
            drawPath(tail, MobInk, style = Stroke(3.2f))

            drawArticulatedBipedLegs(e, sx, cy + br * 0.12f, br, dark.mobShade(0.75f), Color(0xFF450A0A), hipSpread = 0.44f, legLen = 0.72f, strideScale = 0.75f, strokeScale = 1.35f)
            val flapSpeed = 9f + move * 14f
            val wingFlap = sin(worldTime * flapSpeed) * br * (0.28f + move * 0.16f) + atk * br * 0.24f
            for (side in listOf(-1f, 1f)) {
                val wing = Path().apply {
                    moveTo(sx + side * br * 0.50f, cy - br * 0.22f)
                    lineTo(sx + side * br * 1.76f, cy - br * 0.96f + wingFlap)
                    lineTo(sx + side * br * 1.44f, cy + br * 0.12f + wingFlap * 0.4f)
                    lineTo(sx + side * br * 1.12f, cy + br * 0.40f)
                    lineTo(sx + side * br * 0.72f, cy + br * 0.16f)
                    close()
                }
                drawPath(wing, Color(0xFFEA580C))
                drawPath(wing, MobInk, style = Stroke(3.2f, join = StrokeJoin.Round))
                drawLine(Color(0xFFFDE047).copy(alpha = 0.55f), Offset(sx + side * br * 0.56f, cy - br * 0.20f), Offset(sx + side * br * 1.56f, cy - br * 0.84f + wingFlap), 2.8f)
            }
            drawOval(bossBrush, Offset(sx - br * 0.98f, cy - br * 0.92f), Size(br * 1.96f, br * 1.80f))
            // Individual overlapping dorsal plates catch the light as the
            // dragon banks, breaking the large body into a readable creature.
            for (i in -2..2) {
                val px = sx + i * br * 0.28f
                val py = cy - br * (0.58f - abs(i) * 0.04f)
                val scale = Path().apply {
                    moveTo(px - br * 0.17f, py + br * 0.02f)
                    lineTo(px - br * 0.08f, py - br * 0.15f)
                    lineTo(px + br * 0.13f, py - br * 0.20f)
                    lineTo(px + br * 0.20f, py + br * 0.01f)
                    lineTo(px + br * 0.02f, py + br * 0.12f)
                    close()
                }
                drawPath(scale, Brush.horizontalGradient(listOf(Color(0xFFFFD166), Color(0xFFEA580C), Color(0xFF9A3412)), px - br * 0.18f, px + br * 0.18f))
                drawPath(scale, Color(0xFF7C2D12).copy(alpha = 0.82f), style = Stroke(br * 0.025f, join = StrokeJoin.Round))
            }
            drawOval(Color(0xFFFDE047).copy(alpha = 0.45f), Offset(sx - br * 0.46f, cy - br * 0.08f), Size(br * 0.92f, br * 0.72f))
            drawLine(Color.White.copy(alpha = 0.30f), Offset(sx - br * 0.58f, cy - br * 0.56f), Offset(sx - br * 0.28f, cy - br * 0.78f), br * 0.055f, StrokeCap.Round)
            drawOval(MobInk, Offset(sx - br * 0.98f, cy - br * 0.92f), Size(br * 1.96f, br * 1.80f), style = Stroke(4f))
            val hornL = Path().apply { moveTo(sx - br * 0.45f, cy - br * 0.70f); lineTo(sx - br * 1.04f, cy - br * 1.62f); lineTo(sx - br * 0.12f, cy - br * 0.84f); close() }
            val hornR = Path().apply { moveTo(sx + br * 0.45f, cy - br * 0.70f); lineTo(sx + br * 1.04f, cy - br * 1.62f); lineTo(sx + br * 0.12f, cy - br * 0.84f); close() }
            drawPath(hornL, Color(0xFFFDE047)); drawPath(hornL, MobInk, style = Stroke(3f))
            drawPath(hornR, Color(0xFFFDE047)); drawPath(hornR, MobInk, style = Stroke(3f))
            drawTrackingEyes(e, sx, cy - br * 0.22f, br, Color(0xFFFDE047), angry = true, glowPupil = true)
        }

        "boss_titan" -> {
            val stompBob = sin(e.walkPhase * 2f) * br * 0.06f * move
            val cy = y + stompBob
            drawArticulatedBipedLegs(e, sx, cy + br * 0.12f, br, dark.mobShade(0.76f), Color(0xFF0369A1), hipSpread = 0.46f, legLen = 0.76f, strideScale = 0.70f, strokeScale = 1.45f)
            val strideSway = sin(e.walkPhase) * br * 0.26f * move
            for (side in listOf(-1f, 1f)) {
                val punch = atk * br * 0.42f - windup * br * 0.18f
                val gx = sx + side * br * 1.24f + sin(e.facing) * punch * 0.5f - side * strideSway * 0.35f
                val gy = cy - br * 0.04f + sin(e.walkPhase) * side * br * 0.22f + punch * 0.3f
                drawRoundRect(Color(0xFF0284C7), Offset(gx - br * 0.30f, gy - br * 0.32f), Size(br * 0.60f, br * 0.64f), CornerRadius(br * 0.16f))
                drawCircle(Color(0xFFE0F2FE), radius = br * 0.10f, center = Offset(gx, gy))
                drawRoundRect(MobInk, Offset(gx - br * 0.30f, gy - br * 0.32f), Size(br * 0.60f, br * 0.64f), CornerRadius(br * 0.16f), style = Stroke(3f))
            }
            drawRoundRect(bossBrush, Offset(sx - br * 1.02f, cy - br * 0.96f), Size(br * 2.04f, br * 1.88f), CornerRadius(br * 0.30f))
            drawRoundRect(Color(0xFFE0F2FE).copy(alpha = 0.40f), Offset(sx - br * 0.78f, cy - br * 0.78f), Size(br * 1.56f, br * 0.42f), CornerRadius(br * 0.15f))
            val breastplate = Path().apply {
                moveTo(sx - br * 0.74f, cy - br * 0.26f)
                lineTo(sx - br * 0.46f, cy - br * 0.48f)
                lineTo(sx + br * 0.46f, cy - br * 0.48f)
                lineTo(sx + br * 0.74f, cy - br * 0.26f)
                lineTo(sx + br * 0.56f, cy + br * 0.38f)
                lineTo(sx, cy + br * 0.55f)
                lineTo(sx - br * 0.56f, cy + br * 0.38f)
                close()
            }
            drawPath(breastplate, Brush.verticalGradient(listOf(Color(0xFFBAE6FD), Color(0xFF0284C7), Color(0xFF075985)), cy - br * 0.48f, cy + br * 0.55f))
            drawPath(breastplate, Color(0xFF0C4A6E), style = Stroke(br * 0.035f, join = StrokeJoin.Round))
            for (side in listOf(-1f, 1f)) {
                drawLine(Color.White.copy(alpha = 0.42f), Offset(sx + side * br * 0.44f, cy - br * 0.28f), Offset(sx + side * br * 0.33f, cy + br * 0.18f), br * 0.035f, StrokeCap.Round)
            }
            drawCircle(Color(0xFF38BDF8), radius = br * 0.24f, center = Offset(sx, cy + br * 0.24f))
            drawRoundRect(MobInk, Offset(sx - br * 1.02f, cy - br * 0.96f), Size(br * 2.04f, br * 1.88f), CornerRadius(br * 0.30f), style = Stroke(4f))
            val spire = Path().apply {
                moveTo(sx - br * 0.65f, cy - br * 0.94f)
                lineTo(sx - br * 0.45f, cy - br * 1.48f)
                lineTo(sx - br * 0.15f, cy - br * 1.02f)
                lineTo(sx, cy - br * 1.64f)
                lineTo(sx + br * 0.15f, cy - br * 1.02f)
                lineTo(sx + br * 0.45f, cy - br * 1.48f)
                lineTo(sx + br * 0.65f, cy - br * 0.94f)
                close()
            }
            drawPath(spire, Color(0xFFBAE6FD)); drawPath(spire, MobInk, style = Stroke(3f))
            drawTrackingEyes(e, sx, cy - br * 0.20f, br, Color(0xFFE0F2FE), angry = true, glowPupil = true)
        }

        "boss_overlord" -> {
            val hover = sin(worldTime * 4.5f + e.id) * br * 0.08f
            val cy = y + hover
            val mechBank = sin(e.facing) * 20f * move

            withTransform({ rotate(mechBank, Offset(sx, cy)) }) {
                for (side in listOf(-1f, 1f)) {
                    val podX = sx + side * br * 1.18f
                    val podY = cy - br * 0.06f - windup * br * 0.12f
                    drawRoundRect(Color(0xFF1E293B), Offset(podX - br * 0.22f, podY - br * 0.36f), Size(br * 0.44f, br * 0.72f), CornerRadius(8f))
                    drawCircle(if (windup > 0.2f || atk > 0.2f) Color(0xFFFDE047) else Color(0xFF2CE8F5), radius = br * 0.12f, center = Offset(podX, podY + br * 0.22f))
                    drawRoundRect(MobInk, Offset(podX - br * 0.22f, podY - br * 0.36f), Size(br * 0.44f, br * 0.72f), CornerRadius(8f), style = Stroke(2.6f))

                    if (move > 0.08f) {
                        val plumeLen = br * (0.28f + abs(sin(worldTime * 20f)) * 0.22f * move)
                        drawLine(Color(0xFF2CE8F5), Offset(podX, podY + br * 0.36f), Offset(podX - sin(e.facing) * br * 0.16f, podY + br * 0.36f + plumeLen), 4.5f, StrokeCap.Round)
                        drawLine(Color.White, Offset(podX, podY + br * 0.36f), Offset(podX - sin(e.facing) * br * 0.10f, podY + br * 0.36f + plumeLen * 0.6f), 2.2f, StrokeCap.Round)
                    }
                }
                drawLine(Color(0xFF2CE8F5), Offset(sx - br * 0.50f, cy - br * 0.84f), Offset(sx - br * 0.74f, cy - br * 1.54f), 5f, StrokeCap.Round)
                drawLine(Color(0xFF2CE8F5), Offset(sx + br * 0.50f, cy - br * 0.84f), Offset(sx + br * 0.74f, cy - br * 1.54f), 5f, StrokeCap.Round)
                drawCircle(Color(0xFF2CE8F5), radius = br * 0.15f, center = Offset(sx - br * 0.74f, cy - br * 1.54f))
                drawCircle(Color(0xFF2CE8F5), radius = br * 0.15f, center = Offset(sx + br * 0.74f, cy - br * 1.54f))
                drawOval(bossBrush, Offset(sx - br * 1.02f, cy - br * 0.90f), Size(br * 2.04f, br * 1.80f))
                drawOval(MobInk, Offset(sx - br * 1.02f, cy - br * 0.90f), Size(br * 2.04f, br * 1.80f), style = Stroke(4f))
                drawCircle(Color(0xFF2CE8F5), radius = br * 0.22f, center = Offset(sx, cy + br * 0.30f))
                drawRoundRect(Color(0xFF0F172A), Offset(sx - br * 0.68f, cy - br * 0.36f), Size(br * 1.36f, br * 0.38f), CornerRadius(10f))
                drawRoundRect(Color(0xFF2CE8F5), Offset(sx - br * 0.68f, cy - br * 0.36f), Size(br * 1.36f, br * 0.38f), CornerRadius(10f), style = Stroke(2.5f))
                drawTrackingEyes(e, sx, cy - br * 0.17f, br, Color(0xFF2CE8F5), angry = true, glowPupil = true)
            }
        }

        else -> {
            val hopCycle = e.walkPhase * 1.2f
            val squash = (-cos(hopCycle)).coerceAtLeast(0f) * 0.30f * move
            val stretch = sin(hopCycle).coerceAtLeast(0f) * 0.26f * move
            val jiggle = sin(worldTime * 6.5f + e.id) * br * 0.05f * (1f - move)
            val rx = br * (1.06f + squash - stretch * 0.35f + jiggle * 0.5f)
            val ry = br * (0.94f - squash * 0.45f + stretch + jiggle * 0.5f)
            val hopLift = (stretch * br * 0.30f - squash * br * 0.12f)
            val cy = y - hopLift

            val puddleScale = 1f + squash * 0.75f
            drawOval(dark.copy(alpha = 0.75f), Offset(sx - rx * 1.12f * puddleScale, y + ry * 0.44f), Size(rx * 2.24f * puddleScale, ry * 0.52f))
            drawOval(bossBrush, Offset(sx - rx, cy - ry * 0.90f), Size(rx * 2f, ry * 1.80f))
            drawCircle(Color(0xFFFF6B35).copy(alpha = 0.58f), radius = br * 0.46f, center = Offset(sx + facingSign * br * 0.08f, cy + br * 0.10f))
            drawCircle(Color(0xFFFDE047).copy(alpha = 0.48f), radius = br * 0.22f, center = Offset(sx - br * 0.10f, cy + br * 0.02f))
            drawOval(MobInk, Offset(sx - rx, cy - ry * 0.90f), Size(rx * 2f, ry * 1.80f), style = Stroke(4f))

            val crownY = cy - ry * 0.74f + (squash - stretch) * br * 0.14f
            val crown = Path().apply {
                moveTo(sx - br * 0.56f, crownY)
                lineTo(sx - br * 0.66f, crownY - br * 0.66f)
                lineTo(sx - br * 0.24f, crownY - br * 0.28f)
                lineTo(sx, crownY - br * 0.80f)
                lineTo(sx + br * 0.24f, crownY - br * 0.28f)
                lineTo(sx + br * 0.66f, crownY - br * 0.66f)
                lineTo(sx + br * 0.56f, crownY)
                close()
            }
            drawPath(crown, Color(0xFFFFD43B))
            drawPath(crown, MobInk, style = Stroke(3.2f, join = StrokeJoin.Round))
            drawCircle(Color(0xFFFF4D6D), radius = br * 0.09f, center = Offset(sx, crownY - br * 0.32f))
            drawCircle(Color(0xFF38BDF8), radius = br * 0.07f, center = Offset(sx - br * 0.36f, crownY - br * 0.22f))
            drawCircle(Color(0xFF38BDF8), radius = br * 0.07f, center = Offset(sx + br * 0.36f, crownY - br * 0.22f))
            drawTrackingEyes(e, sx, cy - br * 0.16f, br, Color(0xFFFDE047), angry = true, glowPupil = true)
        }
    }
}
