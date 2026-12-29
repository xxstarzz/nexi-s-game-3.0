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
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ArtInk = Color(0xFF0A0F1F)

private fun Color.artShade(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

private fun Color.artTint(amount: Float): Color = Color(
    red = (red + (1f - red) * amount).coerceIn(0f, 1f),
    green = (green + (1f - green) * amount).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
    alpha = alpha,
)

/** Handle offset below local (0, 0) in units of `u` so the hero's fist grips the real handle. */
internal fun weaponGripShiftFactor(type: WeaponType): Float = when (type) {
    WeaponType.BAT -> 0.30f
    WeaponType.SLINGSHOT -> 0.24f
    WeaponType.BOOMERANG -> 0.14f
    WeaponType.SHOTGUN -> 0.24f
    WeaponType.LIGHTNING -> 0.30f
    WeaponType.FIREWAND -> 0.30f
    WeaponType.SPEAR, WeaponType.ICE_LANCE -> 0.32f
    WeaponType.FROST_STAFF, WeaponType.METEOR_ROD -> 0.32f
    WeaponType.SCYTHE -> 0.32f
    WeaponType.CROSSBOW -> 0.24f
    WeaponType.HAMMER, WeaponType.THUNDER_AXE -> 0.32f
    WeaponType.POISON_FLASK -> 0.12f
    WeaponType.DAGGER, WeaponType.KATANA -> 0.26f
    WeaponType.LASER_BEAM, WeaponType.CANNON -> 0.22f
    WeaponType.WHIP -> 0.28f
    WeaponType.DRILL -> 0.24f
    WeaponType.SHIELD_BASH -> 0.04f
    WeaponType.VOID_TOME, WeaponType.SOLAR_ORB, WeaponType.AURA,
    WeaponType.SAW, WeaponType.CHAKRAM, WeaponType.SHURIKEN -> 0f
}

/** UI badge rotation angle so each weapon icon reads cleanly inside cards, HUD, and shop slots. */
internal fun weaponUiIconAngle(type: WeaponType): Float = when (type) {
    WeaponType.AURA,
    WeaponType.SAW,
    WeaponType.CHAKRAM,
    WeaponType.SHIELD_BASH,
    WeaponType.SOLAR_ORB,
    WeaponType.POISON_FLASK -> 0f
    WeaponType.VOID_TOME -> -8f
    WeaponType.SHURIKEN -> 18f
    WeaponType.BOOMERANG -> -22f
    WeaponType.CROSSBOW, WeaponType.SHOTGUN, WeaponType.LASER_BEAM, WeaponType.CANNON -> 36f
    else -> 38f
}

/**
 * Shared bespoke vector illustration for all 28 [WeaponType]s, used identically by
 * UI badges ([WeaponGlyphBadge]) and in-world held/orbiting weapons ([drawWeaponIconWorld]).
 */
internal fun DrawScope.drawWeaponArtwork(
    type: WeaponType,
    cx: Float,
    cy: Float,
    u: Float,
    deg: Float,
    worldTime: Float = 0f,
    punch: Float = 0f,
    chargeRatio: Float = 0f,
    swingSign: Float = 1f,
    isUiIcon: Boolean = false,
    isEvolved: Boolean = false,
) {
    val accent = if (isEvolved && isUiIcon) Color(0xFFFFD166) else Color(type.accentHex)
    val rim = (u * 0.068f).coerceIn(1.3f, 2.7f)
    val strokeDark = ArtInk

    // UI badges recenter tall handle-based weapons slightly downward before rotation so they never clip
    val uiCenterShift = if (isUiIcon) {
        when (type) {
            WeaponType.AURA, WeaponType.SAW, WeaponType.CHAKRAM,
            WeaponType.SHURIKEN, WeaponType.SHIELD_BASH, WeaponType.SOLAR_ORB,
            WeaponType.VOID_TOME, WeaponType.POISON_FLASK -> 0f
            else -> u * 0.11f
        }
    } else 0f

    withTransform({
        rotate(deg, Offset(cx, cy))
        if (uiCenterShift != 0f) translate(0f, uiCenterShift)
    }) {
        when (type) {
            WeaponType.BAT -> {
                val batBrush = Brush.horizontalGradient(
                    colors = listOf(accent.artTint(0.38f), accent, accent.artShade(0.60f)),
                    startX = cx - u * 0.18f,
                    endX = cx + u * 0.18f,
                )
                // Tapered slugger barrel + handle silhouette
                val batBody = Path().apply {
                    moveTo(cx - u * 0.16f, cy - u * 0.72f)
                    quadraticTo(cx, cy - u * 0.84f, cx + u * 0.16f, cy - u * 0.72f)
                    lineTo(cx + u * 0.09f, cy + u * 0.18f)
                    lineTo(cx + u * 0.11f, cy + u * 0.42f)
                    lineTo(cx - u * 0.11f, cy + u * 0.42f)
                    lineTo(cx - u * 0.09f, cy + u * 0.18f)
                    close()
                }
                drawPath(batBody, batBrush)
                // Grip tape wraps
                drawRoundRect(Color(0xFF78350F), Offset(cx - u * 0.08f, cy + u * 0.12f), Size(u * 0.16f, u * 0.28f), CornerRadius(u * 0.05f))
                drawLine(Color(0xFFFDE68A), Offset(cx - u * 0.08f, cy + u * 0.18f), Offset(cx + u * 0.08f, cy + u * 0.22f), rim * 0.9f)
                drawLine(Color(0xFFFDE68A), Offset(cx - u * 0.08f, cy + u * 0.28f), Offset(cx + u * 0.08f, cy + u * 0.32f), rim * 0.9f)
                // Steel collar band + iron studs
                drawRect(Color(0xFFE2E8F0), Offset(cx - u * 0.135f, cy - u * 0.42f), Size(u * 0.27f, u * 0.10f))
                for (sy in listOf(-0.62f, -0.52f)) {
                    drawCircle(Color(0xFFF8FAFC), u * 0.045f, Offset(cx - u * 0.14f, cy + sy * u))
                    drawCircle(Color(0xFFF8FAFC), u * 0.045f, Offset(cx + u * 0.14f, cy + sy * u))
                }
                drawPath(batBody, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
            }

            WeaponType.SLINGSHOT -> {
                val pullFactor = if (isUiIcon) 0.26f else (0.14f + chargeRatio * 0.20f - punch * 0.24f).coerceIn(-0.04f, 0.36f)
                val pouchY = cy - u * (0.28f - pullFactor)
                // Y-fork wooden handle & arms
                drawLine(Color(0xFF78350F), Offset(cx, cy + u * 0.38f), Offset(cx, cy - u * 0.04f), u * 0.17f, StrokeCap.Round)
                drawLine(Color(0xFF92400E), Offset(cx, cy - u * 0.02f), Offset(cx - u * 0.30f, cy - u * 0.44f), u * 0.12f, StrokeCap.Round)
                drawLine(Color(0xFF92400E), Offset(cx, cy - u * 0.02f), Offset(cx + u * 0.30f, cy - u * 0.44f), u * 0.12f, StrokeCap.Round)
                // Leather grip wrap
                drawRoundRect(Color(0xFF451A03), Offset(cx - u * 0.09f, cy + u * 0.12f), Size(u * 0.18f, u * 0.22f), CornerRadius(u * 0.05f))
                // Elastic rubber bands + golden pellet
                drawLine(accent, Offset(cx - u * 0.29f, cy - u * 0.42f), Offset(cx, pouchY), rim * 1.4f, StrokeCap.Round)
                drawLine(accent, Offset(cx + u * 0.29f, cy - u * 0.42f), Offset(cx, pouchY), rim * 1.4f, StrokeCap.Round)
                drawCircle(Color(0xFFFEF08A), u * (0.12f + punch * 0.05f), Offset(cx, pouchY))
                drawCircle(strokeDark, u * (0.12f + punch * 0.05f), Offset(cx, pouchY), style = Stroke(rim * 0.8f))
            }

            WeaponType.AURA -> {
                val pulse = if (isUiIcon) 1f else (0.90f + sin(worldTime * 8f) * 0.10f + punch * 0.34f)
                val rot = if (isUiIcon) 0f else worldTime * (135f + punch * 260f)
                drawCircle(accent.copy(alpha = 0.24f + punch * 0.28f), radius = u * 0.50f * pulse, center = Offset(cx, cy))
                withTransform({ rotate(rot, Offset(cx, cy)) }) {
                    drawCircle(accent, radius = u * 0.38f * pulse, center = Offset(cx, cy), style = Stroke(rim * 1.55f))
                    drawCircle(Color.White.copy(alpha = 0.78f), radius = u * 0.23f * pulse, center = Offset(cx, cy), style = Stroke(rim * 0.85f))
                    for (k in 0 until 4) {
                        val a = k * (PI.toFloat() / 2f)
                        val nx = cx + cos(a) * u * 0.38f * pulse
                        val ny = cy + sin(a) * u * 0.38f * pulse
                        drawCircle(Color.White, u * 0.085f, Offset(nx, ny))
                        drawCircle(strokeDark, u * 0.085f, Offset(nx, ny), style = Stroke(rim * 0.7f))
                    }
                }
                drawCircle(accent.artTint(0.55f), u * 0.11f * pulse, Offset(cx, cy))
            }

            WeaponType.BOOMERANG -> {
                val spinAngle = if (isUiIcon) 0f else worldTime * 22f + punch * 520f * swingSign
                withTransform({ rotate(spinAngle, Offset(cx, cy)) }) {
                    val wing = Path().apply {
                        moveTo(cx - u * 0.44f, cy + u * 0.22f)
                        quadraticTo(cx - u * 0.16f, cy - u * 0.52f, cx + u * 0.44f, cy + u * 0.18f)
                        quadraticTo(cx + u * 0.34f, cy + u * 0.26f, cx + u * 0.04f, cy - u * 0.12f)
                        quadraticTo(cx - u * 0.20f, cy - u * 0.12f, cx - u * 0.34f, cy + u * 0.28f)
                        close()
                    }
                    drawPath(wing, Brush.linearGradient(listOf(accent.artTint(0.30f), accent, accent.artShade(0.65f)), Offset(cx - u * 0.4f, cy - u * 0.4f), Offset(cx + u * 0.4f, cy + u * 0.2f)))
                    // Painted tip stripes
                    drawCircle(Color(0xFFFEF08A), u * 0.065f, Offset(cx - u * 0.30f, cy + u * 0.15f))
                    drawCircle(Color(0xFFFEF08A), u * 0.065f, Offset(cx + u * 0.30f, cy + u * 0.12f))
                    drawPath(wing, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
                }
            }

            WeaponType.SHOTGUN -> {
                val recoilShift = if (isUiIcon) 0f else punch * u * 0.10f
                val gunY = cy + recoilShift
                if (!isUiIcon && punch > 0.22f) {
                    drawCircle(Color(0xFFFDE047).copy(alpha = punch * 0.78f), u * 0.26f * punch, Offset(cx, gunY - u * 0.76f))
                    drawCircle(Color.White.copy(alpha = punch * 0.90f), u * 0.13f * punch, Offset(cx, gunY - u * 0.76f))
                }
                // Twin barrels
                drawRoundRect(Color(0xFF334155), Offset(cx - u * 0.16f, gunY - u * 0.66f), Size(u * 0.32f, u * 0.60f), CornerRadius(u * 0.06f))
                drawLine(Color(0xFF94A3B8), Offset(cx - u * 0.06f, gunY - u * 0.62f), Offset(cx - u * 0.06f, gunY - u * 0.12f), rim * 1.1f)
                drawLine(Color(0xFF94A3B8), Offset(cx + u * 0.06f, gunY - u * 0.62f), Offset(cx + u * 0.06f, gunY - u * 0.12f), rim * 1.1f)
                // Glowing energy receiver & pump grip
                drawRoundRect(accent, Offset(cx - u * 0.19f, gunY - u * 0.12f), Size(u * 0.38f, u * 0.24f), CornerRadius(u * 0.05f))
                drawRoundRect(Color(0xFF78350F), Offset(cx - u * 0.12f, gunY + u * 0.10f), Size(u * 0.24f, u * 0.30f), CornerRadius(u * 0.06f))
                drawRoundRect(strokeDark, Offset(cx - u * 0.16f, gunY - u * 0.66f), Size(u * 0.32f, u * 1.06f), CornerRadius(u * 0.06f), style = Stroke(rim))
            }

            WeaponType.LIGHTNING -> {
                // Steel insulated rod with copper Tesla coil rings
                drawLine(Color(0xFF334155), Offset(cx, cy + u * 0.42f), Offset(cx, cy - u * 0.22f), u * 0.13f, StrokeCap.Round)
                drawRoundRect(Color(0xFFD97706), Offset(cx - u * 0.14f, cy - u * 0.16f), Size(u * 0.28f, u * 0.14f), CornerRadius(u * 0.05f))
                // Twin capacitor prongs
                drawLine(Color(0xFF94A3B8), Offset(cx - u * 0.06f, cy - u * 0.18f), Offset(cx - u * 0.24f, cy - u * 0.56f), rim * 1.5f, StrokeCap.Round)
                drawLine(Color(0xFF94A3B8), Offset(cx + u * 0.06f, cy - u * 0.18f), Offset(cx + u * 0.24f, cy - u * 0.56f), rim * 1.5f, StrokeCap.Round)
                // Crackling bolt arc between prongs
                val jitter = if (isUiIcon) 0.04f else sin(worldTime * 48f) * (0.06f + punch * 0.08f)
                val arc = Path().apply {
                    moveTo(cx - u * 0.24f, cy - u * 0.54f)
                    lineTo(cx - u * 0.05f, cy - u * (0.64f + jitter))
                    lineTo(cx + u * 0.06f, cy - u * (0.44f - jitter))
                    lineTo(cx + u * 0.24f, cy - u * 0.54f)
                }
                drawCircle(accent.copy(alpha = 0.40f + punch * 0.38f), u * (0.28f + punch * 0.14f), Offset(cx, cy - u * 0.54f))
                drawPath(arc, accent, style = Stroke(rim * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(arc, Color.White, style = Stroke(rim * 0.7f, cap = StrokeCap.Round))
            }

            WeaponType.FIREWAND -> {
                val sway = if (isUiIcon) 0f else sin(worldTime * 15f) * u * (0.04f + punch * 0.06f)
                val flameH = u * (0.42f + if (isUiIcon) 0f else (sin(worldTime * 19f) * 0.05f + punch * 0.18f))
                // Carved wooden wand shaft + brass jewel cradle
                drawLine(Color(0xFF78350F), Offset(cx, cy + u * 0.42f), Offset(cx, cy - u * 0.18f), u * 0.13f, StrokeCap.Round)
                drawRoundRect(Color(0xFFF59E0B), Offset(cx - u * 0.14f, cy - u * 0.24f), Size(u * 0.28f, u * 0.12f), CornerRadius(u * 0.05f))
                // Animated flickering flame tongue
                val outerFlame = Path().apply {
                    moveTo(cx - u * 0.18f, cy - u * 0.24f)
                    quadraticTo(cx - u * 0.28f, cy - u * 0.50f, cx + sway, cy - u * 0.24f - flameH)
                    quadraticTo(cx + u * 0.28f, cy - u * 0.50f, cx + u * 0.18f, cy - u * 0.24f)
                    close()
                }
                drawCircle(accent.copy(alpha = 0.35f + punch * 0.35f), u * (0.30f + punch * 0.12f), Offset(cx, cy - u * 0.46f))
                drawPath(outerFlame, accent)
                drawPath(outerFlame, strokeDark, style = Stroke(rim * 0.85f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFFDE047), u * 0.12f, Offset(cx + sway * 0.4f, cy - u * 0.40f))
            }

            WeaponType.SAW -> {
                val spin = if (isUiIcon) 14f else worldTime * (600f + punch * 440f)
                val r = u * (0.37f + punch * 0.09f)
                if (!isUiIcon && punch > 0.15f) {
                    drawCircle(accent.copy(alpha = punch * 0.32f), r * 1.45f, Offset(cx, cy), style = Stroke(rim * 1.8f))
                }
                withTransform({ rotate(spin, Offset(cx, cy)) }) {
                    val teeth = 8
                    val sawPath = Path().apply {
                        for (t in 0 until teeth) {
                            val a0 = t * (2f * PI.toFloat() / teeth)
                            val aTip = a0 + 0.26f
                            val aNext = (t + 1) * (2f * PI.toFloat() / teeth)
                            val sx = cx + cos(a0) * r * 0.78f
                            val sy = cy + sin(a0) * r * 0.78f
                            val tx = cx + cos(aTip) * r * 1.28f
                            val ty = cy + sin(aTip) * r * 1.28f
                            val nx = cx + cos(aNext) * r * 0.78f
                            val ny = cy + sin(aNext) * r * 0.78f
                            if (t == 0) moveTo(sx, sy) else lineTo(sx, sy)
                            lineTo(tx, ty)
                            lineTo(nx, ny)
                        }
                        close()
                    }
                    drawPath(sawPath, Color(0xFFE2E8F0))
                    drawPath(sawPath, strokeDark, style = Stroke(rim * 0.9f, join = StrokeJoin.Round))
                    drawCircle(accent, r * 0.66f, Offset(cx, cy))
                    drawCircle(Color(0xFFEF4444), r * 0.34f, Offset(cx, cy))
                    drawCircle(Color(0xFF0F172A), r * 0.14f, Offset(cx, cy))
                }
            }

            WeaponType.SPEAR -> {
                val thrust = if (isUiIcon) 0f else -punch * u * 0.22f
                val sy = cy + thrust
                // Gold-tipped Sky Spear shaft + winged guard + crimson streamer + diamond point
                drawLine(Color(0xFFB45309), Offset(cx, sy + u * 0.48f), Offset(cx, sy - u * 0.24f), u * 0.10f, StrokeCap.Round)
                // Winged crossguard
                drawLine(Color(0xFFFACC15), Offset(cx - u * 0.22f, sy - u * 0.22f), Offset(cx + u * 0.22f, sy - u * 0.22f), rim * 1.5f, StrokeCap.Round)
                // Fluttering ribbon
                val rib = if (isUiIcon) 0.04f else sin(worldTime * 14f) * 0.08f
                val ribbon = Path().apply {
                    moveTo(cx, sy - u * 0.18f)
                    quadraticTo(cx + u * 0.22f, sy - u * (0.04f + rib), cx + u * 0.14f, sy + u * 0.16f)
                }
                drawPath(ribbon, Color(0xFFF43F5E), style = Stroke(rim * 1.1f, cap = StrokeCap.Round))
                val tip = Path().apply {
                    moveTo(cx, sy - u * 0.84f)
                    lineTo(cx + u * 0.18f, sy - u * 0.34f)
                    lineTo(cx, sy - u * 0.22f)
                    lineTo(cx - u * 0.18f, sy - u * 0.34f)
                    close()
                }
                drawPath(tip, Brush.horizontalGradient(listOf(accent, Color.White, accent.artShade(0.7f)), cx - u * 0.18f, cx + u * 0.18f))
                drawPath(tip, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
            }

            WeaponType.FROST_STAFF -> {
                val spin = if (isUiIcon) 0f else worldTime * (75f + punch * 220f)
                // Glacial staff + crescent cradle + 6-point rotating snowflake crystal
                drawLine(Color(0xFF334155), Offset(cx, cy + u * 0.44f), Offset(cx, cy - u * 0.18f), u * 0.12f, StrokeCap.Round)
                drawArc(
                    color = Color(0xFF93C5FD),
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - u * 0.24f, cy - u * 0.56f),
                    size = Size(u * 0.48f, u * 0.42f),
                    style = Stroke(rim * 1.4f, cap = StrokeCap.Round),
                )
                val crysY = cy - u * 0.46f
                drawCircle(accent.copy(alpha = 0.34f + punch * 0.32f), u * (0.28f + punch * 0.10f), Offset(cx, crysY))
                withTransform({ rotate(spin, Offset(cx, crysY)) }) {
                    val arm = u * 0.24f
                    for (k in 0 until 3) {
                        val a = k * (PI.toFloat() / 3f)
                        drawLine(
                            Color(0xFFE0F2FE),
                            Offset(cx - cos(a) * arm, crysY - sin(a) * arm),
                            Offset(cx + cos(a) * arm, crysY + sin(a) * arm),
                            rim * 1.2f,
                            StrokeCap.Round,
                        )
                    }
                    drawCircle(accent, u * 0.09f, Offset(cx, crysY))
                }
            }

            WeaponType.SCYTHE -> {
                // Dark pole + crimson ferrule + sweeping crescent reaper blade
                drawLine(Color(0xFF334155), Offset(cx - u * 0.06f, cy + u * 0.48f), Offset(cx - u * 0.06f, cy - u * 0.52f), u * 0.11f, StrokeCap.Round)
                drawCircle(Color(0xFFF43F5E), u * 0.09f, Offset(cx - u * 0.06f, cy - u * 0.42f))
                val blade = Path().apply {
                    moveTo(cx - u * 0.14f, cy - u * 0.54f)
                    quadraticTo(cx + u * 0.54f, cy - u * 0.72f, cx + u * 0.56f, cy - u * 0.06f)
                    quadraticTo(cx + u * 0.28f, cy - u * 0.38f, cx - u * 0.10f, cy - u * 0.34f)
                    close()
                }
                drawPath(blade, Brush.linearGradient(listOf(Color(0xFFF8FAFC), accent, accent.artShade(0.55f)), Offset(cx, cy - u * 0.6f), Offset(cx + u * 0.55f, cy - u * 0.1f)))
                drawPath(blade, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
            }

            WeaponType.CHAKRAM -> {
                val spin = if (isUiIcon) 15f else worldTime * (420f + punch * 380f)
                withTransform({ rotate(spin, Offset(cx, cy)) }) {
                    val r = u * 0.35f
                    drawCircle(accent.copy(alpha = 0.26f + punch * 0.25f), r * 1.25f, Offset(cx, cy))
                    // 4 curved sun-ray edge blades
                    for (k in 0 until 4) {
                        val a = k * (PI.toFloat() / 2f)
                        val fin = Path().apply {
                            moveTo(cx + cos(a - 0.18f) * r * 0.85f, cy + sin(a - 0.18f) * r * 0.85f)
                            lineTo(cx + cos(a + 0.14f) * r * 1.42f, cy + sin(a + 0.14f) * r * 1.42f)
                            lineTo(cx + cos(a + 0.36f) * r * 0.85f, cy + sin(a + 0.36f) * r * 0.85f)
                            close()
                        }
                        drawPath(fin, Color(0xFFFEF08A))
                        drawPath(fin, strokeDark, style = Stroke(rim * 0.7f))
                    }
                    drawCircle(accent, r, Offset(cx, cy), style = Stroke(u * 0.13f))
                    drawCircle(strokeDark, r + u * 0.06f, Offset(cx, cy), style = Stroke(rim * 0.8f))
                    drawCircle(Color.White, r * 0.58f, Offset(cx, cy), style = Stroke(rim * 0.75f))
                }
            }

            WeaponType.CROSSBOW -> {
                val drawDist = if (isUiIcon) 0.14f else (0.04f + chargeRatio * 0.18f - punch * 0.16f).coerceIn(0f, 0.22f)
                // Stock rail
                drawLine(Color(0xFF78350F), Offset(cx, cy + u * 0.42f), Offset(cx, cy - u * 0.52f), u * 0.13f, StrokeCap.Round)
                // Curved bow prod
                val prod = Path().apply {
                    moveTo(cx - u * 0.44f, cy - u * 0.16f)
                    quadraticTo(cx, cy - u * 0.48f, cx + u * 0.44f, cy - u * 0.16f)
                }
                drawPath(prod, accent, style = Stroke(u * 0.11f, cap = StrokeCap.Round))
                drawPath(prod, strokeDark, style = Stroke(rim * 0.85f, cap = StrokeCap.Round))
                // Taut bowstring
                val stringY = cy - u * (0.20f - drawDist)
                drawLine(Color.White, Offset(cx - u * 0.42f, cy - u * 0.16f), Offset(cx, stringY), rim * 0.85f)
                drawLine(Color.White, Offset(cx + u * 0.42f, cy - u * 0.16f), Offset(cx, stringY), rim * 0.85f)
                // Loaded emerald bolt
                if (isUiIcon || punch < 0.6f) {
                    drawLine(Color(0xFFE2E8F0), Offset(cx, stringY), Offset(cx, cy - u * 0.62f), rim * 1.1f, StrokeCap.Round)
                    val head = Path().apply {
                        moveTo(cx, cy - u * 0.74f)
                        lineTo(cx + u * 0.09f, cy - u * 0.56f)
                        lineTo(cx - u * 0.09f, cy - u * 0.56f)
                        close()
                    }
                    drawPath(head, accent)
                }
            }

            WeaponType.HAMMER -> {
                // Leather-wrapped haft + pommel + beveled Thor anvil head with glowing storm rune
                drawLine(Color(0xFF78350F), Offset(cx, cy + u * 0.48f), Offset(cx, cy - u * 0.30f), u * 0.13f, StrokeCap.Round)
                drawCircle(Color(0xFFFACC15), u * 0.09f, Offset(cx, cy + u * 0.48f))
                val headLeft = cx - u * 0.38f
                val headTop = cy - u * 0.66f
                val headW = u * 0.76f
                val headH = u * 0.38f
                drawRoundRect(
                    Brush.horizontalGradient(listOf(accent.artShade(0.7f), accent.artTint(0.35f), accent.artShade(0.7f)), headLeft, headLeft + headW),
                    Offset(headLeft, headTop),
                    Size(headW, headH),
                    CornerRadius(u * 0.08f),
                )
                // Beveled side bands + center rune lightning bolt
                drawLine(Color(0xFFE0E7FF), Offset(headLeft + u * 0.12f, headTop + rim), Offset(headLeft + u * 0.12f, headTop + headH - rim), rim)
                drawLine(Color(0xFFE0E7FF), Offset(headLeft + headW - u * 0.12f, headTop + rim), Offset(headLeft + headW - u * 0.12f, headTop + headH - rim), rim)
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.85f + punch * 0.15f), u * 0.075f, Offset(cx, headTop + headH * 0.5f))
                drawRoundRect(strokeDark, Offset(headLeft, headTop), Size(headW, headH), CornerRadius(u * 0.08f), style = Stroke(rim))
            }

            WeaponType.POISON_FLASK -> {
                val slosh = if (isUiIcon) 0f else sin(worldTime * 7f) * 0.06f
                // Glass round flask + flared neck + cork stopper + glowing toxic venom
                drawRoundRect(Color(0xFF92400E), Offset(cx - u * 0.09f, cy - u * 0.48f), Size(u * 0.18f, u * 0.16f), CornerRadius(u * 0.04f))
                drawRoundRect(Color(0xFFCBD5E1), Offset(cx - u * 0.13f, cy - u * 0.35f), Size(u * 0.26f, u * 0.13f), CornerRadius(u * 0.05f))
                val bulbY = cy + u * 0.06f
                val bulbR = u * 0.33f
                drawCircle(Color(0xFF1E293B), bulbR, Offset(cx, bulbY))
                drawCircle(accent.copy(alpha = 0.88f), bulbR * 0.84f, Offset(cx, bulbY + u * 0.03f))
                // Rising venom bubbles
                val bOffset = if (isUiIcon) 0f else (worldTime * 0.35f) % 1f
                drawCircle(Color(0xFFECFCCB), u * 0.06f, Offset(cx - u * 0.10f + slosh * u, bulbY - bOffset * u * 0.18f))
                drawCircle(Color(0xFFECFCCB), u * 0.045f, Offset(cx + u * 0.12f, bulbY + u * 0.06f - bOffset * u * 0.14f))
                // Glass specular gleam
                drawArc(Color.White.copy(alpha = 0.72f), 205f, 65f, false, Offset(cx - bulbR * 0.78f, bulbY - bulbR * 0.78f), Size(bulbR * 1.56f, bulbR * 1.56f), style = Stroke(rim * 0.9f, cap = StrokeCap.Round))
                drawCircle(strokeDark, bulbR, Offset(cx, bulbY), style = Stroke(rim))
            }

            WeaponType.DAGGER -> {
                fun drawSingleBlade(offsetX: Float, tiltDeg: Float, scaleLen: Float) {
                    withTransform({ rotate(tiltDeg, Offset(cx + offsetX, cy)) }) {
                        val blade = Path().apply {
                            moveTo(cx + offsetX, cy - u * 0.66f * scaleLen)
                            lineTo(cx + offsetX + u * 0.11f, cy + u * 0.08f)
                            lineTo(cx + offsetX - u * 0.11f, cy + u * 0.08f)
                            close()
                        }
                        drawPath(blade, Brush.horizontalGradient(listOf(Color.White, accent, accent.artShade(0.6f)), cx + offsetX - u * 0.11f, cx + offsetX + u * 0.11f))
                        drawPath(blade, strokeDark, style = Stroke(rim * 0.9f, join = StrokeJoin.Round))
                        // Crossguard + hilt
                        drawLine(Color(0xFFFACC15), Offset(cx + offsetX - u * 0.18f, cy + u * 0.10f), Offset(cx + offsetX + u * 0.18f, cy + u * 0.10f), rim * 1.4f, StrokeCap.Round)
                        drawLine(Color(0xFF475569), Offset(cx + offsetX, cy + u * 0.12f), Offset(cx + offsetX, cy + u * 0.34f), u * 0.09f, StrokeCap.Round)
                    }
                }
                if (isUiIcon) {
                    // Crossed twin daggers in icon!
                    drawSingleBlade(-u * 0.06f, -30f, 0.92f)
                    drawSingleBlade(u * 0.06f, 30f, 0.92f)
                } else {
                    drawSingleBlade(0f, 0f, 1.0f)
                }
            }

            WeaponType.LASER_BEAM -> {
                val chargeGlow = if (isUiIcon) 0.5f else (chargeRatio * 0.7f + punch)
                // Futuristic rail housing + twin focusing fins + glowing magenta prism core
                drawRoundRect(Color(0xFF1E293B), Offset(cx - u * 0.18f, cy - u * 0.38f), Size(u * 0.36f, u * 0.76f), CornerRadius(u * 0.10f))
                drawRoundRect(Color(0xFF475569), Offset(cx - u * 0.24f, cy - u * 0.58f), Size(u * 0.12f, u * 0.44f), CornerRadius(u * 0.04f))
                drawRoundRect(Color(0xFF475569), Offset(cx + u * 0.12f, cy - u * 0.58f), Size(u * 0.12f, u * 0.44f), CornerRadius(u * 0.04f))
                // Glowing prism crystal between fins
                val crystal = Path().apply {
                    moveTo(cx, cy - u * 0.72f)
                    lineTo(cx + u * 0.12f, cy - u * 0.46f)
                    lineTo(cx, cy - u * 0.24f)
                    lineTo(cx - u * 0.12f, cy - u * 0.46f)
                    close()
                }
                drawCircle(accent.copy(alpha = 0.30f + chargeGlow * 0.35f), u * (0.24f + punch * 0.14f), Offset(cx, cy - u * 0.48f))
                drawPath(crystal, accent)
                drawPath(crystal, Color.White.copy(alpha = 0.75f), style = Stroke(rim * 0.7f))
                drawRoundRect(strokeDark, Offset(cx - u * 0.18f, cy - u * 0.38f), Size(u * 0.36f, u * 0.76f), CornerRadius(u * 0.10f), style = Stroke(rim))
            }

            WeaponType.METEOR_ROD -> {
                val starSpin = if (isUiIcon) 0f else worldTime * (85f + punch * 240f)
                // Celestial scepter shaft + orbiting comet ring + 5-point shooting star head
                drawLine(Color(0xFF1E3A8A), Offset(cx, cy + u * 0.46f), Offset(cx, cy - u * 0.20f), u * 0.12f, StrokeCap.Round)
                val starY = cy - u * 0.44f
                drawCircle(accent.copy(alpha = 0.32f + punch * 0.35f), u * (0.34f + punch * 0.12f), Offset(cx, starY))
                drawOval(Color(0xFFFDE047).copy(alpha = 0.75f), Offset(cx - u * 0.34f, starY - u * 0.14f), Size(u * 0.68f, u * 0.28f), style = Stroke(rim))
                withTransform({ rotate(starSpin, Offset(cx, starY)) }) {
                    val star = Path().apply {
                        for (k in 0 until 10) {
                            val a = -PI.toFloat() / 2f + k * (PI.toFloat() / 5f)
                            val rad = if (k % 2 == 0) u * 0.28f else u * 0.12f
                            val px = cx + cos(a) * rad
                            val py = starY + sin(a) * rad
                            if (k == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(star, Color(0xFFFEF08A))
                    drawPath(star, strokeDark, style = Stroke(rim * 0.8f, join = StrokeJoin.Round))
                }
            }

            WeaponType.WHIP -> {
                val wave = if (isUiIcon) 1f else sin(worldTime * 16f) * (1f - punch * 0.75f)
                val snapReach = if (isUiIcon) 0f else punch * u * 0.24f
                // Handle + brass guard
                drawLine(Color(0xFF78350F), Offset(cx, cy + u * 0.42f), Offset(cx, cy + u * 0.12f), u * 0.13f, StrokeCap.Round)
                drawCircle(Color(0xFFFACC15), u * 0.09f, Offset(cx, cy + u * 0.10f))
                // Undulating flame lash
                val tipX = cx - u * 0.14f * wave
                val tipY = cy - u * 0.66f - snapReach
                val lash = Path().apply {
                    moveTo(cx, cy + u * 0.10f)
                    cubicTo(
                        cx + u * 0.42f * wave, cy - u * 0.08f,
                        cx - u * 0.44f * wave, cy - u * 0.38f,
                        tipX, tipY,
                    )
                }
                drawPath(lash, accent.copy(alpha = 0.45f), style = Stroke(u * 0.18f, cap = StrokeCap.Round))
                drawPath(lash, accent, style = Stroke(u * 0.10f, cap = StrokeCap.Round))
                drawCircle(Color(0xFFFDE047), u * (0.11f + punch * 0.08f), Offset(tipX, tipY))
            }

            WeaponType.SHURIKEN -> {
                val spin = if (isUiIcon) 0f else worldTime * 540f + punch * 320f * swingSign
                withTransform({ rotate(spin, Offset(cx, cy)) }) {
                    val r = u * 0.44f
                    val star = Path().apply {
                        for (k in 0 until 4) {
                            val a = k * (PI.toFloat() / 2f)
                            val b1 = a - 0.34f
                            val b2 = a + 0.34f
                            if (k == 0) moveTo(cx + cos(b1) * r * 0.36f, cy + sin(b1) * r * 0.36f)
                            else lineTo(cx + cos(b1) * r * 0.36f, cy + sin(b1) * r * 0.36f)
                            lineTo(cx + cos(a) * r, cy + sin(a) * r)
                            lineTo(cx + cos(b2) * r * 0.36f, cy + sin(b2) * r * 0.36f)
                        }
                        close()
                    }
                    drawPath(star, Color(0xFFE2E8F0))
                    drawPath(star, accent, style = Stroke(rim * 1.15f, join = StrokeJoin.Round))
                    drawPath(star, strokeDark, style = Stroke(rim * 0.7f, join = StrokeJoin.Round))
                    drawCircle(Color(0xFF0F172A), r * 0.22f, Offset(cx, cy))
                    drawCircle(accent, r * 0.22f, Offset(cx, cy), style = Stroke(rim * 0.8f))
                }
            }

            WeaponType.SHIELD_BASH -> {
                val shield = Path().apply {
                    moveTo(cx - u * 0.36f, cy - u * 0.38f)
                    lineTo(cx + u * 0.36f, cy - u * 0.38f)
                    lineTo(cx + u * 0.34f, cy + u * 0.08f)
                    quadraticTo(cx, cy + u * 0.50f, cx, cy + u * 0.50f)
                    quadraticTo(cx, cy + u * 0.50f, cx - u * 0.34f, cy + u * 0.08f)
                    close()
                }
                drawPath(shield, Brush.verticalGradient(listOf(accent.artTint(0.32f), accent, accent.artShade(0.65f)), cy - u * 0.38f, cy + u * 0.48f))
                drawPath(shield, Color(0xFFE2E8F0), style = Stroke(rim * 1.5f, join = StrokeJoin.Round))
                drawPath(shield, strokeDark, style = Stroke(rim * 0.85f, join = StrokeJoin.Round))
                // Shield crest + center boss
                drawLine(Color.White.copy(alpha = 0.8f), Offset(cx - u * 0.18f, cy - u * 0.12f), Offset(cx, cy + u * 0.14f), rim * 1.1f, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.8f), Offset(cx + u * 0.18f, cy - u * 0.12f), Offset(cx, cy + u * 0.14f), rim * 1.1f, StrokeCap.Round)
                drawCircle(Color(0xFFFEF08A), u * 0.11f, Offset(cx, cy - u * 0.06f))
            }

            WeaponType.CANNON -> {
                val recoilShift = if (isUiIcon) 0f else punch * u * 0.12f
                val canY = cy + recoilShift
                if (!isUiIcon && punch > 0.22f) {
                    drawCircle(Color(0xFFFF9F1C).copy(alpha = punch * 0.72f), u * 0.32f * punch, Offset(cx, canY - u * 0.72f))
                }
                // Flared brass-banded cannon barrel + wooden carriage grip
                val barrel = Path().apply {
                    moveTo(cx - u * 0.22f, canY - u * 0.56f)
                    lineTo(cx + u * 0.22f, canY - u * 0.56f)
                    lineTo(cx + u * 0.18f, canY + u * 0.22f)
                    lineTo(cx - u * 0.18f, canY + u * 0.22f)
                    close()
                }
                drawPath(barrel, Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF475569), Color(0xFF1E293B)), cx - u * 0.22f, cx + u * 0.22f))
                drawRoundRect(accent, Offset(cx - u * 0.24f, canY - u * 0.62f), Size(u * 0.48f, u * 0.12f), CornerRadius(u * 0.05f))
                drawRoundRect(accent, Offset(cx - u * 0.20f, canY - u * 0.04f), Size(u * 0.40f, u * 0.10f), CornerRadius(u * 0.04f))
                // Spark fuse at breech
                val sparkR = u * (0.08f + if (isUiIcon) 0f else sin(worldTime * 22f) * 0.03f)
                drawCircle(Color(0xFFFDE047), sparkR, Offset(cx + u * 0.16f, canY + u * 0.28f))
                drawPath(barrel, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
            }

            WeaponType.KATANA -> {
                // Slightly curved single-edge emerald-wind Katana + gold circular tsuba + wrapped tsuka hilt
                drawLine(Color(0xFF1E293B), Offset(cx, cy + u * 0.44f), Offset(cx, cy + u * 0.12f), u * 0.10f, StrokeCap.Round)
                drawOval(Color(0xFFFACC15), Offset(cx - u * 0.16f, cy + u * 0.06f), Size(u * 0.32f, u * 0.10f))
                val blade = Path().apply {
                    moveTo(cx - u * 0.05f, cy + u * 0.08f)
                    quadraticTo(cx - u * 0.10f, cy - u * 0.42f, cx + u * 0.06f, cy - u * 0.80f)
                    lineTo(cx + u * 0.14f, cy - u * 0.68f)
                    quadraticTo(cx + u * 0.03f, cy - u * 0.36f, cx + u * 0.06f, cy + u * 0.08f)
                    close()
                }
                drawPath(blade, Brush.linearGradient(listOf(Color(0xFFF8FAFC), accent), Offset(cx, cy - u * 0.78f), Offset(cx, cy + u * 0.08f)))
                drawPath(blade, strokeDark, style = Stroke(rim * 0.85f, join = StrokeJoin.Round))
            }

            WeaponType.SOLAR_ORB -> {
                val spin = if (isUiIcon) 0f else worldTime * (95f + punch * 260f)
                val sunR = u * (0.24f + punch * 0.08f)
                drawCircle(accent.copy(alpha = 0.28f + punch * 0.30f), u * 0.48f, Offset(cx, cy))
                // Astrolabe dual gimbal rings
                withTransform({ rotate(25f + spin * 0.6f, Offset(cx, cy)) }) {
                    drawOval(Color(0xFFF59E0B), Offset(cx - u * 0.44f, cy - u * 0.18f), Size(u * 0.88f, u * 0.36f), style = Stroke(rim * 1.15f))
                }
                withTransform({ rotate(-28f - spin * 0.9f, Offset(cx, cy)) }) {
                    drawOval(Color(0xFFFEF08A), Offset(cx - u * 0.44f, cy - u * 0.18f), Size(u * 0.88f, u * 0.36f), style = Stroke(rim * 1.0f))
                }
                drawCircle(Brush.radialGradient(listOf(Color.White, accent, Color(0xFFF59E0B)), Offset(cx, cy), sunR), sunR, Offset(cx, cy))
                drawCircle(strokeDark, sunR, Offset(cx, cy), style = Stroke(rim * 0.8f))
            }

            WeaponType.VOID_TOME -> {
                val breathe = if (isUiIcon) 0f else sin(worldTime * 4.5f) * u * 0.04f
                // Open spellbook cover + crisp cream pages + floating spinning void vortex rune
                drawRoundRect(accent.artShade(0.55f), Offset(cx - u * 0.40f, cy - u * 0.24f), Size(u * 0.80f, u * 0.56f), CornerRadius(u * 0.08f))
                drawRoundRect(Color(0xFFF8FAFC), Offset(cx - u * 0.33f, cy - u * 0.19f), Size(u * 0.31f, u * 0.44f), CornerRadius(u * 0.05f))
                drawRoundRect(Color(0xFFF8FAFC), Offset(cx + u * 0.02f, cy - u * 0.19f), Size(u * 0.31f, u * 0.44f), CornerRadius(u * 0.05f))
                drawLine(strokeDark, Offset(cx, cy - u * 0.22f), Offset(cx, cy + u * 0.28f), rim)
                drawRoundRect(strokeDark, Offset(cx - u * 0.40f, cy - u * 0.24f), Size(u * 0.80f, u * 0.56f), CornerRadius(u * 0.08f), style = Stroke(rim))
                // Hovering arcane orb & rune above spine
                val orbY = cy - u * 0.24f + breathe
                drawCircle(accent.copy(alpha = 0.48f + punch * 0.35f), u * (0.20f + punch * 0.10f), Offset(cx, orbY))
                drawCircle(Color(0xFFF0ABFC), u * 0.10f, Offset(cx, orbY))
            }

            WeaponType.DRILL -> {
                val vibX = if (isUiIcon) 0f else sin(worldTime * 55f) * u * (0.015f + punch * 0.04f)
                val dx = cx + vibX
                // Armored yellow/slate power housing + conical steel auger drill bit
                drawRoundRect(Color(0xFF334155), Offset(dx - u * 0.21f, cy + u * 0.04f), Size(u * 0.42f, u * 0.34f), CornerRadius(u * 0.08f))
                drawRoundRect(Color(0xFFFACC15), Offset(dx - u * 0.24f, cy - u * 0.02f), Size(u * 0.48f, u * 0.12f), CornerRadius(u * 0.04f))
                val cone = Path().apply {
                    moveTo(dx, cy - u * 0.74f)
                    lineTo(dx + u * 0.22f, cy - u * 0.02f)
                    lineTo(dx - u * 0.22f, cy - u * 0.02f)
                    close()
                }
                drawPath(cone, Brush.horizontalGradient(listOf(accent.artShade(0.7f), Color.White, accent), dx - u * 0.22f, dx + u * 0.22f))
                // Animated spiral auger grooves
                val phase = if (isUiIcon) 0.3f else (worldTime * (4f + punch * 8f)) % 1f
                for (k in 0 until 3) {
                    val t = ((k / 3f) + phase) % 1f
                    val y0 = cy - u * 0.68f + t * u * 0.62f
                    val halfW = u * 0.03f + t * u * 0.17f
                    drawLine(strokeDark.copy(alpha = 0.75f), Offset(dx - halfW, y0), Offset(dx + halfW, y0 + u * 0.08f), rim * 1.1f, StrokeCap.Round)
                }
                drawPath(cone, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
            }

            WeaponType.ICE_LANCE -> {
                val thrust = if (isUiIcon) 0f else -punch * u * 0.22f
                val iy = cy + thrust
                // Frosted pole + jagged crystal ice guard + barbed glacier lance point
                drawLine(Color(0xFF1E3A8A), Offset(cx, iy + u * 0.48f), Offset(cx, iy - u * 0.16f), u * 0.10f, StrokeCap.Round)
                val guard = Path().apply {
                    moveTo(cx - u * 0.26f, iy - u * 0.22f)
                    lineTo(cx, iy - u * 0.10f)
                    lineTo(cx + u * 0.26f, iy - u * 0.22f)
                    lineTo(cx, iy - u * 0.32f)
                    close()
                }
                drawPath(guard, Color(0xFF38BDF8))
                val blade = Path().apply {
                    moveTo(cx, iy - u * 0.84f)
                    lineTo(cx + u * 0.19f, iy - u * 0.36f)
                    lineTo(cx + u * 0.08f, iy - u * 0.32f)
                    lineTo(cx + u * 0.15f, iy - u * 0.22f)
                    lineTo(cx - u * 0.15f, iy - u * 0.22f)
                    lineTo(cx - u * 0.08f, iy - u * 0.32f)
                    lineTo(cx - u * 0.19f, iy - u * 0.36f)
                    close()
                }
                drawPath(blade, Brush.horizontalGradient(listOf(Color(0xFF7DD3FC), Color.White, accent), cx - u * 0.19f, cx + u * 0.19f))
                drawPath(blade, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
            }

            WeaponType.THUNDER_AXE -> {
                // Dark iron battleaxe shaft + double-headed crescent storm blades + lightning crest
                drawLine(Color(0xFF451A03), Offset(cx, cy + u * 0.48f), Offset(cx, cy - u * 0.56f), u * 0.12f, StrokeCap.Round)
                val leftBlade = Path().apply {
                    moveTo(cx - u * 0.04f, cy - u * 0.24f)
                    quadraticTo(cx - u * 0.44f, cy - u * 0.08f, cx - u * 0.46f, cy - u * 0.46f)
                    quadraticTo(cx - u * 0.44f, cy - u * 0.72f, cx - u * 0.04f, cy - u * 0.54f)
                    close()
                }
                val rightBlade = Path().apply {
                    moveTo(cx + u * 0.04f, cy - u * 0.24f)
                    quadraticTo(cx + u * 0.44f, cy - u * 0.08f, cx + u * 0.46f, cy - u * 0.46f)
                    quadraticTo(cx + u * 0.44f, cy - u * 0.72f, cx + u * 0.04f, cy - u * 0.54f)
                    close()
                }
                drawPath(leftBlade, Brush.verticalGradient(listOf(Color(0xFFFEF08A), accent), cy - u * 0.70f, cy - u * 0.12f))
                drawPath(rightBlade, Brush.verticalGradient(listOf(Color(0xFFFEF08A), accent), cy - u * 0.70f, cy - u * 0.12f))
                drawPath(leftBlade, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
                drawPath(rightBlade, strokeDark, style = Stroke(rim, join = StrokeJoin.Round))
                // Center electric gem
                drawCircle(Color(0xFF38BDF8), u * (0.11f + punch * 0.04f), Offset(cx, cy - u * 0.40f))
                drawCircle(strokeDark, u * 0.11f, Offset(cx, cy - u * 0.40f), style = Stroke(rim * 0.8f))
            }
        }

        // Awakened weapons carry a common forged-gold rune treatment while
        // keeping each weapon's silhouette and attack motion recognizable.
        if (isEvolved) {
            val pulse = 0.78f + 0.22f * sin(if (isUiIcon) 0f else worldTime * 7f + punch * 3f)
            val orbit = if (isUiIcon) 18f else worldTime * (52f + punch * 90f)
            val haloY = cy - u * 0.15f
            drawOval(
                Brush.horizontalGradient(listOf(Color(0x00FFD166), Color(0x66FFD166), Color(0x00FFD166))),
                Offset(cx - u * 0.58f, haloY - u * 0.15f),
                Size(u * 1.16f, u * 0.30f),
            )
            drawOval(Color(0xFFFFD166).copy(alpha = 0.58f * pulse), Offset(cx - u * 0.56f, haloY - u * 0.15f), Size(u * 1.12f, u * 0.30f), style = Stroke(rim * 0.72f))
            withTransform({ rotate(orbit, Offset(cx, haloY)) }) {
                for (i in 0..2) {
                    val a = i * (2f * PI.toFloat() / 3f) - PI.toFloat() / 2f
                    val px = cx + cos(a) * u * 0.62f
                    val py = haloY + sin(a) * u * 0.24f
                    val shard = Path().apply {
                        moveTo(px, py - u * 0.075f)
                        lineTo(px + u * 0.055f, py)
                        lineTo(px, py + u * 0.075f)
                        lineTo(px - u * 0.055f, py)
                        close()
                    }
                    drawPath(shard, Color(0xFFFFE7A3).copy(alpha = pulse))
                    drawPath(shard, Color(0xFF8B5A18), style = Stroke(rim * 0.42f))
                }
            }
        }
    }
}
