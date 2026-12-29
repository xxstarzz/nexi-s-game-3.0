package com.example.ui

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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.drawEnemyEntity
import com.example.game.WeaponType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

internal fun DrawScope.drawHexArenaFloor(
    sim: MenuBattleSim,
    unit: Float,
    ySquash: Float,
    originX: Float,
    originY: Float,
) {
    val hexR = unit * 1.15f
    val hexW = sqrt(3f) * hexR
    val hexH = 1.5f * hexR * ySquash

    val colSpan = (size.width / hexW).toInt() + 4
    val rowSpan = (size.height / hexH).toInt() + 4
    val baseCol = (sim.camX * unit / hexW).toInt()
    val baseRow = (sim.camZ * unit * ySquash / hexH).toInt()

    val strokeBase = Color(0xFF2CE8F5)
    val hexPath = Path()

    for (row in (baseRow - rowSpan / 2)..(baseRow + rowSpan / 2)) {
        val offsetX = if (row % 2 != 0) hexW * 0.5f else 0f
        for (col in (baseCol - colSpan / 2)..(baseCol + colSpan / 2)) {
            val wx = (col * hexW + offsetX) / unit
            val wz = (row * hexH) / (unit * ySquash)
            if (abs(wx) > sim.arenaHalfX + 2.5f || abs(wz) > sim.arenaHalfZ + 2.5f) continue

            val px = originX + (wx - sim.camX) * unit
            val py = originY + (wz - sim.camZ) * unit * ySquash
            if (px < -hexW || px > size.width + hexW || py < -hexR * 2f || py > size.height + hexR * 2f) continue

            val edgeDist = hypot(wx / sim.arenaHalfX, wz / sim.arenaHalfZ)
            val fade = (1.16f - edgeDist * 0.72f).coerceIn(0f, 1f)
            if (fade <= 0.05f) continue

            // Reactive energy glow on tiles near Nexi or active shockwave rings
            val heroDist = hypot(wx - sim.heroX, wz - sim.heroZ)
            var glow = (1f - heroDist / 3.4f).coerceIn(0f, 1f) * 0.28f
            for (r in sim.rings) {
                val p = (1f - r.life / r.maxLife).coerceIn(0f, 1f)
                val curR = if (r.shrinking) r.maxR * (1f - p) else r.maxR * p
                val band = abs(hypot(wx - r.x, wz - r.z) - curR)
                if (band < 1.15f) {
                    glow = maxOf(glow, (1f - band / 1.15f) * (1f - p) * 0.45f)
                }
            }

            hexPath.reset()
            for (k in 0 until 6) {
                val a = (60f * k - 30f) * PI.toFloat() / 180f
                val vx = px + cos(a) * hexR * 0.94f
                val vy = py + sin(a) * hexR * 0.94f * ySquash
                if (k == 0) hexPath.moveTo(vx, vy) else hexPath.lineTo(vx, vy)
            }
            hexPath.close()

            if ((row + col * 3) % 5 == 0 || glow > 0.06f) {
                val fillAlpha = ((if ((row + col * 3) % 5 == 0) 0.26f else 0f) + glow) * fade
                val fillCol = if (glow > 0.14f) Color(0xFF1F4E78) else Color(0xFF1B254A)
                drawPath(hexPath, fillCol.copy(alpha = fillAlpha.coerceAtMost(0.58f)))
            }
            drawPath(
                hexPath,
                strokeBase.copy(alpha = (0.12f + glow * 0.55f) * fade),
                style = Stroke(width = if (glow > 0.12f) 2.0f else 1.2f),
            )
        }
    }

    val left = originX + (-sim.arenaHalfX - sim.camX) * unit
    val right = originX + (sim.arenaHalfX - sim.camX) * unit
    val top = originY + (-sim.arenaHalfZ - sim.camZ) * unit * ySquash
    val bottom = originY + (sim.arenaHalfZ - sim.camZ) * unit * ySquash
    drawRoundRect(
        color = Color(0xFF2CE8F5).copy(alpha = 0.26f),
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = CornerRadius(unit * 1.4f),
        style = Stroke(width = 3.2f),
    )
}

internal fun DrawScope.drawAmbientShards(
    sim: MenuBattleSim,
    unit: Float,
    ySquash: Float,
    sx: (Float) -> Float,
    sy: (Float) -> Float,
) {
    for (sh in sim.ambientShards) {
        val driftX = sh.baseX + sin(sim.worldTime * sh.speed + sh.phase) * 0.85f
        val driftZ = sh.baseZ + cos(sim.worldTime * sh.speed * 0.8f + sh.phase) * 0.65f
        val px = sx(driftX)
        val py = sy(driftZ) - sh.height * unit * (0.85f + 0.15f * sin(sim.worldTime * 1.7f + sh.phase))
        if (px < -40f || px > size.width + 40f || py < -40f || py > size.height + 40f) continue
        val r = sh.size * unit
        val col = if (sh.isAmber) Color(0xFFFFC247) else Color(0xFF2CE8F5)
        drawCircle(col.copy(alpha = 0.14f), r * 2.2f, Offset(px, py))
        val path = Path().apply {
            moveTo(px, py - r * 1.35f)
            lineTo(px + r * 0.72f, py)
            lineTo(px, py + r * 1.35f)
            lineTo(px - r * 0.72f, py)
            close()
        }
        drawPath(path, col.copy(alpha = 0.42f))
        drawPath(path, Color.White.copy(alpha = 0.4f), style = Stroke(1f))
    }
}

internal fun DrawScope.drawGroundDecals(
    sim: MenuBattleSim,
    unit: Float,
    ySquash: Float,
    sx: (Float) -> Float,
    sy: (Float) -> Float,
) {
    for (d in sim.decals) {
        val alpha = (d.life / d.maxLife).coerceIn(0f, 1f) * 0.65f
        val cx = sx(d.x)
        val cy = sy(d.z)
        val r = d.radius * unit
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xFF040712).copy(alpha = alpha * 0.75f), Color(0xFF2CE8F5).copy(alpha = alpha * 0.22f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r,
            ),
            topLeft = Offset(cx - r, cy - r * ySquash),
            size = Size(r * 2f, r * 2f * ySquash),
        )
        // Starburst ground cracks glowing softly cyan/gold
        for (k in 0 until 7) {
            val a = d.angle + k * (2f * PI.toFloat() / 7f)
            val len = r * (0.58f + (k % 3) * 0.18f)
            drawLine(
                color = (if (k % 2 == 0) Color(0xFF2CE8F5) else Color(0xFFFFD166)).copy(alpha = alpha * 0.62f),
                start = Offset(cx + cos(a) * r * 0.12f, cy + sin(a) * r * 0.12f * ySquash),
                end = Offset(cx + cos(a) * len, cy + sin(a) * len * ySquash),
                strokeWidth = 2.0f * alpha + 0.8f,
                cap = StrokeCap.Round,
            )
        }
    }
}

internal fun DrawScope.drawCenterNexusPortal(
    px: Float,
    py: Float,
    u: Float,
    ySquash: Float,
    time: Float,
) {
    val pr = u * 2.15f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF2CE8F5).copy(alpha = 0.30f), Color(0xFFC084FC).copy(alpha = 0.14f), Color.Transparent),
            center = Offset(px, py),
            radius = pr * 1.3f,
        ),
        topLeft = Offset(px - pr * 1.3f, py - pr * 1.3f * ySquash),
        size = Size(pr * 2.6f, pr * 2.6f * ySquash),
    )
    drawOval(
        color = Color(0xFF2CE8F5).copy(alpha = 0.38f),
        topLeft = Offset(px - pr, py - pr * ySquash),
        size = Size(pr * 2f, pr * 2f * ySquash),
        style = Stroke(width = 2.6f),
    )
    val rotDeg = time * 44f
    for (k in 0 until 4) {
        drawArc(
            color = (if (k % 2 == 0) Color(0xFF2CE8F5) else Color(0xFFFFC247)).copy(alpha = 0.46f),
            startAngle = rotDeg + k * 90f,
            sweepAngle = 48f,
            useCenter = false,
            topLeft = Offset(px - pr * 0.72f, py - pr * 0.72f * ySquash),
            size = Size(pr * 1.44f, pr * 1.44f * ySquash),
            style = Stroke(width = 3.0f, cap = StrokeCap.Round),
        )
    }
    for (k in 0 until 3) {
        drawArc(
            color = Color(0xFFC084FC).copy(alpha = 0.35f),
            startAngle = -rotDeg * 1.5f + k * 120f,
            sweepAngle = 36f,
            useCenter = false,
            topLeft = Offset(px - pr * 0.44f, py - pr * 0.44f * ySquash),
            size = Size(pr * 0.88f, pr * 0.88f * ySquash),
            style = Stroke(width = 2.0f, cap = StrokeCap.Round),
        )
    }
}

internal fun DrawScope.drawNexiGhost(
    cx: Float,
    cy: Float,
    u: Float,
    facing: Float,
    alpha: Float,
    tint: Color,
) {
    val drawY = cy - u * 0.42f
    drawOval(tint.copy(alpha = alpha * 0.50f), Offset(cx - u * 0.54f, drawY - u * 0.62f), Size(u * 1.08f, u * 1.18f))
    drawRoundRect(
        color = Color.White.copy(alpha = alpha * 0.72f),
        topLeft = Offset(cx - u * 0.36f + cos(facing) * u * 0.14f, drawY - u * 0.28f),
        size = Size(u * 0.72f, u * 0.16f),
        cornerRadius = CornerRadius(u * 0.08f),
    )
}

internal fun DrawScope.drawBladeTrailRibbon(
    sim: MenuBattleSim,
    unit: Float,
    sx: (Float) -> Float,
    sy: (Float) -> Float,
) {
    val pts = sim.bladeTrail
    if (pts.size < 2) return
    for (i in 1 until pts.size) {
        val prev = pts.elementAt(i - 1)
        val curr = pts.elementAt(i)
        val frac = i.toFloat() / pts.size.toFloat()
        val alpha = (curr.life / curr.maxLife).coerceIn(0f, 1f) * frac * 0.78f
        val p1 = Offset(sx(prev.x), sy(prev.z) - unit * 0.38f - prev.jumpY * unit * 0.75f)
        val p2 = Offset(sx(curr.x), sy(curr.z) - unit * 0.38f - curr.jumpY * unit * 0.75f)
        drawLine(
            color = Color(curr.colorHex).copy(alpha = alpha),
            start = p1,
            end = p2,
            strokeWidth = unit * 0.34f * frac,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.85f),
            start = p1,
            end = p2,
            strokeWidth = unit * 0.11f * frac,
            cap = StrokeCap.Round,
        )
    }
}

internal fun DrawScope.drawLiveNexi(
    sim: MenuBattleSim,
    cx: Float,
    cy: Float,
    u: Float,
    ySquash: Float,
    sx: (Float) -> Float,
    sy: (Float) -> Float,
) {
    val move = sim.moveBlend.coerceIn(0f, 1f)
    val hero = sim.hero
    val body = Color(hero.bodyColor)
    val shade = Color(hero.shadeColor)
    val accent = Color(hero.accentColor)
    val ability = Color(hero.abilityColorHex)
    val hop = if (sim.heroJumpY <= 0.01f) abs(sin(sim.walkPhase)) * u * 0.16f * move else 0f
    val jumpLift = sim.heroJumpY * u * 0.78f
    val drawY = cy - u * 0.42f - hop - jumpLift
    val facingX = cos(sim.heroFacing)
    val slashWave = sin(sim.slashAnim * PI.toFloat())
    val slamActive = sim.slamState > 0
    val elevRatio = (sim.heroJumpY / 2.4f).coerceIn(0f, 1f)
    val shadowScale = (1f - elevRatio * 0.45f).coerceIn(0.4f, 1f)

    // Glowing aura ring beneath Nexi
    val auraR = u * (1.32f + if (slamActive) 0.45f else 0f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(accent.copy(alpha = 0.38f), Color.Transparent),
            center = Offset(cx, cy),
            radius = auraR,
        ),
        topLeft = Offset(cx - auraR, cy - auraR * ySquash),
        size = Size(auraR * 2f, auraR * 2f * ySquash),
    )
    drawOval(
        color = Color(0xFF050814).copy(alpha = 0.56f * shadowScale),
        topLeft = Offset(cx - u * 0.58f * shadowScale, cy - u * 0.12f),
        size = Size(u * 1.16f * shadowScale, u * 0.34f * shadowScale),
    )

    // Flowing physics scarf ribbon
    val scarfPath = Path().apply {
        moveTo(sx(sim.scarfX[0]), sy(sim.scarfZ[0]) - u * 0.54f - jumpLift * 0.6f)
        for (i in 1 until sim.scarfX.size) {
            lineTo(sx(sim.scarfX[i]), sy(sim.scarfZ[i]) - u * (0.50f - i * 0.03f) - jumpLift * (0.42f - i * 0.05f))
        }
    }
    drawPath(scarfPath, accent.copy(alpha = 0.78f), style = Stroke(u * 0.25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(scarfPath, ability.copy(alpha = 0.88f), style = Stroke(u * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Animated running boots
    val legSwing = sin(sim.walkPhase) * u * 0.28f * move
    val leftLift = (-cos(sim.walkPhase)).coerceAtLeast(0f) * u * 0.16f * move
    val rightLift = cos(sim.walkPhase).coerceAtLeast(0f) * u * 0.16f * move
    drawOval(Color(0xFF1E293B), Offset(cx - u * 0.36f + legSwing, drawY + u * 0.28f - leftLift), Size(u * 0.32f, u * 0.22f))
    drawOval(accent.copy(alpha = 0.8f), Offset(cx - u * 0.36f + legSwing, drawY + u * 0.28f - leftLift), Size(u * 0.32f, u * 0.22f), style = Stroke(1.8f))
    drawOval(Color(0xFF1E293B), Offset(cx + u * 0.06f - legSwing, drawY + u * 0.28f - rightLift), Size(u * 0.32f, u * 0.22f))
    drawOval(accent.copy(alpha = 0.8f), Offset(cx + u * 0.06f - legSwing, drawY + u * 0.28f - rightLift), Size(u * 0.32f, u * 0.22f), style = Stroke(1.8f))

    // Swinging gauntleted arms
    val handSwing = cos(sim.walkPhase) * u * 0.18f * move
    drawCircle(Color(0xFF1E293B), u * 0.16f, Offset(cx - u * 0.62f, drawY + u * 0.04f + handSwing))
    drawCircle(accent.copy(alpha = 0.8f), u * 0.16f, Offset(cx - u * 0.62f, drawY + u * 0.04f + handSwing), style = Stroke(1.8f))
    drawCircle(Color(0xFF1E293B), u * 0.16f, Offset(cx + u * 0.62f, drawY + u * 0.04f - handSwing))
    drawCircle(accent.copy(alpha = 0.8f), u * 0.16f, Offset(cx + u * 0.62f, drawY + u * 0.04f - handSwing), style = Stroke(1.8f))

    // Body lean + whirlwind spin + squash/stretch
    val spinDeg = if (sim.spinAnim > 0f) (1f - sim.spinAnim) * 360f else 0f
    val lean = facingX * 11f * move + cos(sim.aimAngle) * slashWave * 12f
    val stretchY = 1f + elevRatio * 0.18f - slashWave * 0.08f
    val stretchX = (1f / stretchY).coerceIn(0.86f, 1.15f)

    withTransform({
        rotate(lean + spinDeg * 0.12f, Offset(cx, drawY))
        scale(stretchX, stretchY, Offset(cx, drawY))
    }) {
        val cloak = Path().apply {
            moveTo(cx - u * 0.56f, drawY - u * 0.44f)
            lineTo(cx + u * 0.56f, drawY - u * 0.44f)
            lineTo(cx + u * 0.68f, drawY + u * 0.36f)
            lineTo(cx - u * 0.68f, drawY + u * 0.36f)
            close()
        }
        drawPath(cloak, shade)
        drawPath(cloak, accent.copy(alpha = 0.72f), style = Stroke(2.2f))

        // Hero mantle and silhouette use the selected champion palette
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(body, Color(0xFF111A36)), drawY - u * 0.80f, drawY + u * 0.16f),
            topLeft = Offset(cx - u * 0.54f, drawY - u * 0.76f),
            size = Size(u * 1.08f, u * 0.94f),
            cornerRadius = CornerRadius(u * 0.38f),
        )
        drawRoundRect(
            color = if (slamActive) ability else accent,
            topLeft = Offset(cx - u * 0.54f, drawY - u * 0.76f),
            size = Size(u * 1.08f, u * 0.94f),
            cornerRadius = CornerRadius(u * 0.38f),
            style = Stroke(2.4f),
        )

        // Distinctive crown, horn, wing, or ear silhouette for the selected champion
        val finL = Path().apply {
            moveTo(cx - u * 0.42f, drawY - u * 0.66f)
            lineTo(cx - u * 0.70f, drawY - u * 1.15f)
            lineTo(cx - u * 0.12f, drawY - u * 0.74f)
            close()
        }
        val finR = Path().apply {
            moveTo(cx + u * 0.42f, drawY - u * 0.66f)
            lineTo(cx + u * 0.70f, drawY - u * 1.15f)
            lineTo(cx + u * 0.12f, drawY - u * 0.74f)
            close()
        }
        when (hero.avatarStyle) {
            "crown" -> {
                val crown = Path().apply {
                    moveTo(cx - u * 0.42f, drawY - u * 0.60f); lineTo(cx - u * 0.32f, drawY - u * 1.12f)
                    lineTo(cx, drawY - u * 0.76f); lineTo(cx + u * 0.30f, drawY - u * 1.12f)
                    lineTo(cx + u * 0.42f, drawY - u * 0.60f); close()
                }
                drawPath(crown, ability)
            }
            "fox", "horned", "winged", "knight", "nexi" -> { drawPath(finL, ability); drawPath(finR, ability) }
            else -> drawArc(accent, 200f, 140f, false, Offset(cx - u * 0.52f, drawY - u * 0.93f), Size(u * 1.04f, u * 0.62f), style = Stroke(u * 0.11f, cap = StrokeCap.Round))
        }
        drawRoundRect(Color(0xFF070C1A), Offset(cx - u * 0.42f, drawY - u * 0.44f), Size(u * 0.84f, u * 0.30f), CornerRadius(u * 0.10f))

        // Luminous electric cyan eyes with occasional blink
        val eyeShift = cos(sim.aimAngle) * u * 0.10f
        if (sim.isBlinking) {
            drawLine(accent, Offset(cx - u * 0.28f + eyeShift, drawY - u * 0.29f), Offset(cx - u * 0.08f + eyeShift, drawY - u * 0.29f), 3f, StrokeCap.Round)
            drawLine(accent, Offset(cx + u * 0.08f + eyeShift, drawY - u * 0.29f), Offset(cx + u * 0.28f + eyeShift, drawY - u * 0.29f), 3f, StrokeCap.Round)
        } else {
            drawCircle(accent, u * 0.115f, Offset(cx - u * 0.18f + eyeShift, drawY - u * 0.29f))
            drawCircle(accent, u * 0.115f, Offset(cx + u * 0.18f + eyeShift, drawY - u * 0.29f))
            drawCircle(Color.White, u * 0.048f, Offset(cx - u * 0.18f + eyeShift, drawY - u * 0.29f))
            drawCircle(Color.White, u * 0.048f, Offset(cx + u * 0.18f + eyeShift, drawY - u * 0.29f))
        }
    }

    // The selected hero's actual starter weapon follows the same swing arc.
    val bladeDeg = sim.currentBladeAngle * 180f / PI.toFloat()
    val bladeGlowCol = if (sim.spinAnim > 0f || slamActive) ability else accent
    withTransform({ rotate(bladeDeg, pivot = Offset(cx, drawY)) }) {
        val hiltX = cx + u * 0.56f
        val hiltY = drawY
        val tipX = hiltX + u * (1.36f + if (slamActive) 0.36f else 0f)
        val weapon = sim.showcaseWeapon
        drawLine(Color(0xFF392A24), Offset(hiltX - u * 0.12f, hiltY), Offset(hiltX + u * 0.32f, hiltY), u * 0.14f, StrokeCap.Round)
        when (weapon) {
            WeaponType.BAT -> {
                drawLine(bladeGlowCol, Offset(hiltX + u * 0.18f, hiltY), Offset(tipX, hiltY), u * 0.28f, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.8f), Offset(hiltX + u * 0.42f, hiltY - u * 0.06f), Offset(tipX - u * 0.08f, hiltY - u * 0.06f), u * 0.045f, StrokeCap.Round)
            }
            WeaponType.HAMMER, WeaponType.THUNDER_AXE -> {
                drawLine(ability, Offset(hiltX + u * 0.14f, hiltY), Offset(tipX - u * 0.12f, hiltY), u * 0.13f, StrokeCap.Round)
                if (weapon == WeaponType.THUNDER_AXE) {
                    val axe = Path().apply { moveTo(tipX - u * 0.10f, hiltY - u * 0.46f); lineTo(tipX + u * 0.34f, hiltY - u * 0.30f); lineTo(tipX + u * 0.20f, hiltY + u * 0.34f); lineTo(tipX - u * 0.10f, hiltY + u * 0.16f); close() }
                    drawPath(axe, bladeGlowCol)
                } else {
                    drawRoundRect(bladeGlowCol, Offset(tipX - u * 0.12f, hiltY - u * 0.34f), Size(u * 0.62f, u * 0.68f), CornerRadius(u * 0.13f))
                }
            }
            WeaponType.SLINGSHOT, WeaponType.CROSSBOW -> {
                drawLine(bladeGlowCol, Offset(hiltX + u * 0.1f, hiltY), Offset(tipX, hiltY), u * 0.09f, StrokeCap.Round)
                drawArc(bladeGlowCol, 270f, 180f, false, Offset(tipX - u * 0.42f, hiltY - u * 0.43f), Size(u * 0.82f, u * 0.86f), style = Stroke(u * 0.11f, cap = StrokeCap.Round))
                drawLine(Color.White, Offset(tipX - u * 0.25f, hiltY), Offset(tipX + u * 0.48f, hiltY), u * 0.04f)
            }
            WeaponType.SHOTGUN, WeaponType.CANNON -> {
                drawRoundRect(bladeGlowCol, Offset(hiltX + u * 0.16f, hiltY - u * 0.15f), Size(u * 0.92f, u * 0.30f), CornerRadius(u * 0.09f))
                drawCircle(Color.White, u * 0.11f, Offset(tipX, hiltY))
            }
            WeaponType.POISON_FLASK -> {
                drawLine(ability, Offset(hiltX + u * 0.12f, hiltY), Offset(tipX - u * 0.2f, hiltY), u * 0.10f, StrokeCap.Round)
                drawRoundRect(bladeGlowCol, Offset(tipX - u * 0.42f, hiltY - u * 0.26f), Size(u * 0.48f, u * 0.52f), CornerRadius(u * 0.14f))
                drawCircle(Color.White.copy(alpha = 0.8f), u * 0.07f, Offset(tipX - u * 0.18f, hiltY - u * 0.31f))
            }
            WeaponType.AURA, WeaponType.SOLAR_ORB -> {
                val orb = if (weapon == WeaponType.SOLAR_ORB) ability else bladeGlowCol
                drawCircle(orb.copy(alpha = 0.28f), u * 0.50f, Offset(tipX - u * 0.18f, hiltY))
                drawCircle(orb, u * 0.30f, Offset(tipX - u * 0.18f, hiltY), style = Stroke(u * 0.10f))
                drawCircle(Color.White, u * 0.10f, Offset(tipX - u * 0.18f, hiltY))
            }
            WeaponType.BOOMERANG, WeaponType.CHAKRAM, WeaponType.SHURIKEN -> {
                val disc = Path().apply { moveTo(tipX, hiltY - u * 0.45f); lineTo(tipX + u * 0.38f, hiltY); lineTo(tipX, hiltY + u * 0.45f); lineTo(tipX - u * 0.38f, hiltY); close() }
                drawPath(disc, bladeGlowCol)
                drawPath(disc, Color.White.copy(alpha = 0.8f), style = Stroke(u * 0.06f))
            }
            WeaponType.WHIP -> {
                val lash = Path().apply { moveTo(hiltX + u * 0.16f, hiltY); quadraticTo(hiltX + u * 0.74f, hiltY - u * 0.72f, tipX, hiltY + u * 0.12f) }
                drawPath(lash, bladeGlowCol, style = Stroke(u * 0.16f, cap = StrokeCap.Round))
            }
            WeaponType.FROST_STAFF, WeaponType.FIREWAND, WeaponType.METEOR_ROD, WeaponType.VOID_TOME -> {
                drawLine(ability, Offset(hiltX + u * 0.12f, hiltY + u * 0.20f), Offset(tipX - u * 0.16f, hiltY - u * 0.24f), u * 0.12f, StrokeCap.Round)
                drawCircle(bladeGlowCol, u * 0.22f, Offset(tipX - u * 0.18f, hiltY - u * 0.25f))
                drawCircle(Color.White.copy(alpha = 0.88f), u * 0.08f, Offset(tipX - u * 0.18f, hiltY - u * 0.25f))
            }
            WeaponType.LIGHTNING, WeaponType.LASER_BEAM -> {
                drawLine(ability, Offset(hiltX + u * 0.14f, hiltY), Offset(tipX, hiltY), u * 0.16f, StrokeCap.Round)
                drawLine(Color.White, Offset(hiltX + u * 0.26f, hiltY), Offset(tipX, hiltY), u * 0.055f, StrokeCap.Round)
            }
            WeaponType.SAW, WeaponType.DRILL -> {
                drawCircle(bladeGlowCol, u * 0.34f, Offset(tipX - u * 0.16f, hiltY), style = Stroke(u * 0.16f))
                drawCircle(Color.White, u * 0.09f, Offset(tipX - u * 0.16f, hiltY))
                if (weapon == WeaponType.DRILL) drawLine(bladeGlowCol, Offset(tipX - u * 0.16f, hiltY), Offset(tipX + u * 0.35f, hiltY), u * 0.16f, StrokeCap.Round)
            }
            WeaponType.SHIELD_BASH -> {
                val shield = Path().apply { moveTo(tipX - u * 0.34f, hiltY - u * 0.36f); lineTo(tipX + u * 0.32f, hiltY - u * 0.26f); lineTo(tipX + u * 0.24f, hiltY + u * 0.24f); lineTo(tipX - u * 0.05f, hiltY + u * 0.48f); lineTo(tipX - u * 0.30f, hiltY + u * 0.20f); close() }
                drawPath(shield, bladeGlowCol)
                drawPath(shield, Color.White.copy(alpha = 0.75f), style = Stroke(u * 0.06f))
            }
            WeaponType.SPEAR, WeaponType.ICE_LANCE, WeaponType.KATANA, WeaponType.DAGGER, WeaponType.SCYTHE -> {
                val end = if (weapon == WeaponType.SPEAR || weapon == WeaponType.ICE_LANCE) tipX + u * 0.3f else tipX
                drawLine(bladeGlowCol, Offset(hiltX + u * 0.14f, hiltY), Offset(end, hiltY), u * (if (weapon == WeaponType.DAGGER) 0.14f else 0.20f), StrokeCap.Round)
                drawLine(Color.White, Offset(hiltX + u * 0.22f, hiltY), Offset(end - u * 0.04f, hiltY), u * 0.055f, StrokeCap.Round)
            }
        }
    }
}

internal fun DrawScope.drawRelicShowcase(sim: MenuBattleSim, heroX: Float, heroY: Float, u: Float) {
    val relic = sim.currentShowcase.relic ?: return
    val color = Color(relic.colorHex)
    val pulse = 1f + sin(sim.worldTime * 3.2f) * 0.08f
    val x = heroX + u * 1.72f
    val y = heroY - u * (1.38f + sin(sim.worldTime * 1.7f) * 0.08f)
    val radius = u * 0.44f * pulse
    drawCircle(color.copy(alpha = 0.14f), radius * 2.1f, Offset(x, y))
    drawOval(color.copy(alpha = 0.55f), Offset(x - radius * 1.18f, heroY - u * 0.10f), Size(radius * 2.36f, radius * 0.72f), style = Stroke(2.5f))
    val relicPath = Path().apply {
        moveTo(x, y - radius * 1.22f)
        lineTo(x + radius * 0.76f, y - radius * 0.30f)
        lineTo(x + radius * 0.62f, y + radius * 0.62f)
        lineTo(x, y + radius * 1.06f)
        lineTo(x - radius * 0.62f, y + radius * 0.62f)
        lineTo(x - radius * 0.76f, y - radius * 0.30f)
        close()
    }
    drawPath(relicPath, Brush.verticalGradient(listOf(color.copy(alpha = 0.96f), color.copy(alpha = 0.36f)), y - radius, y + radius))
    drawPath(relicPath, Color.White.copy(alpha = 0.86f), style = Stroke(2f))
    when (relic.iconKey) {
        "shield", "aegis" -> {
            val shield = Path().apply { moveTo(x, y - radius * 0.58f); lineTo(x + radius * 0.43f, y - radius * 0.30f); lineTo(x + radius * 0.32f, y + radius * 0.27f); lineTo(x, y + radius * 0.55f); lineTo(x - radius * 0.32f, y + radius * 0.27f); lineTo(x - radius * 0.43f, y - radius * 0.30f); close() }
            drawPath(shield, Color(0xFF10172B).copy(alpha = 0.68f))
            drawPath(shield, Color.White, style = Stroke(2f))
        }
        "bolt", "fire", "ember", "phoenix" -> {
            val bolt = Path().apply { moveTo(x + radius * 0.14f, y - radius * 0.62f); lineTo(x - radius * 0.30f, y + radius * 0.04f); lineTo(x - radius * 0.02f, y + radius * 0.04f); lineTo(x - radius * 0.15f, y + radius * 0.57f); lineTo(x + radius * 0.34f, y - radius * 0.14f); lineTo(x + radius * 0.06f, y - radius * 0.14f); close() }
            drawPath(bolt, Color.White)
        }
        "snowflake", "star", "sun" -> {
            repeat(4) { i ->
                val a = i * (PI.toFloat() / 4f)
                drawLine(Color.White, Offset(x - cos(a) * radius * 0.48f, y - sin(a) * radius * 0.48f), Offset(x + cos(a) * radius * 0.48f, y + sin(a) * radius * 0.48f), 2f, StrokeCap.Round)
            }
        }
        else -> {
            drawCircle(Color.White, radius * 0.27f, Offset(x, y), style = Stroke(2f))
            drawCircle(Color.White.copy(alpha = 0.78f), radius * 0.09f, Offset(x, y))
        }
    }
}

internal fun DrawScope.drawHeroPassiveShowcase(sim: MenuBattleSim, cx: Float, cy: Float, u: Float) {
    val stats = sim.hero.bonusStats
    val col = Color(sim.hero.accentColor)
    val pulse = 0.72f + (sin(sim.worldTime * 4f) + 1f) * 0.14f
    if (stats.maxShield > 0 || stats.armor > 0f) {
        drawOval(col.copy(alpha = 0.76f * pulse), Offset(cx - u * 0.86f, cy - u * 0.40f), Size(u * 1.72f, u * 0.62f), style = Stroke(3f))
    }
    if (stats.speed >= 7.8f || stats.dashCdMult < 0.98f) {
        repeat(3) { i ->
            val y = cy - u * (0.66f - i * 0.18f)
            drawLine(col.copy(alpha = 0.70f - i * 0.14f), Offset(cx - u * (0.82f + i * 0.12f), y), Offset(cx - u * 1.35f, y), u * 0.045f, StrokeCap.Round)
        }
    }
    if (stats.critChance >= 0.10f || stats.critDmg >= 1.72f) {
        val a = sim.worldTime * 2f
        for (i in 0..1) {
            val x = cx + cos(a + i * PI.toFloat()) * u * 0.92f
            val y = cy - u * 0.78f + sin(a + i * PI.toFloat()) * u * 0.20f
            drawLine(Color(0xFFFFE39A).copy(alpha = pulse), Offset(x - u * 0.10f, y), Offset(x + u * 0.10f, y), 2.2f, StrokeCap.Round)
            drawLine(Color(0xFFFFE39A).copy(alpha = pulse), Offset(x, y - u * 0.10f), Offset(x, y + u * 0.10f), 2.2f, StrokeCap.Round)
        }
    }
    if (stats.xpMult > 1.04f || stats.goldMult > 1.04f || stats.luck > 0f || stats.magnet > 4.5f) {
        val a = sim.worldTime * 1.6f
        drawCircle(Color(0xFFFFD166).copy(alpha = pulse), u * 0.11f, Offset(cx + cos(a) * u * 1.03f, cy - u * 0.45f + sin(a) * u * 0.24f))
        drawCircle(Color(0xFFFFD166).copy(alpha = pulse), u * 0.08f, Offset(cx + cos(a + PI.toFloat()) * u * 1.03f, cy - u * 0.45f + sin(a + PI.toFloat()) * u * 0.24f))
    }
    if (stats.hpRegen > 0f || stats.lifeSteal > 0f) {
        drawCircle(Color(0xFFFF526F).copy(alpha = pulse), u * 0.09f, Offset(cx, cy - u * 1.25f))
        drawCircle(Color.White.copy(alpha = pulse), u * 0.035f, Offset(cx - u * 0.025f, cy - u * 1.28f))
    }
}

internal fun DrawScope.drawMenuEnemy(
    e: MenuEnemy,
    cx: Float,
    cy: Float,
    u: Float,
    worldTime: Float,
) {
    val model = e.model
    model.x = e.x
    model.z = e.z
    model.hp = e.hp
    model.flash = e.flash
    model.facing = kotlin.math.atan2(e.vx, e.vz)
    model.walkPhase = e.wobble
    model.moveRatio = (hypot(e.vx, e.vz) / e.speed.coerceAtLeast(0.1f)).coerceIn(0f, 1.2f)
    model.spawnAnim = 1f - e.spawnProgress.coerceIn(0f, 1f)
    model.attackAnim = e.chargeGlow.coerceIn(0f, 1f)
    model.windupAnim = e.chargeGlow.coerceIn(0f, 1f)
    model.hurtAnim = e.flash.coerceIn(0f, 1f)
    drawEnemyEntity(model, cx, cy, u, worldTime)
}

internal fun DrawScope.drawSpeedLines(alpha: Float, time: Float) {
    if (alpha <= 0.04f) return
    val c = Offset(size.width * 0.5f, size.height * 0.45f)
    val maxR = size.maxDimension * 0.72f
    for (i in 0 until 14) {
        val a = i * (2f * PI.toFloat() / 14f) + sin(time * 8f + i) * 0.08f
        val r1 = maxR * (0.58f + (i % 3) * 0.08f)
        val r2 = maxR * 1.05f
        drawLine(
            color = (if (i % 3 == 0) Color(0xFFFFD166) else Color(0xFF2CE8F5)).copy(alpha = alpha * 0.26f),
            start = Offset(c.x + cos(a) * r1, c.y + sin(a) * r1),
            end = Offset(c.x + cos(a) * r2, c.y + sin(a) * r2),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
        )
    }
}

internal fun DrawScope.drawImpactStarburst(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
    val p = Path().apply {
        for (i in 0 until 8) {
            val a = i * (PI.toFloat() / 4f)
            val rad = if (i % 2 == 0) r else r * 0.28f
            val vx = cx + cos(a) * rad
            val vy = cy + sin(a) * rad
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    drawPath(p, color.copy(alpha = alpha))
}
