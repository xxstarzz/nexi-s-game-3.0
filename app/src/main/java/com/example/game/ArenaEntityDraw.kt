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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Ink = Color(0xFF0C0F21)
private val EyeDark = Color(0xFF0A0D1C)
private val ShieldCyan = Color(0xFF38BDF8)

private fun Color.shade(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

private fun Color.tint(amount: Float): Color = Color(
    red = (red + (1f - red) * amount).coerceIn(0f, 1f),
    green = (green + (1f - green) * amount).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
    alpha = alpha,
)

internal fun DrawScope.drawHero(
    engine: GameEngine,
    cx: Float,
    cy: Float,
    baseU: Float,
) {
    val u = if (engine.giantTimer > 0f) baseU * 1.24f else baseU
    val h = engine.hero
    val moveBlend = engine.playerMoveBlend.coerceIn(0f, 1f)
    val atk = engine.playerAttackTimer.coerceIn(0f, 1f)
    val atkWave = sin(atk * PI.toFloat())
    val slam = engine.playerSlamAnim.coerceIn(0f, 1f)
    val slamLift = sin(slam * PI.toFloat()) * u * 0.34f

    val jumpOffset = engine.jumpY * baseU * 0.72f
    val runHop = if (engine.jumpY <= 0.01f) abs(sin(engine.walkPhase)) * u * 0.14f * moveBlend else 0f
    val idleBreath = sin(engine.worldTime * 2.05f) * u * 0.024f * (1f - moveBlend)
    val atkLungeX = sin(engine.playerAttackAngle) * atkWave * u * 0.28f
    val atkLungeY = cos(engine.playerAttackAngle) * atkWave * u * 0.16f

    // 2.5D Teleportation animation: smooth vertical lift, shimmer wobble & beam stretch for longer warp-out / warp-in
    val tpPhase = engine.tpAnimPhase
    val tpRatio = if (tpPhase != 0 && engine.tpAnimDuration > 0.001f) {
        (1f - (engine.tpAnimTimer / engine.tpAnimDuration).coerceIn(0f, 1f))
    } else 0f
    val tpEaseOut = tpRatio * tpRatio * (3f - 2f * tpRatio)
    val tpLift = when (tpPhase) {
        1 -> (tpRatio * tpRatio * tpRatio) * u * 3.1f + sin(tpRatio * PI.toFloat()) * u * 0.35f
        2 -> (1f - tpEaseOut) * (1f - tpEaseOut) * u * 2.7f
        else -> 0f
    }
    val tpScaleX = when (tpPhase) {
        1 -> (1f - tpRatio * tpRatio * 0.84f).coerceAtLeast(0.14f)
        2 -> (0.18f + tpEaseOut * 0.82f).coerceAtMost(1f)
        else -> 1f
    }
    val tpScaleY = when (tpPhase) {
        1 -> 1f + tpRatio * tpRatio * 1.55f
        2 -> 1f + (1f - tpEaseOut) * 1.25f
        else -> 1f
    }
    val tpWobbleDeg = when (tpPhase) {
        1 -> sin(tpRatio * PI.toFloat() * 5f) * 10f * tpRatio
        2 -> sin((1f - tpRatio) * PI.toFloat() * 4f) * 8f * (1f - tpRatio)
        else -> 0f
    }

    val drawX = cx + atkLungeX
    val drawY = cy - u * 0.40f - jumpOffset - runHop - slamLift - tpLift + idleBreath + atkLungeY

    // 2.5D directional SE ground contact shadow (shrinks & offsets gently with jump/slam/teleport elevation)
    val elev = (engine.jumpY + slam * 0.5f + tpLift / u).coerceAtLeast(0f)
    val shadowScale = (1f - elev * 0.18f).coerceIn(0.32f, 1f)
    val shadowShiftX = u * (0.08f + elev * 0.14f)
    val shadowShiftY = u * (0.06f + elev * 0.08f)
    drawOval(
        color = Color(0xFF060A1B).copy(alpha = 0.42f * shadowScale),
        topLeft = Offset(cx - u * 0.80f * shadowScale + shadowShiftX, cy - u * 0.06f + shadowShiftY),
        size = Size(u * 1.64f * shadowScale, u * 0.44f * shadowScale),
    )

    if (engine.frenzyTimer > 0f) {
        val pulse = 1.0f + sin(engine.worldTime * 12f) * 0.10f
        drawOval(
            color = Color(0xFFF59E0B).copy(alpha = 0.65f),
            topLeft = Offset(cx - u * 1.12f * pulse, cy - u * 0.24f * pulse),
            size = Size(u * 2.24f * pulse, u * 0.64f * pulse),
            style = Stroke(3.2f),
        )
    }
    if (engine.giantTimer > 0f) {
        drawCircle(
            color = Color(0xFFC084FC).copy(alpha = 0.22f),
            radius = u * 1.18f,
            center = Offset(drawX, drawY - u * 0.15f),
        )
    }

    val hurting = engine.hurtTimer > 0f && engine.dashTimer <= 0f && tpPhase == 0
    val tpGlowFlash = tpPhase != 0 && ((tpPhase == 1 && tpRatio > 0.38f) || (tpPhase == 2 && tpRatio < 0.52f))
    val flashWhite = tpGlowFlash || (hurting && ((engine.worldTime * 18f).toInt() % 2 == 0))

    val facingX = sin(engine.playerFacing)
    val tpTint = Color(engine.tpAnimColorHex)
    val bodyColor = if (tpGlowFlash) tpTint.tint(0.55f) else if (flashWhite) Color.White else Color(h.bodyColor)
    val shadeColor = if (tpGlowFlash) tpTint else if (flashWhite) Color(0xFFE2E8F0) else Color(h.shadeColor)
    val highlightColor = if (flashWhite) Color.White else bodyColor.tint(0.38f)
    val accentColor = Color(h.accentColor)

    // Ground-projected rotating magic rune circle during casting / ability
    drawHeroGroundAbilityCircle(
        cx = drawX,
        groundY = cy,
        u = u,
        worldTime = engine.worldTime,
        slam = slam,
        cast = engine.heroCastAnim.coerceIn(0f, 1f),
        color = Color(h.abilityColorHex),
    )

    // Full-silhouette 3-ghost dash trail & wind streaks
    if (tpScaleX > 0.25f) {
        drawHeroDashTrail(engine, cx, drawY - u * 0.42f, u)
    }

    val torsoY = drawY - u * 0.30f
    val pose = computeHeroRigPose(engine, drawX, torsoY, u, facingX)
    val pantColor = shadeColor.shade(0.86f)
    val bootColor = shadeColor.shade(0.55f)
    val gloveColor = if (flashWhite) Color.White else bodyColor.tint(0.18f)
    val actionGlow = engine.heroAction != HeroAction.NONE && (atk > 0.25f || engine.heroCastAnim > 0.25f || slam > 0.15f)
    val actionGlowColor = if (engine.heroAction == HeroAction.ABILITY) Color(h.abilityColorHex) else Color(engine.heroActionAccentHex)
    val primaryWeapon = engine.weapons.firstOrNull()
    val heldHandPos = if (pose.heldWeaponUseRight) pose.rightHand else pose.leftHand

    // Back-layer arms (behind torso & head for crisp 2.5D depth)
    if (tpScaleX > 0.25f) {
        if (!pose.leftArmInFront) {
            drawArticulatedArm(pose.leftShoulder, pose.leftElbow, pose.leftHand, u, bodyColor, gloveColor, accentColor, actionGlow, actionGlowColor)
        }
        if (!pose.rightArmInFront) {
            drawArticulatedArm(pose.rightShoulder, pose.rightElbow, pose.rightHand, u, bodyColor, gloveColor, accentColor, actionGlow, actionGlowColor)
        }
        if (primaryWeapon != null &&
            ((pose.heldWeaponUseRight && !pose.rightArmInFront) || (!pose.heldWeaponUseRight && !pose.leftArmInFront))
        ) {
            drawWeaponIconWorld(
                w = primaryWeapon,
                wx = heldHandPos.x,
                wy = heldHandPos.y,
                u = u,
                worldTime = engine.worldTime,
                isHeldInHand = true,
                heldDegOverride = pose.heldWeaponDeg,
                swingSign = engine.heroSwingSign,
            )
            drawGrippingHandCap(heldHandPos, u, gloveColor, actionGlow, actionGlowColor)
        }

        // Articulated 2-segment legs & angled boots
        drawArticulatedLeg(pose.leftHip, pose.leftKnee, pose.leftFoot, pose.footPitchLeft, u, pantColor, bootColor, accentColor)
        drawArticulatedLeg(pose.rightHip, pose.rightKnee, pose.rightFoot, pose.footPitchRight, u, pantColor, bootColor, accentColor)
    }

    // Dynamic body lean + squash-and-stretch during sprint, attack, shoot recoil, slam, and teleportation
    val leanDeg = pose.torsoLeanDeg + tpWobbleDeg
    val stretchY = (1f + moveBlend * sin(engine.walkPhase * 2f) * 0.05f + slam * 0.12f - atkWave * 0.05f) * tpScaleY
    val stretchX = ((1f / (1f + moveBlend * sin(engine.walkPhase * 2f) * 0.05f + slam * 0.12f - atkWave * 0.05f)).coerceIn(0.88f, 1.14f)) * tpScaleX

    withTransform({
        rotate(leanDeg, Offset(drawX, torsoY))
        scale(stretchX, stretchY, Offset(drawX, torsoY))
    }) {
        // Stylized armored / robed torso & belt shared seamlessly across all 26 heroes
        if (tpScaleX > 0.25f) {
            drawHeroTorso(h, drawX, torsoY, u, bodyColor, shadeColor, accentColor)
        }

        // Position bespoke hero head cleanly atop torso shoulders
        withTransform({ translate(pose.headShiftX, -u * 0.56f + pose.headShiftY) }) {
            val cx = drawX
            when (h.avatarStyle) {
        "nexi" -> {
            val tailDir = if (facingX >= 0f) -1f else 1f
            val scarfFlutter = sin(engine.worldTime * (10f + moveBlend * 11f)) * u * (0.08f + moveBlend * 0.09f)
            val scarfPath = Path().apply {
                moveTo(cx + tailDir * u * 0.25f, drawY + u * 0.02f)
                quadraticTo(
                    cx + tailDir * u * 0.85f,
                    drawY - u * 0.08f + scarfFlutter,
                    cx + tailDir * u * 1.18f,
                    drawY + u * 0.14f - scarfFlutter * 0.7f,
                )
            }
            drawPath(scarfPath, accentColor.copy(alpha = 0.86f), style = Stroke(u * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(scarfPath, Color(0xFFFFD166).copy(alpha = 0.90f), style = Stroke(u * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))

            val cloak = Path().apply {
                moveTo(cx - u * 0.56f, drawY - u * 0.42f)
                lineTo(cx + u * 0.56f, drawY - u * 0.42f)
                lineTo(cx + u * 0.68f, drawY + u * 0.36f)
                lineTo(cx - u * 0.68f, drawY + u * 0.36f)
                close()
            }
            drawPath(cloak, Color(0xFF111B36))
            drawPath(cloak, accentColor.copy(alpha = 0.75f), style = Stroke(2.2f))

            val hoodBrush = Brush.verticalGradient(
                listOf(Color(0xFF334982), Color(0xFF111A36)),
                drawY - u * 0.80f,
                drawY + u * 0.18f,
            )
            drawRoundRect(hoodBrush, Offset(cx - u * 0.54f, drawY - u * 0.76f), Size(u * 1.08f, u * 0.94f), CornerRadius(u * 0.38f))
            drawRoundRect(accentColor, Offset(cx - u * 0.54f, drawY - u * 0.76f), Size(u * 1.08f, u * 0.94f), CornerRadius(u * 0.38f), style = Stroke(2.4f))

            val finL = Path().apply {
                moveTo(cx - u * 0.42f, drawY - u * 0.66f)
                lineTo(cx - u * 0.70f, drawY - u * 1.16f)
                lineTo(cx - u * 0.12f, drawY - u * 0.74f)
                close()
            }
            val finR = Path().apply {
                moveTo(cx + u * 0.42f, drawY - u * 0.66f)
                lineTo(cx + u * 0.70f, drawY - u * 1.16f)
                lineTo(cx + u * 0.12f, drawY - u * 0.74f)
                close()
            }
            drawPath(finL, Color(0xFFFFC247)); drawPath(finL, Ink, style = Stroke(1.9f))
            drawPath(finR, Color(0xFFFFC247)); drawPath(finR, Ink, style = Stroke(1.9f))

            // Dark cyber visor behind luminous cyan eyes
            drawRoundRect(Color(0xFF070C1A), Offset(cx - u * 0.42f, drawY - u * 0.42f), Size(u * 0.84f, u * 0.34f), CornerRadius(u * 0.12f))
        }

        "spud" -> {
            val tailFlutter = sin(engine.worldTime * (10f + moveBlend * 10f)) * u * (0.06f + moveBlend * 0.07f)
            val tailDir = if (facingX >= 0f) -1f else 1f
            // Fluttering bandana tails
            val tail1 = Path().apply {
                moveTo(cx + tailDir * u * 0.56f, drawY - u * 0.34f)
                lineTo(cx + tailDir * u * 0.98f, drawY - u * 0.44f + tailFlutter)
                lineTo(cx + tailDir * u * 0.88f, drawY - u * 0.22f + tailFlutter)
                close()
            }
            drawPath(tail1, accentColor.shade(0.82f))
            drawPath(tail1, Ink, style = Stroke(2f))

            // 3D radial shaded potato torso/head
            val bodyBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.22f, drawY - u * 0.36f),
                radius = u * 0.95f,
            )
            drawOval(bodyBrush, Offset(cx - u * 0.64f, drawY - u * 0.74f), Size(u * 1.28f, u * 1.18f))
            // Potato speckles
            drawCircle(shadeColor.shade(0.75f), radius = u * 0.05f, center = Offset(cx - u * 0.38f, drawY + u * 0.14f))
            drawCircle(shadeColor.shade(0.75f), radius = u * 0.04f, center = Offset(cx + u * 0.34f, drawY + u * 0.20f))
            drawOval(Ink, Offset(cx - u * 0.64f, drawY - u * 0.74f), Size(u * 1.28f, u * 1.18f), style = Stroke(3f))

            // Bandana + knot
            drawRoundRect(accentColor, Offset(cx - u * 0.61f, drawY - u * 0.44f), Size(u * 1.22f, u * 0.23f), CornerRadius(u * 0.1f))
            drawRoundRect(Ink, Offset(cx - u * 0.61f, drawY - u * 0.44f), Size(u * 1.22f, u * 0.23f), CornerRadius(u * 0.1f), style = Stroke(2.2f))
            // Specular gleam
            drawOval(Color.White.copy(alpha = 0.28f), Offset(cx - u * 0.40f, drawY - u * 0.64f), Size(u * 0.36f, u * 0.14f))

            // Sprout stem & two-tone leaf
            drawLine(Color(0xFF15803D), Offset(cx, drawY - u * 0.72f), Offset(cx + u * 0.04f, drawY - u * 0.92f), 4f, StrokeCap.Round)
            val leafPath = Path().apply {
                moveTo(cx + u * 0.02f, drawY - u * 0.88f)
                quadraticTo(cx + u * 0.46f, drawY - u * 1.26f, cx + u * 0.16f, drawY - u * 1.34f)
                quadraticTo(cx - u * 0.18f, drawY - u * 1.16f, cx + u * 0.02f, drawY - u * 0.88f)
            }
            drawPath(leafPath, Color(0xFF4ADE80))
            drawPath(leafPath, Ink, style = Stroke(2.2f))
            drawLine(Color(0xFF166534), Offset(cx + u * 0.03f, drawY - u * 0.92f), Offset(cx + u * 0.16f, drawY - u * 1.22f), 2f)
        }

        "skull" -> {
            // Ribcage chest plate under skull
            drawRoundRect(shadeColor.shade(0.75f), Offset(cx - u * 0.42f, drawY + u * 0.08f), Size(u * 0.84f, u * 0.34f), CornerRadius(u * 0.12f))
            drawLine(bodyColor, Offset(cx - u * 0.26f, drawY + u * 0.18f), Offset(cx + u * 0.26f, drawY + u * 0.18f), 3.2f, StrokeCap.Round)
            drawLine(bodyColor, Offset(cx - u * 0.22f, drawY + u * 0.29f), Offset(cx + u * 0.22f, drawY + u * 0.29f), 3.2f, StrokeCap.Round)

            // Trailing headband ribbon
            val ribbonFlutter = sin(engine.worldTime * (12f + moveBlend * 12f)) * u * (0.07f + moveBlend * 0.08f)
            val tailDir = if (facingX >= 0f) -1f else 1f
            val rib = Path().apply {
                moveTo(cx + tailDir * u * 0.56f, drawY - u * 0.42f)
                lineTo(cx + tailDir * u * 1.05f, drawY - u * 0.52f + ribbonFlutter)
                lineTo(cx + tailDir * u * 0.92f, drawY - u * 0.26f + ribbonFlutter)
                close()
            }
            drawPath(rib, accentColor)
            drawPath(rib, Ink, style = Stroke(2f))

            // 3D Skull cranium + jaw
            val skullBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.18f, drawY - u * 0.36f),
                radius = u * 0.85f,
            )
            drawRoundRect(shadeColor, Offset(cx - u * 0.34f, drawY - u * 0.02f), Size(u * 0.68f, u * 0.32f), CornerRadius(u * 0.12f))
            drawRoundRect(Ink, Offset(cx - u * 0.34f, drawY - u * 0.02f), Size(u * 0.68f, u * 0.32f), CornerRadius(u * 0.12f), style = Stroke(2.4f))
            drawCircle(skullBrush, radius = u * 0.58f, center = Offset(cx, drawY - u * 0.24f))
            drawCircle(Ink, radius = u * 0.58f, center = Offset(cx, drawY - u * 0.24f), style = Stroke(3f))

            // Teeth seams
            for (t in -1..1) {
                drawLine(Ink, Offset(cx + t * u * 0.12f, drawY + u * 0.12f), Offset(cx + t * u * 0.12f, drawY + u * 0.28f), 2f)
            }
            // Headband
            drawRoundRect(accentColor, Offset(cx - u * 0.58f, drawY - u * 0.52f), Size(u * 1.16f, u * 0.21f), CornerRadius(u * 0.08f))
            drawRoundRect(Ink, Offset(cx - u * 0.58f, drawY - u * 0.52f), Size(u * 1.16f, u * 0.21f), CornerRadius(u * 0.08f), style = Stroke(2.2f))
        }

        "knight" -> {
            // Heavy armored pauldrons
            drawRoundRect(shadeColor, Offset(cx - u * 0.86f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f))
            drawRoundRect(Ink, Offset(cx - u * 0.86f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f), style = Stroke(2.4f))
            drawRoundRect(shadeColor, Offset(cx + u * 0.52f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f))
            drawRoundRect(Ink, Offset(cx + u * 0.52f, drawY - u * 0.24f), Size(u * 0.34f, u * 0.44f), CornerRadius(u * 0.12f), style = Stroke(2.4f))

            // Chiseled 2.5D monolith body
            val chadBrush = Brush.verticalGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                startY = drawY - u * 0.84f,
                endY = drawY + u * 0.44f,
            )
            drawRoundRect(chadBrush, Offset(cx - u * 0.66f, drawY - u * 0.84f), Size(u * 1.32f, u * 1.26f), CornerRadius(u * 0.20f))
            // Chiseled chin shadow + chest reactor core
            drawRoundRect(shadeColor.shade(0.75f), Offset(cx - u * 0.52f, drawY + u * 0.06f), Size(u * 1.04f, u * 0.34f), CornerRadius(u * 0.12f))
            drawCircle(accentColor, radius = u * 0.13f, center = Offset(cx, drawY + u * 0.24f))
            drawRoundRect(Ink, Offset(cx - u * 0.66f, drawY - u * 0.84f), Size(u * 1.32f, u * 1.26f), CornerRadius(u * 0.20f), style = Stroke(3.2f))

            // Glowing cybernetic brow band
            drawRoundRect(accentColor, Offset(cx - u * 0.62f, drawY - u * 0.58f), Size(u * 1.24f, u * 0.22f), CornerRadius(u * 0.07f))
            drawRoundRect(Ink, Offset(cx - u * 0.62f, drawY - u * 0.58f), Size(u * 1.24f, u * 0.22f), CornerRadius(u * 0.07f), style = Stroke(2f))
        }

        "fox" -> {
            val tailDir = if (facingX >= 0f) -1f else 1f
            val tailWag = sin(engine.worldTime * (8f + moveBlend * 10f)) * u * (0.08f + moveBlend * 0.08f)
            // Fluffy kitsune tail with cream tip
            val tail = Path().apply {
                moveTo(cx + tailDir * u * 0.35f, drawY + u * 0.14f)
                quadraticTo(cx + tailDir * u * 1.10f, drawY - u * 0.38f + tailWag, cx + tailDir * u * 0.96f, drawY + u * 0.18f + tailWag)
                quadraticTo(cx + tailDir * u * 0.65f, drawY + u * 0.38f, cx + tailDir * u * 0.35f, drawY + u * 0.14f)
                close()
            }
            drawPath(tail, bodyColor)
            drawPath(tail, Ink, style = Stroke(2.4f))
            drawOval(accentColor, Offset(cx + tailDir * u * 0.90f - u * 0.14f, drawY - u * 0.08f + tailWag), Size(u * 0.28f, u * 0.24f))

            // Pointy ears with dark inner triangles
            val leftEar = Path().apply {
                moveTo(cx - u * 0.54f, drawY - u * 0.42f)
                lineTo(cx - u * 0.40f, drawY - u * 1.14f)
                lineTo(cx - u * 0.06f, drawY - u * 0.64f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + u * 0.54f, drawY - u * 0.42f)
                lineTo(cx + u * 0.40f, drawY - u * 1.14f)
                lineTo(cx + u * 0.06f, drawY - u * 0.64f)
                close()
            }
            drawPath(leftEar, bodyColor); drawPath(leftEar, Ink, style = Stroke(2.6f))
            drawPath(rightEar, bodyColor); drawPath(rightEar, Ink, style = Stroke(2.6f))
            drawCircle(Color(0xFF431407), radius = u * 0.10f, center = Offset(cx - u * 0.34f, drawY - u * 0.78f))
            drawCircle(Color(0xFF431407), radius = u * 0.10f, center = Offset(cx + u * 0.34f, drawY - u * 0.78f))

            // Shaded fox head + cheek tufts
            val foxBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.18f, drawY - u * 0.38f),
                radius = u * 0.85f,
            )
            drawOval(foxBrush, Offset(cx - u * 0.62f, drawY - u * 0.70f), Size(u * 1.24f, u * 1.06f))
            drawOval(Ink, Offset(cx - u * 0.62f, drawY - u * 0.70f), Size(u * 1.24f, u * 1.06f), style = Stroke(3f))

            // Cream muzzle + cute nose + ninja scarf
            val shift = facingX * u * 0.10f
            drawOval(accentColor, Offset(cx - u * 0.36f + shift, drawY - u * 0.04f), Size(u * 0.72f, u * 0.36f))
            drawCircle(Ink, radius = u * 0.08f, center = Offset(cx + shift, drawY + u * 0.06f))
            drawRoundRect(Color(0xFFEF4444), Offset(cx - u * 0.48f, drawY + u * 0.24f), Size(u * 0.96f, u * 0.16f), CornerRadius(u * 0.08f))
            drawRoundRect(Ink, Offset(cx - u * 0.48f, drawY + u * 0.24f), Size(u * 0.96f, u * 0.16f), CornerRadius(u * 0.08f), style = Stroke(2f))
        }

        "hood" -> {
            val capeWave = sin(engine.worldTime * (7f + moveBlend * 9f)) * u * (0.05f + moveBlend * 0.07f)
            // Billowing jagged vampire cape
            val cape = Path().apply {
                moveTo(cx - u * 0.78f, drawY - u * 0.82f)
                lineTo(cx, drawY - u * 0.40f)
                lineTo(cx + u * 0.78f, drawY - u * 0.82f)
                lineTo(cx + u * 0.68f, drawY + u * 0.44f + capeWave)
                lineTo(cx + u * 0.22f, drawY + u * 0.32f - capeWave)
                lineTo(cx, drawY + u * 0.48f + capeWave)
                lineTo(cx - u * 0.22f, drawY + u * 0.32f - capeWave)
                lineTo(cx - u * 0.68f, drawY + u * 0.44f + capeWave)
                close()
            }
            drawPath(cape, shadeColor)
            drawPath(cape, accentColor, style = Stroke(2.6f, join = StrokeJoin.Round))

            // 3D Violet cowl hood
            val hoodBrush = Brush.radialGradient(
                colors = listOf(highlightColor, bodyColor, shadeColor),
                center = Offset(cx - u * 0.18f, drawY - u * 0.36f),
                radius = u * 0.88f,
            )
            drawRoundRect(hoodBrush, Offset(cx - u * 0.56f, drawY - u * 0.70f), Size(u * 1.12f, u * 1.08f), CornerRadius(u * 0.46f))
            drawRoundRect(Ink, Offset(cx - u * 0.56f, drawY - u * 0.70f), Size(u * 1.12f, u * 1.08f), CornerRadius(u * 0.46f), style = Stroke(3f))

            // Dark visor cowl + vampire fangs
            val visorShift = facingX * u * 0.08f
            drawRoundRect(Color(0xFF170F29), Offset(cx - u * 0.38f + visorShift, drawY - u * 0.36f), Size(u * 0.76f, u * 0.26f), CornerRadius(u * 0.12f))
            drawRoundRect(accentColor.copy(alpha = 0.75f), Offset(cx - u * 0.38f + visorShift, drawY - u * 0.36f), Size(u * 0.76f, u * 0.26f), CornerRadius(u * 0.12f), style = Stroke(1.8f))
            // Tiny white fangs
            val fangL = Path().apply {
                moveTo(cx - u * 0.14f + visorShift, drawY + u * 0.06f)
                lineTo(cx - u * 0.10f + visorShift, drawY + u * 0.20f)
                lineTo(cx - u * 0.04f + visorShift, drawY + u * 0.06f)
                close()
            }
            val fangR = Path().apply {
                moveTo(cx + u * 0.04f + visorShift, drawY + u * 0.06f)
                lineTo(cx + u * 0.10f + visorShift, drawY + u * 0.20f)
                lineTo(cx + u * 0.14f + visorShift, drawY + u * 0.06f)
                close()
            }
            drawPath(fangL, Color.White)
            drawPath(fangR, Color.White)
        }

        "winged" -> {
            val wingFlap = sin(engine.worldTime * (8f + moveBlend * 10f)) * u * 0.12f
            val leftWing = Path().apply {
                moveTo(cx - u * 0.45f, drawY - u * 0.18f)
                lineTo(cx - u * 1.18f, drawY - u * 0.72f + wingFlap)
                lineTo(cx - u * 1.02f, drawY - u * 0.08f + wingFlap)
                close()
            }
            val rightWing = Path().apply {
                moveTo(cx + u * 0.45f, drawY - u * 0.18f)
                lineTo(cx + u * 1.18f, drawY - u * 0.72f + wingFlap)
                lineTo(cx + u * 1.02f, drawY - u * 0.08f + wingFlap)
                close()
            }
            drawPath(leftWing, accentColor); drawPath(leftWing, Ink, style = Stroke(2.2f))
            drawPath(rightWing, accentColor); drawPath(rightWing, Ink, style = Stroke(2.2f))
            val b = Brush.radialGradient(listOf(highlightColor, bodyColor, shadeColor), Offset(cx - u * 0.2f, drawY - u * 0.35f), u * 0.9f)
            drawCircle(b, radius = u * 0.58f, center = Offset(cx, drawY - u * 0.20f))
            drawCircle(Ink, radius = u * 0.58f, center = Offset(cx, drawY - u * 0.20f), style = Stroke(3f))
            drawOval(accentColor, Offset(cx - u * 0.40f, drawY - u * 1.04f), Size(u * 0.80f, u * 0.18f), style = Stroke(3.2f))
        }

        "mage" -> {
            val cloak = Brush.verticalGradient(listOf(highlightColor, bodyColor, shadeColor), drawY - u * 0.65f, drawY + u * 0.46f)
            drawRoundRect(cloak, Offset(cx - u * 0.58f, drawY - u * 0.64f), Size(u * 1.16f, u * 1.08f), CornerRadius(u * 0.38f))
            drawRoundRect(Ink, Offset(cx - u * 0.58f, drawY - u * 0.64f), Size(u * 1.16f, u * 1.08f), CornerRadius(u * 0.38f), style = Stroke(3f))
            val hat = Path().apply {
                moveTo(cx - u * 0.78f, drawY - u * 0.56f)
                lineTo(cx, drawY - u * 1.38f)
                lineTo(cx + u * 0.78f, drawY - u * 0.56f)
                close()
            }
            drawPath(hat, shadeColor); drawPath(hat, Ink, style = Stroke(2.4f))
            drawOval(accentColor, Offset(cx - u * 0.76f, drawY - u * 0.64f), Size(u * 1.52f, u * 0.22f))
            drawOval(Ink, Offset(cx - u * 0.76f, drawY - u * 0.64f), Size(u * 1.52f, u * 0.22f), style = Stroke(2f))
        }

        "crown" -> {
            val b = Brush.radialGradient(listOf(highlightColor, bodyColor, shadeColor), Offset(cx - u * 0.2f, drawY - u * 0.32f), u * 0.92f)
            drawRoundRect(b, Offset(cx - u * 0.60f, drawY - u * 0.68f), Size(u * 1.20f, u * 1.12f), CornerRadius(u * 0.34f))
            drawRoundRect(Ink, Offset(cx - u * 0.60f, drawY - u * 0.68f), Size(u * 1.20f, u * 1.12f), CornerRadius(u * 0.34f), style = Stroke(3f))
            val crown = Path().apply {
                moveTo(cx - u * 0.52f, drawY - u * 0.64f)
                lineTo(cx - u * 0.44f, drawY - u * 1.12f)
                lineTo(cx - u * 0.16f, drawY - u * 0.84f)
                lineTo(cx, drawY - u * 1.20f)
                lineTo(cx + u * 0.16f, drawY - u * 0.84f)
                lineTo(cx + u * 0.44f, drawY - u * 1.12f)
                lineTo(cx + u * 0.52f, drawY - u * 0.64f)
                close()
            }
            drawPath(crown, accentColor); drawPath(crown, Ink, style = Stroke(2.4f))
        }

        "crystal" -> {
            val gem = Path().apply {
                moveTo(cx, drawY - u * 1.06f)
                lineTo(cx + u * 0.64f, drawY - u * 0.26f)
                lineTo(cx + u * 0.44f, drawY + u * 0.42f)
                lineTo(cx - u * 0.44f, drawY + u * 0.42f)
                lineTo(cx - u * 0.64f, drawY - u * 0.26f)
                close()
            }
            val cb = Brush.linearGradient(listOf(highlightColor, bodyColor, shadeColor), Offset(cx - u * 0.4f, drawY - u * 1.0f), Offset(cx + u * 0.4f, drawY + u * 0.4f))
            drawPath(gem, cb); drawPath(gem, Ink, style = Stroke(3f))
            drawCircle(accentColor, radius = u * 0.16f, center = Offset(cx, drawY - u * 0.62f))
        }

        else -> { // "horned"
            val lHorn = Path().apply {
                moveTo(cx - u * 0.46f, drawY - u * 0.54f)
                lineTo(cx - u * 0.86f, drawY - u * 1.16f)
                lineTo(cx - u * 0.18f, drawY - u * 0.68f)
                close()
            }
            val rHorn = Path().apply {
                moveTo(cx + u * 0.46f, drawY - u * 0.54f)
                lineTo(cx + u * 0.86f, drawY - u * 1.16f)
                lineTo(cx + u * 0.18f, drawY - u * 0.68f)
                close()
            }
            drawPath(lHorn, accentColor); drawPath(lHorn, Ink, style = Stroke(2.4f))
            drawPath(rHorn, accentColor); drawPath(rHorn, Ink, style = Stroke(2.4f))
            val b = Brush.radialGradient(listOf(highlightColor, bodyColor, shadeColor), Offset(cx - u * 0.18f, drawY - u * 0.34f), u * 0.90f)
            drawRoundRect(b, Offset(cx - u * 0.60f, drawY - u * 0.68f), Size(u * 1.20f, u * 1.10f), CornerRadius(u * 0.32f))
            drawRoundRect(Ink, Offset(cx - u * 0.60f, drawY - u * 0.68f), Size(u * 1.20f, u * 1.10f), CornerRadius(u * 0.32f), style = Stroke(3f))
        }
    }

    // Expressive hero eyes & determined brows
    val eyeShift = facingX * u * 0.13f
    val eyeY = drawY - u * 0.22f
    when (h.avatarStyle) {
        "hood", "horned", "nexi" -> {
            val ec = Color(h.accentColor)
            drawCircle(ec.copy(alpha = 0.38f), radius = u * 0.16f, center = Offset(cx - u * 0.18f + eyeShift, eyeY))
            drawCircle(ec.copy(alpha = 0.38f), radius = u * 0.16f, center = Offset(cx + u * 0.18f + eyeShift, eyeY))
            drawCircle(ec, radius = u * 0.09f, center = Offset(cx - u * 0.18f + eyeShift, eyeY))
            drawCircle(ec, radius = u * 0.09f, center = Offset(cx + u * 0.18f + eyeShift, eyeY))
        }
        "skull" -> {
            drawCircle(EyeDark, radius = u * 0.13f, center = Offset(cx - u * 0.19f + eyeShift, eyeY))
            drawCircle(EyeDark, radius = u * 0.13f, center = Offset(cx + u * 0.19f + eyeShift, eyeY))
            drawCircle(Color(0xFFEF4444), radius = u * 0.055f, center = Offset(cx - u * 0.19f + eyeShift, eyeY))
            drawCircle(Color(0xFFEF4444), radius = u * 0.055f, center = Offset(cx + u * 0.19f + eyeShift, eyeY))
        }
        else -> {
            drawCircle(EyeDark, radius = u * 0.11f, center = Offset(cx - u * 0.19f + eyeShift, eyeY))
            drawCircle(EyeDark, radius = u * 0.11f, center = Offset(cx + u * 0.19f + eyeShift, eyeY))
            drawCircle(Color.White, radius = u * 0.045f, center = Offset(cx - u * 0.22f + eyeShift, eyeY - u * 0.03f))
            drawCircle(Color.White, radius = u * 0.045f, center = Offset(cx + u * 0.16f + eyeShift, eyeY - u * 0.03f))
        }
    }
        } // end head translate transform
    } // end torso squash/lean transform

    drawHeroIdentitySigil(h, drawX, torsoY - u * 0.10f, u, engine.worldTime)

    // Front-layer articulated arms, held weapon, & gripping gloved hand
    if (tpScaleX > 0.25f) {
        if (pose.leftArmInFront) {
            drawArticulatedArm(pose.leftShoulder, pose.leftElbow, pose.leftHand, u, bodyColor, gloveColor, accentColor, actionGlow, actionGlowColor)
        }
        if (pose.rightArmInFront) {
            drawArticulatedArm(pose.rightShoulder, pose.rightElbow, pose.rightHand, u, bodyColor, gloveColor, accentColor, actionGlow, actionGlowColor)
        }
        if (primaryWeapon != null &&
            ((pose.heldWeaponUseRight && pose.rightArmInFront) || (!pose.heldWeaponUseRight && pose.leftArmInFront))
        ) {
            drawWeaponIconWorld(
                w = primaryWeapon,
                wx = heldHandPos.x,
                wy = heldHandPos.y,
                u = u,
                worldTime = engine.worldTime,
                isHeldInHand = true,
                heldDegOverride = pose.heldWeaponDeg,
                swingSign = engine.heroSwingSign,
            )
            // Re-draw gripping glove cap over the handle so fingers visibly wrap around the weapon
            drawGrippingHandCap(heldHandPos, u, gloveColor, actionGlow, actionGlowColor)
        }
    }

    // Action VFX: tapered melee slash, shooting muzzle flash, cast hand orbs, ability sky-pillar
    drawHeroActionVfx(engine, pose, drawX, drawY - u * 0.34f, cy, u)

    // Glowing Bubble Shield
    if (engine.shield > 0) {
        val pulse = 1f + sin(engine.worldTime * 5f) * 0.06f
        val r = u * 1.18f * pulse
        val shieldCenter = Offset(drawX, drawY - u * 0.42f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, ShieldCyan.copy(alpha = 0.18f), ShieldCyan.copy(alpha = 0.58f)),
                center = shieldCenter,
                radius = r,
            ),
            radius = r,
            center = shieldCenter,
        )
        drawCircle(
            color = ShieldCyan.copy(alpha = 0.88f),
            radius = r,
            center = shieldCenter,
            style = Stroke(width = 2.8f),
        )
    }
}

internal fun DrawScope.drawWeaponTether(
    hx: Float,
    hy: Float,
    wx: Float,
    wy: Float,
    colorHex: Long,
    u: Float = 26f,
) {
    val c = Color(colorHex)
    val ps = (u / 26f).coerceIn(0.85f, 2.2f)
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(c.copy(alpha = 0.08f), c.copy(alpha = 0.28f)),
            start = Offset(hx, hy),
            end = Offset(wx, wy),
        ),
        start = Offset(hx, hy),
        end = Offset(wx, wy),
        strokeWidth = 2.0f * ps,
        cap = StrokeCap.Round,
    )
}

internal fun DrawScope.drawWeaponIconWorld(
    w: WeaponInstance,
    wx: Float,
    wy: Float,
    u: Float,
    worldTime: Float,
    isHeldInHand: Boolean = false,
    heldDegOverride: Float? = null,
    swingSign: Float = 1f,
) {
    val baseDeg = heldDegOverride ?: (180f - (w.aimAngle * 180f / PI.toFloat()))
    val accent = Color(w.type.accentHex)
    val punch = if (w.swingProgress > 0f) sin(w.swingProgress * PI.toFloat()) else 0f
    val baseCd = (w.type.cd * w.rarity.cooldownMult).coerceAtLeast(0.12f)
    val chargeRatio = (1f - (w.timer / baseCd)).coerceIn(0f, 1f)

    // Subtle weightless hover & banking lean on secondary orbiting weapons
    val hoverBob = if (isHeldInHand) 0f else sin(worldTime * 4.8f + w.id * 1.9f) * u * 0.085f
    val orbitLean = if (isHeldInHand) 0f else sin(worldTime * 3.1f + w.id * 1.4f) * 6.5f
    val swingBoost = if (!isHeldInHand && w.swingProgress > 0f) (punch * 115f - 48f) * swingSign else 0f
    val deg = baseDeg + orbitLean + when (w.type) {
        WeaponType.BAT, WeaponType.SCYTHE, WeaponType.HAMMER, WeaponType.THUNDER_AXE,
        WeaponType.KATANA, WeaponType.WHIP -> swingBoost
        else -> 0f
    }

    val gripShift = if (isHeldInHand) weaponGripShiftFactor(w.type) * u else 0f
    val gripRad = deg * (PI.toFloat() / 180f)
    // Shift origin forward along the weapon's rotated "-Y" axis so the handle sits locked inside the fist
    val anchorX = wx + sin(gripRad) * gripShift
    val anchorY = wy - cos(gripRad) * gripShift + hoverBob

    val thrustSign = when (w.type) {
        WeaponType.SHOTGUN, WeaponType.SLINGSHOT, WeaponType.CROSSBOW, WeaponType.CANNON -> -0.24f
        WeaponType.SPEAR, WeaponType.ICE_LANCE, WeaponType.DRILL -> 0.56f
        else -> 0.42f
    }
    val awx = if (isHeldInHand) anchorX else anchorX + sin(w.aimAngle) * punch * u * thrustSign
    val awy = if (isHeldInHand) anchorY else anchorY + cos(w.aimAngle) * punch * u * thrustSign * 0.72f

    // Rarity / EVO luminous halo & orbiting star sparks
    if (w.rarity != Rarity.COMMON) {
        val glowAlpha = 0.16f + w.rarity.tier * 0.065f
        drawCircle(w.rarity.color.copy(alpha = glowAlpha), radius = u * 0.64f, center = Offset(awx, awy))
        if (w.rarity == Rarity.AWAKENED) {
            val evoPulse = 1f + sin(worldTime * 7f + w.id) * 0.09f
            drawCircle(w.rarity.color.copy(alpha = 0.78f), radius = u * 0.74f * evoPulse, center = Offset(awx, awy), style = Stroke(2.4f))
            for (k in 0 until 3) {
                val sa = worldTime * 4.2f + k * (2f * PI.toFloat() / 3f) + w.id
                drawCircle(
                    color = Color(0xFFFFE066),
                    radius = (u * 0.075f).coerceAtLeast(2.2f),
                    center = Offset(awx + cos(sa) * u * 0.74f * evoPulse, awy + sin(sa) * u * 0.74f * evoPulse),
                )
            }
        }
    }

    // Active attack motion trails & shock rings per weapon archetype
    if (punch > 0.12f) {
        when (w.type) {
            WeaponType.BAT, WeaponType.SCYTHE, WeaponType.KATANA, WeaponType.DAGGER,
            WeaponType.HAMMER, WeaponType.THUNDER_AXE, WeaponType.WHIP -> {
                val trailCol = if (w.rarity == Rarity.AWAKENED) Color(0xFFFF4D6D) else accent
                withTransform({ rotate(deg, Offset(awx, awy)) }) {
                    val arcR = u * (0.86f + punch * 0.24f)
                    val startA = if (swingSign >= 0f) -150f else -30f
                    val sweepA = swingSign * 98f
                    drawArc(
                        color = trailCol.copy(alpha = punch * 0.56f),
                        startAngle = startA,
                        sweepAngle = sweepA,
                        useCenter = false,
                        topLeft = Offset(awx - arcR, awy - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = (u * 0.22f * punch).coerceAtLeast(3.5f), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White.copy(alpha = punch * 0.72f),
                        startAngle = startA,
                        sweepAngle = sweepA * 0.85f,
                        useCenter = false,
                        topLeft = Offset(awx - arcR, awy - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = (u * 0.08f * punch).coerceAtLeast(1.8f), cap = StrokeCap.Round),
                    )
                }
            }
            WeaponType.SPEAR, WeaponType.ICE_LANCE, WeaponType.DRILL -> {
                val tipX = awx + sin(gripRad) * u * (0.76f + punch * 0.22f)
                val tipY = awy - cos(gripRad) * u * (0.76f + punch * 0.22f)
                drawLine(
                    brush = Brush.linearGradient(listOf(Color.Transparent, accent.copy(alpha = punch * 0.82f), Color.White.copy(alpha = punch)), Offset(awx, awy), Offset(tipX, tipY)),
                    start = Offset(awx, awy),
                    end = Offset(tipX, tipY),
                    strokeWidth = (u * 0.14f * punch).coerceAtLeast(2.4f),
                    cap = StrokeCap.Round,
                )
            }
            WeaponType.SHOTGUN, WeaponType.CANNON, WeaponType.CROSSBOW, WeaponType.LASER_BEAM -> {
                val muzX = awx + sin(gripRad) * u * 0.72f
                val muzY = awy - cos(gripRad) * u * 0.72f
                drawCircle(
                    color = accent.copy(alpha = punch * 0.52f),
                    radius = u * (0.28f + (1f - punch) * 0.26f),
                    center = Offset(muzX, muzY),
                    style = Stroke(width = (u * 0.08f).coerceAtLeast(1.8f)),
                )
            }
            else -> {
                if (!isHeldInHand) {
                    drawCircle(
                        color = accent.copy(alpha = punch * 0.42f),
                        radius = u * (0.68f + punch * 0.26f),
                        center = Offset(awx, awy),
                        style = Stroke(3.0f),
                    )
                }
            }
        }
    }

    // Pop scale slightly at impact / fire apex for lively kinetic punch
    val popScale = 1f + punch * 0.18f
    withTransform({ scale(popScale, popScale, Offset(awx, awy)) }) {
        drawWeaponArtwork(
            type = w.type,
            cx = awx,
            cy = awy,
            u = u,
            deg = deg,
            worldTime = worldTime,
            punch = punch,
            chargeRatio = chargeRatio,
            swingSign = swingSign,
            isUiIcon = false,
            isEvolved = w.rarity == Rarity.AWAKENED,
        )
    }

    if (!isHeldInHand && w.rarity != Rarity.COMMON) {
        drawCircle(w.rarity.color, radius = 4f, center = Offset(awx, awy + u * 0.52f))
        drawCircle(Ink, radius = 4f, center = Offset(awx, awy + u * 0.52f), style = Stroke(1.2f))
    }
}

internal fun DrawScope.drawEnemyEntity(
    e: Enemy,
    sx: Float,
    sy: Float,
    u: Float,
    worldTime: Float,
) {
    val scaleMul = if (e.isElite && !e.isBoss) 1.24f else 1f
    val r = e.def.radius * u * scaleMul
    val spawn = e.spawnAnim.coerceIn(0f, 1f)
    val spawnProgress = 1f - spawn
    val spawnScale = if (spawn > 0.01f) {
        (0.28f + 0.72f * spawnProgress + sin(spawnProgress * PI.toFloat()) * 0.22f).coerceIn(0.24f, 1.18f)
    } else 1f
    val hurtWave = sin(e.hurtAnim.coerceIn(0f, 1f) * PI.toFloat())
    val atkWave = sin(e.attackAnim.coerceIn(0f, 1f) * PI.toFloat())
    val windup = e.windupAnim.coerceIn(0f, 1f)
    val climbLiftPx = e.climbY * u * 0.94f
    val isAirborne = e.def.id in setOf(
        "shadow_bat", "blood_bat", "thunder_drone", "ghost_wisp", "neon_wisp",
        "plasma_orb", "storm_caller", "boss_overlord",
    )
    val moveHop = if (isAirborne) 0f else abs(sin(e.walkPhase)) * u * 0.14f * e.moveRatio.coerceAtMost(1.2f)
    val windupPullX = -sin(e.facing) * windup * r * 0.16f
    val windupPullY = -cos(e.facing) * windup * r * 0.10f
    val lungeX = sin(e.facing) * atkWave * r * 0.48f + e.hurtDirX * hurtWave * r * 0.18f + windupPullX
    val lungeY = cos(e.facing) * atkWave * r * 0.30f + e.hurtDirZ * hurtWave * r * 0.10f + windupPullY
    val drawSx = sx + lungeX
    val drawSy = sy + lungeY - climbLiftPx
    val y = drawSy - r * 0.58f - moveHop + (1f - spawnScale).coerceAtLeast(0f) * r * 0.45f
    val base = if (e.flash > 0f) Color.White else Color(e.def.bodyHex)
    val dark = if (e.flash > 0f) Color(0xFFE2E8F0) else base.shade(0.62f)
    val light = if (e.flash > 0f) Color.White else base.tint(0.35f)

    // Ground contact shadow separates the chunky body from the arena and
    // tightens as flying or wall-climbing enemies rise above the floor.
    val shadowLift = e.climbY + if (isAirborne) 0.58f + abs(sin(e.walkPhase)) * 0.12f else 0f
    val shadowScale = (1f - shadowLift * 0.28f).coerceIn(0.42f, 1f)
    val shadowY = sy + r * (0.10f + shadowLift * 0.08f)
    drawOval(
        color = Color(0xFF070A16).copy(alpha = 0.38f * shadowScale),
        topLeft = Offset(sx - r * 1.05f * shadowScale, shadowY - r * 0.16f * shadowScale),
        size = Size(r * 2.10f * shadowScale, r * 0.42f * shadowScale),
    )

    // Spawn emerge portal ring on ground
    if (spawn > 0.04f) {
        val ringCol = when {
            e.isBoss -> Color(0xFFFF4D6D)
            e.isElite -> e.eliteTrait?.colorHex?.let { Color(it) } ?: Color(0xFFFACC15)
            else -> Color(e.def.bodyHex).tint(0.35f)
        }
        val ringScale = 0.55f + spawnProgress * 0.85f
        drawOval(
            color = ringCol.copy(alpha = spawn * 0.24f),
            topLeft = Offset(sx - r * 1.25f * ringScale, sy - r * 0.35f * ringScale),
            size = Size(r * 2.50f * ringScale, r * 0.70f * ringScale),
        )
        drawOval(
            color = ringCol.copy(alpha = spawn * 0.85f),
            topLeft = Offset(sx - r * 1.25f * ringScale, sy - r * 0.35f * ringScale),
            size = Size(r * 2.50f * ringScale, r * 0.70f * ringScale),
            style = Stroke(width = 2.6f),
        )
    }

    // Elite danger aura ring + back-half of 3D orbiting runic nodes
    if (e.isElite && !e.isBoss) {
        val eliteCol = e.eliteTrait?.colorHex?.let { Color(it) } ?: Color(0xFFFF4D6D)
        val pulse = 1.0f + sin(worldTime * 5.5f + e.id) * 0.06f
        val ps = (u / 26f).coerceIn(0.85f, 2.2f)
        drawOval(
            color = eliteCol.copy(alpha = 0.16f),
            topLeft = Offset(drawSx - r * 1.32f * pulse, drawSy - r * 0.36f * pulse),
            size = Size(r * 2.64f * pulse, r * 0.72f * pulse),
        )
        drawOval(
            color = eliteCol.copy(alpha = 0.78f),
            topLeft = Offset(drawSx - r * 1.22f * pulse, drawSy - r * 0.32f * pulse),
            size = Size(r * 2.44f * pulse, r * 0.64f * pulse),
            style = Stroke(width = 2.6f * ps),
        )
        for (k in 0 until 3) {
            val oa = worldTime * 3.0f + k * (2f * PI.toFloat() / 3f) + e.id
            if (sin(oa) >= 0f) continue
            val ox = drawSx + cos(oa) * r * 1.18f
            val oy = y + r * 0.10f + sin(oa) * r * 0.30f
            drawCircle(eliteCol.shade(0.72f), radius = (r * 0.11f).coerceAtLeast(3.0f * ps), center = Offset(ox, oy))
            drawCircle(Ink, radius = (r * 0.11f).coerceAtLeast(3.0f * ps), center = Offset(ox, oy), style = Stroke(1.0f * ps))
        }
    }

    // Phase 2 Enraged Boss Aura Ring
    if (e.isBoss && e.phase2) {
        val ps = (u / 26f).coerceIn(0.85f, 2.2f)
        val pulse = 1.0f + sin(worldTime * 9.0f + e.id) * 0.08f
        drawOval(
            color = Color(0xFFFF2D55).copy(alpha = 0.20f + 0.08f * sin(worldTime * 11f)),
            topLeft = Offset(drawSx - r * 1.48f * pulse, drawSy - r * 0.42f * pulse),
            size = Size(r * 2.96f * pulse, r * 0.84f * pulse),
        )
        drawOval(
            color = Color(0xFFFF4D6D).copy(alpha = 0.90f),
            topLeft = Offset(drawSx - r * 1.38f * pulse, drawSy - r * 0.38f * pulse),
            size = Size(r * 2.76f * pulse, r * 0.76f * pulse),
            style = Stroke(width = 3.2f * ps),
        )
        drawOval(
            color = Color(0xFFFFE066).copy(alpha = 0.65f),
            topLeft = Offset(drawSx - r * 1.16f * (2f - pulse), drawSy - r * 0.31f * (2f - pulse)),
            size = Size(r * 2.32f * (2f - pulse), r * 0.62f * (2f - pulse)),
            style = Stroke(width = 1.6f * ps),
        )
    }

    // Sharper windup telegraph glow ring when mob is about to fire or slam
    if (windup > 0.08f) {
        val warnCol = if (e.def.ranged) Color(0xFFFDE047) else Color(0xFFFF4D6D)
        val outerR = r * (1.02f + (1f - windup) * 0.42f)
        drawCircle(
            color = warnCol.copy(alpha = windup * 0.22f),
            radius = r * (0.95f * windup + 0.25f),
            center = Offset(drawSx, y),
        )
        drawCircle(
            color = warnCol.copy(alpha = (0.35f + windup * 0.60f).coerceAtMost(0.95f)),
            radius = outerR,
            center = Offset(drawSx, y),
            style = Stroke(width = 2.6f + windup * 2.2f),
        )
        if (e.def.ranged && windup > 0.42f) {
            val aimTipX = drawSx + sin(e.facing) * r * 0.75f
            val aimTipY = y - r * 0.15f + cos(e.facing) * r * 0.35f
            drawCircle(
                color = Color(0xFFFEF08A).copy(alpha = windup * 0.85f),
                radius = (r * 0.18f * windup).coerceAtLeast(3.5f),
                center = Offset(aimTipX, aimTipY),
            )
            drawCircle(
                color = Ink,
                radius = (r * 0.18f * windup).coerceAtLeast(3.5f),
                center = Offset(aimTipX, aimTipY),
                style = Stroke(1.3f),
            )
        }
    }

    // Foreshortened directional SE 2.5D contact shadow (sits on ground or on top of climbed wall)
    val hopShrink = ((1f - moveHop / (u * 0.9f)) * spawnScale.coerceAtMost(1f)).coerceIn(0.45f, 1f)
    drawOval(
        color = Color(0xFF060A1B).copy(alpha = if (e.isClimbing) 0.46f else 0.36f * hopShrink),
        topLeft = Offset(drawSx - r * 0.94f * hopShrink + r * 0.14f, drawSy - r * 0.14f + r * 0.06f),
        size = Size(r * 1.92f * hopShrink, r * 0.48f * hopShrink),
    )

    // Dynamic lean, hit-recoil tilt, climbing scramble wobble, & squash-stretch
    val moveLean = if (isAirborne) {
        sin(e.facing) * 16f * e.moveRatio.coerceAtMost(1.2f)
    } else {
        sin(e.facing) * (8f + 5f * e.moveRatio.coerceAtMost(1.2f)) * e.moveRatio.coerceAtMost(1.1f)
    }
    val climbWobble = if (e.isClimbing) sin(e.walkPhase * 1.4f) * 9.5f else 0f
    val atkLean = sin(e.facing) * atkWave * 15f - sin(e.facing) * windup * 9f
    val hurtLean = e.hurtDirX * hurtWave * 16f
    val idleBreath = (1f - e.moveRatio.coerceIn(0f, 1f)) * sin(worldTime * 2.35f + e.id * 0.31f) * 0.022f
    val stretchY = (1f - windup * 0.15f + atkWave * 0.13f - hurtWave * 0.14f + idleBreath +
        (if (isAirborne) 0f else e.moveRatio * sin(e.walkPhase * 2f) * 0.055f) + if (e.isClimbing) 0.06f else 0f).coerceIn(0.76f, 1.24f)
    val stretchX = (1f / stretchY).coerceIn(0.84f, 1.24f)

    withTransform({
        rotate(moveLean + atkLean + hurtLean + climbWobble, Offset(drawSx, y))
        scale(stretchX * spawnScale, stretchY * spawnScale, Offset(drawSx, drawSy))
    }) {
        drawDetailedMobBody(e, drawSx, drawSy, y, r, base, dark, light, worldTime)
        if (e.isElite && !e.isBoss) drawEliteMutation(e, drawSx, y, r, worldTime)
        val sheen = Path().apply {
            moveTo(drawSx - r * 0.46f, y - r * 0.20f)
            cubicTo(drawSx - r * 0.34f, y - r * 0.66f, drawSx + r * 0.12f, y - r * 0.72f, drawSx + r * 0.34f, y - r * 0.48f)
        }
        drawPath(sheen, Color.White.copy(alpha = if (e.flash > 0f) 0.35f else 0.12f), style = Stroke(width = (r * 0.055f).coerceAtLeast(1.2f), cap = StrokeCap.Round))
        drawLine(base.tint(0.22f).copy(alpha = 0.18f), Offset(drawSx - r * 0.42f, y + r * 0.34f), Offset(drawSx + r * 0.36f, y + r * 0.42f), (r * 0.035f).coerceAtLeast(1.1f), StrokeCap.Round)
    }

    if (e.empoweredMinion) {
        val pulse = 0.55f + 0.35f * sin(worldTime * 7f + e.id)
        drawOval(Color(0xFFFFB627).copy(alpha = pulse), Offset(drawSx - r * 0.86f, y + r * 0.52f), Size(r * 1.72f, r * 0.42f), style = Stroke((r * 0.09f).coerceAtLeast(2f)))
        drawCircle(Color(0xFFFFE28A).copy(alpha = pulse), radius = r * 0.12f, center = Offset(drawSx, y - r * 0.18f))
    }
    if (e.isBoss && e.invulnerableTimer > 0f) {
        val pulse = 0.42f + 0.28f * sin(worldTime * 10f)
        drawOval(Color(0xFFFF244F).copy(alpha = pulse), Offset(drawSx - r * 1.12f, y + r * 0.18f), Size(r * 2.24f, r * 1.24f), style = Stroke((r * 0.11f).coerceAtLeast(3f)))
        drawOval(Color(0xFFFFA3B1).copy(alpha = pulse * 0.8f), Offset(drawSx - r * 1.34f, y + r * 0.36f), Size(r * 2.68f, r * 0.58f), style = Stroke((r * 0.06f).coerceAtLeast(2f)))
    }

    // Animated elemental status particles orbiting afflicted monsters
    if (e.fireTimer > 0f || e.poisonTimer > 0f || e.shockTimer > 0f || e.voidTimer > 0f) {
        if (e.fireTimer > 0f) {
            for (k in 0..2) {
                val t = (worldTime * 3.2f + k * 0.33f + e.id * 0.19f) % 1f
                val fx = drawSx + sin(worldTime * 6f + k * 2.1f) * r * 0.65f
                val fy = y + r * 0.45f - t * r * 1.45f
                drawCircle(
                    color = (if (k % 2 == 0) Color(0xFFFF6B35) else Color(0xFFFDE047)).copy(alpha = (1f - t) * 0.88f),
                    radius = (r * 0.14f * (1f - t * 0.5f)).coerceAtLeast(2.4f),
                    center = Offset(fx, fy),
                )
            }
        }
        if (e.poisonTimer > 0f) {
            for (k in 0..1) {
                val t = (worldTime * 2.2f + k * 0.5f + e.id * 0.31f) % 1f
                val px = drawSx + cos(worldTime * 4f + k * 3.1f) * r * 0.60f
                val py = y + r * 0.35f - t * r * 1.2f
                drawCircle(
                    color = Color(0xFFA3E635).copy(alpha = (1f - t) * 0.82f),
                    radius = (r * 0.12f).coerceAtLeast(2.2f),
                    center = Offset(px, py),
                )
            }
        }
        if (e.shockTimer > 0f) {
            val za = worldTime * 15f + e.id
            val zx1 = drawSx + cos(za) * r * 0.95f
            val zy1 = y + sin(za) * r * 0.55f
            val zx2 = drawSx + cos(za + 1.1f) * r * 1.05f
            val zy2 = y + sin(za + 1.1f) * r * 0.60f
            drawLine(Color(0xFFFACC15), Offset(zx1, zy1), Offset(drawSx, y - r * 0.1f), 2.2f, StrokeCap.Round)
            drawLine(Color(0xFFFEF08A), Offset(drawSx, y - r * 0.1f), Offset(zx2, zy2), 2.0f, StrokeCap.Round)
        }
        if (e.voidTimer > 0f) {
            val va = -worldTime * 4.5f + e.id
            drawCircle(
                color = Color(0xFFA855F7).copy(alpha = 0.72f),
                radius = (r * 0.14f).coerceAtLeast(2.6f),
                center = Offset(drawSx + cos(va) * r * 0.88f, y + sin(va) * r * 0.42f),
            )
        }
    }

    // Front-half of 3D orbiting elite runic nodes (passing cleanly IN FRONT of enemy!)
    if (e.isElite && !e.isBoss) {
        val eliteCol = e.eliteTrait?.colorHex?.let { Color(it) } ?: Color(0xFFFF4D6D)
        val ps = (u / 26f).coerceIn(0.85f, 2.2f)
        for (k in 0 until 3) {
            val oa = worldTime * 3.0f + k * (2f * PI.toFloat() / 3f) + e.id
            if (sin(oa) < 0f) continue
            val ox = drawSx + cos(oa) * r * 1.18f
            val oy = y + r * 0.10f + sin(oa) * r * 0.30f
            drawCircle(eliteCol.tint(0.28f), radius = (r * 0.125f).coerceAtLeast(3.4f * ps), center = Offset(ox, oy))
            drawCircle(Ink, radius = (r * 0.125f).coerceAtLeast(3.4f * ps), center = Offset(ox, oy), style = Stroke(1.1f * ps))
        }
    }

    // Attack strike / cast flash arc in front of mob
    if (e.attackAnim > 0.12f) {
        val atkDeg = (e.facing * 180f / PI.toFloat()) - 90f
        if (e.def.ranged || e.isBoss) {
            drawCircle(
                color = (e.eliteTrait?.colorHex?.let { Color(it) } ?: Color(e.def.bodyHex)).copy(alpha = atkWave * 0.65f),
                radius = r * (0.9f + (1f - e.attackAnim) * 0.6f),
                center = Offset(drawSx + sin(e.facing) * r * 0.7f, y + cos(e.facing) * r * 0.4f),
                style = Stroke(width = 3.5f),
            )
        } else {
            withTransform({ rotate(atkDeg, Offset(drawSx, y)) }) {
                drawArc(
                    color = Color(0xFFFFE066).copy(alpha = e.attackAnim * 0.85f),
                    startAngle = -135f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(drawSx - r * 1.45f, y - r * 1.45f),
                    size = Size(r * 2.90f, r * 2.90f),
                    style = Stroke(width = (r * 0.18f * e.attackAnim).coerceAtLeast(3.5f), cap = StrokeCap.Round),
                )
            }
        }
    }

    // Elite glowing crown above head
    if (e.isElite && !e.isBoss) {
        val traitCol = e.eliteTrait?.colorHex?.let { Color(it) } ?: Color(0xFFFFD43B)
        val crownY = y - r * 1.08f
        val crown = Path().apply {
            moveTo(drawSx - r * 0.40f, crownY + r * 0.14f)
            lineTo(drawSx - r * 0.48f, crownY - r * 0.22f)
            lineTo(drawSx - r * 0.18f, crownY - r * 0.02f)
            lineTo(drawSx, crownY - r * 0.32f)
            lineTo(drawSx + r * 0.18f, crownY - r * 0.02f)
            lineTo(drawSx + r * 0.48f, crownY - r * 0.22f)
            lineTo(drawSx + r * 0.40f, crownY + r * 0.14f)
            close()
        }
        drawPath(crown, traitCol)
        drawPath(crown, Ink, style = Stroke(2f, join = StrokeJoin.Round))
    }

    // Ice block tint when monster is frozen
    if (e.freezeTimer > 0f) {
        drawRoundRect(
            color = Color(0xFF38BDF8).copy(alpha = 0.42f),
            topLeft = Offset(drawSx - r * 1.02f, y - r * 0.98f),
            size = Size(r * 2.04f, r * 1.92f),
            cornerRadius = CornerRadius(r * 0.28f),
        )
        drawRoundRect(
            color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
            topLeft = Offset(drawSx - r * 1.02f, y - r * 0.98f),
            size = Size(r * 2.04f, r * 1.92f),
            cornerRadius = CornerRadius(r * 0.28f),
            style = Stroke(width = 2.4f),
        )
    }

    // Compact elemental status badges above enemy (Fire, Frost, Poison, Shock, Void)
    if (e.fireTimer > 0f || e.freezeTimer > 0f || e.poisonTimer > 0f || e.shockTimer > 0f || e.voidTimer > 0f) {
        val ps = (u / 26f).coerceIn(0.85f, 2.2f)
        val dotColors = buildList {
            if (e.fireTimer > 0f) add(Color(0xFFFF6B35))
            if (e.freezeTimer > 0f) add(Color(0xFF38BDF8))
            if (e.poisonTimer > 0f) add(Color(0xFF84CC16))
            if (e.shockTimer > 0f) add(Color(0xFFFACC15))
            if (e.voidTimer > 0f) add(Color(0xFFA855F7))
        }
        val dotR = 3.2f * ps
        val spacing = dotR * 2.6f
        val startX = drawSx - ((dotColors.size - 1) * spacing) * 0.5f
        val badgeY = if (e.isBoss) y - r * 1.48f else y - r * (if (e.isElite) 1.72f else 1.24f) - 8f * ps
        dotColors.forEachIndexed { idx, col ->
            val cx = startX + idx * spacing
            drawCircle(Ink, radius = dotR + 1.1f * ps, center = Offset(cx, badgeY))
            drawCircle(col, radius = dotR, center = Offset(cx, badgeY))
        }
    }

    if (!e.isBoss && ((e.hp < e.maxHp && e.maxHp >= 35f) || e.isElite || e.isGoblin)) {
        val ps = (u / 26f).coerceIn(0.85f, 2.2f)
        val bw = r * 1.95f
        val bh = (if (e.isElite || e.isGoblin) 5.8f else 4.2f) * ps
        val bx = drawSx - bw / 2f
        val by = if (e.isElite) {
            y - r * 1.48f - bh - 4f * ps
        } else {
            y - r - bh - 6f * ps
        }
        val ratio = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawRoundRect(
            Color(0xFF0A0F24).copy(alpha = 0.86f),
            Offset(bx - 1.5f * ps, by - 1.5f * ps),
            Size(bw + 3f * ps, bh + 3f * ps),
            CornerRadius(bh * 0.65f),
        )
        val barColor = when {
            e.isGoblin -> Color(0xFFFACC15)
            e.isElite -> e.eliteTrait?.colorHex?.let { Color(it) } ?: Color(0xFFFBBF24)
            else -> Color(0xFFF43F5E)
        }
        if (ratio > 0.01f) {
            drawRoundRect(
                barColor,
                Offset(bx, by),
                Size(bw * ratio, bh),
                CornerRadius(bh * 0.5f),
            )
            // Soft top sheen for crisp, soothing readability
            drawRoundRect(
                Color.White.copy(alpha = 0.28f),
                Offset(bx, by),
                Size(bw * ratio, bh * 0.42f),
                CornerRadius(bh * 0.5f),
            )
        }
    }
}
