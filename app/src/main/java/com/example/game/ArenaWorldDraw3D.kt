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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal const val Z_SCALE = 0.80f       // Lower oblique camera opens up floor depth
internal const val WALL_HEIGHT_U = 1.78f // Taller extrusions give the arena stronger 3D silhouettes
internal const val CRATE_HEIGHT_U = 1.02f

// Consistent upper-left key light casting soft SE shadows across the entire 2.5D world
internal const val SHADOW_DIR_X = 0.34f
internal const val SHADOW_DIR_Y = 0.24f

internal val DeepTwilight = Color(0xFF141930)
internal val SoftInk = Color(0xFF0E1328)
internal val WarmBrass = Color(0xFFE9C46A)

internal fun Color.blendToward(target: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = red + (target.red - red) * t,
        green = green + (target.green - green) * t,
        blue = blue + (target.blue - blue) * t,
        alpha = alpha + (target.alpha - alpha) * t,
    )
}

internal fun Color.mulShade(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

/**
 * Casts an angled 3D ground shadow polygon stretching down-right (SE) from the base footprint.
 */
internal fun DrawScope.drawBoxCastShadow(
    left: Float,
    top: Float,
    w: Float,
    d: Float,
    heightPx: Float,
    alpha: Float = 0.26f,
) {
    val sx = heightPx * SHADOW_DIR_X
    val sy = heightPx * SHADOW_DIR_Y
    val p = Path().apply {
        moveTo(left + w, top)
        lineTo(left + w + sx, top + sy)
        lineTo(left + w + sx, top + d + sy)
        lineTo(left + sx, top + d + sy)
        lineTo(left, top + d)
        lineTo(left + w, top + d)
        close()
    }
    drawPath(p, Color(0xFF060A1B).copy(alpha = alpha))
}

internal fun DrawScope.drawExtrudedWall25D(
    w: RoomWall,
    left: Float,
    top: Float,
    u: Float,
    uz: Float,
    ps: Float,
    theme: FloorTheme = PlaygroundWorld.floorTheme(1),
) {
    val ww = w.w * u
    val wd = w.d * uz
    val wallH = WALL_HEIGHT_U * u
    val sideDepth = (u * 0.22f).coerceAtMost(ww * 0.20f)
    val corner = (u * 0.08f).coerceAtMost(ww * 0.22f)

    val topHi = Color(theme.wallTopHiHex)
    val topLo = Color(theme.wallTopLoHex)
    val frontHi = Color(theme.wallFrontHiHex)
    val frontLo = Color(theme.wallFrontLoHex)
    val trimCol = Color(theme.wallTrimHex)
    val rightHi = frontHi.mulShade(0.68f)
    val rightLo = frontLo.mulShade(0.62f)
    val specularCol = topHi.blendToward(Color.White, 0.42f)

    // 1. Subtle floor ambient occlusion collar hugging the wall base
    drawRoundRect(
        color = Color(0xFF06091A).copy(alpha = 0.22f),
        topLeft = Offset(left - 2.5f * ps, top - 1.5f * ps),
        size = Size(ww + sideDepth + 5f * ps, wd + 4f * ps),
        cornerRadius = CornerRadius(u * 0.14f),
    )

    // 2. Right oblique 3D shaded side face
    val rightFace = Path().apply {
        moveTo(left + ww, top - wallH)
        lineTo(left + ww + sideDepth, top - wallH + sideDepth * 0.55f)
        lineTo(left + ww + sideDepth, top + wd + sideDepth * 0.55f)
        lineTo(left + ww, top + wd)
        close()
    }
    drawPath(
        rightFace,
        brush = Brush.verticalGradient(
            colors = listOf(rightHi, rightLo),
            startY = top - wallH,
            endY = top + wd,
        ),
    )

    // 3. Front vertical themed masonry facade
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(frontHi, frontHi.blendToward(frontLo, 0.52f), frontLo),
            startY = top + wd - wallH,
            endY = top + wd,
        ),
        topLeft = Offset(left, top + wd - wallH),
        size = Size(ww, wallH),
    )

    // Stone courses / horizontal mortar line + vertical block seams
    val courseY = top + wd - wallH * 0.50f
    drawLine(
        color = frontLo.mulShade(0.55f).copy(alpha = 0.42f),
        start = Offset(left + 2f * ps, courseY),
        end = Offset(left + ww - 2f * ps, courseY),
        strokeWidth = 1.1f * ps,
    )
    val segW = u * 2.6f
    var px = left + segW
    while (px < left + ww - u * 0.35f) {
        drawLine(
            color = frontLo.mulShade(0.45f).copy(alpha = 0.60f),
            start = Offset(px, top + wd - wallH + u * 0.08f),
            end = Offset(px, top + wd - u * 0.14f),
            strokeWidth = 1.5f * ps,
        )
        drawLine(
            color = topHi.copy(alpha = 0.22f),
            start = Offset(px + 1.4f * ps, top + wd - wallH + u * 0.10f),
            end = Offset(px + 1.4f * ps, top + wd - u * 0.18f),
            strokeWidth = 1.1f * ps,
        )
        px += segW
    }

    // Lower plinth ledge
    val plinthH = u * 0.22f
    drawRect(
        color = frontLo.mulShade(0.58f).copy(alpha = 0.84f),
        topLeft = Offset(left, top + wd - plinthH),
        size = Size(ww, plinthH),
    )
    drawLine(
        color = topHi.copy(alpha = 0.30f),
        start = Offset(left, top + wd - plinthH),
        end = Offset(left + ww, top + wd - plinthH),
        strokeWidth = 1.1f * ps,
    )

    // 4. Sunlit top roof cap
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(topHi, topHi.blendToward(topLo, 0.5f), topLo),
            start = Offset(left, top - wallH),
            end = Offset(left + ww, top - wallH + wd),
        ),
        topLeft = Offset(left, top - wallH),
        size = Size(ww, wd),
        cornerRadius = CornerRadius(corner),
    )
    val topSideTri = Path().apply {
        moveTo(left + ww, top - wallH)
        lineTo(left + ww + sideDepth, top - wallH + sideDepth * 0.55f)
        lineTo(left + ww, top - wallH + wd)
        close()
    }
    drawPath(topSideTri, topLo.mulShade(0.75f))

    // Key-light specular ridge on NW edges
    drawLine(
        color = specularCol.copy(alpha = 0.45f),
        start = Offset(left + 1.5f * ps, top - wallH + 1f * ps),
        end = Offset(left + ww - 1.5f * ps, top - wallH + 1f * ps),
        strokeWidth = 1.4f * ps,
    )
    drawLine(
        color = specularCol.copy(alpha = 0.40f),
        start = Offset(left + 1.5f * ps, top - wallH + wd - 1f * ps),
        end = Offset(left + ww - 1.5f * ps, top - wallH + wd - 1f * ps),
        strokeWidth = 1.4f * ps,
    )
    // Floor-themed inlaid trim recessed inside top cap
    val inset = 2.4f * ps
    if (ww > inset * 2.5f && wd > inset * 2.5f) {
        drawRoundRect(
            color = trimCol.copy(alpha = 0.42f),
            topLeft = Offset(left + inset, top - wallH + inset),
            size = Size(ww - inset * 2f, wd - inset * 2f),
            cornerRadius = CornerRadius((corner - inset).coerceAtLeast(1f)),
            style = Stroke(width = 1.3f * ps),
        )
    }

    // 5. Crisp soft outer ink outline around entire 3D block silhouette
    val silhouette = Path().apply {
        moveTo(left, top - wallH)
        lineTo(left + ww, top - wallH)
        lineTo(left + ww + sideDepth, top - wallH + sideDepth * 0.55f)
        lineTo(left + ww + sideDepth, top + wd + sideDepth * 0.55f)
        lineTo(left + ww, top + wd)
        lineTo(left, top + wd)
        close()
    }
    drawPath(silhouette, SoftInk.copy(alpha = 0.88f), style = Stroke(1.6f * ps, join = StrokeJoin.Round))
    drawLine(
        SoftInk.copy(alpha = 0.72f),
        Offset(left + ww, top - wallH + wd),
        Offset(left + ww, top + wd),
        1.2f * ps,
    )
}

internal fun DrawScope.drawExtrudedCrate25D(
    c: Crate,
    cx: Float,
    cy: Float,
    u: Float,
    uz: Float,
    ps: Float,
) {
    val szW = if (c.isChest) u * 1.18f else u * 0.96f
    val szD = if (c.isChest) uz * 1.02f else uz * 0.84f
    val h = if (c.isChest) CRATE_HEIGHT_U * 1.02f * u else CRATE_HEIGHT_U * u
    val sideX = u * 0.24f
    val sideY = uz * 0.20f
    val left = cx - szW * 0.5f

    val topHi = when {
        c.hitFlash > 0f -> Color.White
        c.isChest -> Color(0xFFFDE68A)
        else -> Color(0xFFD99A60)
    }
    val topLo = when {
        c.hitFlash > 0f -> Color(0xFFE2E8F0)
        c.isChest -> Color(0xFFEAB308)
        else -> Color(0xFFB36E37)
    }
    val frontHi = when {
        c.hitFlash > 0f -> Color(0xFFE2E8F0)
        c.isChest -> Color(0xFFD99406)
        else -> Color(0xFF94562B)
    }
    val frontLo = when {
        c.hitFlash > 0f -> Color(0xFFCBD5E1)
        c.isChest -> Color(0xFF9F6008)
        else -> Color(0xFF6B3A19)
    }
    val rightCol = when {
        c.hitFlash > 0f -> Color(0xFF94A3B8)
        c.isChest -> Color(0xFF7D4906)
        else -> Color(0xFF4F2A11)
    }

    // Cast SE ground shadow polygon
    drawBoxCastShadow(left, cy - szD * 0.45f, szW, szD * 0.58f, h * 1.05f, alpha = 0.30f)

    // Right oblique 3D shaded side face
    val rightFace = Path().apply {
        moveTo(left + szW, cy - h - szD * 0.65f)
        lineTo(left + szW + sideX, cy - h - szD * 0.65f + sideY)
        lineTo(left + szW + sideX, cy + sideY)
        lineTo(left + szW, cy)
        close()
    }
    drawPath(rightFace, rightCol)

    // Front extruded face
    drawRect(
        brush = Brush.verticalGradient(listOf(frontHi, frontLo), startY = cy - h, endY = cy),
        topLeft = Offset(left, cy - h),
        size = Size(szW, h),
    )

    // Top lid (slightly arched dome on golden chests!)
    if (c.isChest) {
        val domeH = u * 0.24f
        val lidPath = Path().apply {
            moveTo(left, cy - h)
            lineTo(left, cy - h - szD * 0.40f)
            quadraticTo(cx, cy - h - szD * 0.90f - domeH, left + szW, cy - h - szD * 0.40f)
            lineTo(left + szW, cy - h)
            close()
        }
        drawPath(
            lidPath,
            brush = Brush.verticalGradient(listOf(topHi, topLo), startY = cy - h - szD * 0.90f - domeH, endY = cy - h),
        )
        drawPath(lidPath, SoftInk, style = Stroke(1.5f * ps, join = StrokeJoin.Round))
        // Shaded iron reinforcing straps curving over chest
        for (frac in listOf(0.24f, 0.76f)) {
            val sx = left + szW * frac
            drawLine(Color(0xFF78350F).copy(alpha = 0.85f), Offset(sx, cy - h - szD * 0.58f), Offset(sx, cy), 2.4f * ps)
        }
        // Horizontal band + 3D protruding brass latch
        drawRect(Color(0xFF78350F).copy(alpha = 0.88f), Offset(left + 1.5f * ps, cy - h * 0.62f), Size(szW - 3f * ps, u * 0.16f))
        drawRoundRect(
            SoftInk,
            Offset(cx - u * 0.16f, cy - h * 0.68f),
            Size(u * 0.32f, u * 0.34f),
            CornerRadius(u * 0.08f),
        )
        drawRoundRect(
            Color(0xFFFEF08A),
            Offset(cx - u * 0.12f, cy - h * 0.64f),
            Size(u * 0.24f, u * 0.25f),
            CornerRadius(u * 0.06f),
        )
        drawCircle(Color(0xFF78350F), radius = u * 0.045f, center = Offset(cx, cy - h * 0.50f))
    } else {
        // 3D slanted top wood lid
        val topFace = Path().apply {
            moveTo(left, cy - h)
            lineTo(left + sideX, cy - h - szD * 0.65f + sideY)
            lineTo(left + szW + sideX, cy - h - szD * 0.65f + sideY)
            lineTo(left + szW, cy - h)
            close()
        }
        drawPath(
            topFace,
            brush = Brush.linearGradient(
                colors = listOf(topHi, topLo),
                start = Offset(left, cy - h - szD * 0.65f),
                end = Offset(left + szW + sideX, cy - h),
            ),
        )
        // Crossed diagonal timber braces + plank seams
        drawLine(Color(0xFF4F2A11).copy(alpha = 0.72f), Offset(left + szW * 0.14f, cy - h * 0.86f), Offset(left + szW * 0.86f, cy - h * 0.14f), 2.0f * ps, StrokeCap.Round)
        drawLine(Color(0xFF4F2A11).copy(alpha = 0.72f), Offset(left + szW * 0.86f, cy - h * 0.86f), Offset(left + szW * 0.14f, cy - h * 0.14f), 2.0f * ps, StrokeCap.Round)
        // Top bevel highlight
        drawLine(Color(0xFFF3CFA4).copy(alpha = 0.45f), Offset(left + 1.5f * ps, cy - h + 1f * ps), Offset(left + szW - 1.5f * ps, cy - h + 1f * ps), 1.3f * ps)
        drawPath(topFace, SoftInk, style = Stroke(1.4f * ps, join = StrokeJoin.Round))
    }

    drawRect(SoftInk, Offset(left, cy - h), Size(szW, h), style = Stroke(1.5f * ps))
    drawPath(rightFace, SoftInk, style = Stroke(1.4f * ps, join = StrokeJoin.Round))
}

internal fun DrawScope.drawJumpPad3D(
    px: Float,
    py: Float,
    u: Float,
    uz: Float,
    ps: Float,
    worldTime: Float,
    phase: Float,
) {
    val pulse = 0.92f + sin(worldTime * 4.2f + phase) * 0.08f
    val h = u * 0.28f
    // Soft ground shadow stretched SE
    drawOval(
        Color(0xFF060A1B).copy(alpha = 0.34f),
        Offset(px - 1.50f * u + u * 0.14f, py - 1.25f * uz + h + u * 0.10f),
        Size(3.04f * u, 2.75f * uz),
    )
    // Extruded cylindrical base skirt with side-to-side lighting gradient
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF155E75), Color(0xFF0B3B4D), Color(0xFF082532)),
            startX = px - 1.50f * u,
            endX = px + 1.50f * u,
        ),
        topLeft = Offset(px - 1.50f * u, py - 1.42f * uz + h),
        size = Size(3.00f * u, 2.84f * uz),
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF164E63), Color(0xFF0E7490), Color(0xFF083344)),
            startX = px - 1.50f * u,
            endX = px + 1.50f * u,
        ),
        topLeft = Offset(px - 1.50f * u, py),
        size = Size(3.00f * u, h),
    )
    // Sculpted concave top pad
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF67E8F9).copy(alpha = 0.55f), Color(0xFF0E7490), Color(0xFF0C4A6E)),
            center = Offset(px - u * 0.25f, py - uz * 0.25f),
            radius = 1.8f * u,
        ),
        topLeft = Offset(px - 1.50f * u, py - 1.42f * uz),
        size = Size(3.00f * u, 2.84f * uz),
    )
    drawOval(
        Color(0xFFA5F3FC).copy(alpha = 0.85f),
        Offset(px - 1.12f * u * pulse, py - 1.06f * uz * pulse),
        Size(2.24f * u * pulse, 2.12f * uz * pulse),
        style = Stroke(2.2f * ps),
    )
    // Floating bobbing 3D chevron hovering ABOVE the pad
    val lift = u * (0.26f + 0.14f * sin(worldTime * 4.5f + phase))
    val chevShadow = Path().apply {
        moveTo(px - u * 0.40f, py + uz * 0.20f)
        lineTo(px, py - uz * 0.34f)
        lineTo(px + u * 0.40f, py + uz * 0.20f)
    }
    drawPath(chevShadow, Color(0xFF083344).copy(alpha = 0.45f), style = Stroke(2.6f * ps, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val chev = Path().apply {
        moveTo(px - u * 0.42f, py + uz * 0.20f - lift)
        lineTo(px, py - uz * 0.36f - lift)
        lineTo(px + u * 0.42f, py + uz * 0.20f - lift)
    }
    drawPath(chev, Color(0xFFE0F2FE).copy(alpha = 0.94f), style = Stroke(2.6f * ps, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.drawTeleporter3D(
    px: Float,
    py: Float,
    u: Float,
    uz: Float,
    ps: Float,
    c: Color,
    worldTime: Float,
) {
    val h = u * 0.24f
    // Vertical soft energy cylinder
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, c.copy(alpha = 0.10f), c.copy(alpha = 0.24f)),
            startY = py - u * 3.8f,
            endY = py,
        ),
        topLeft = Offset(px - u * 1.15f, py - u * 3.8f),
        size = Size(u * 2.30f, u * 3.8f),
    )
    // Stepped 3D stone base rim
    drawOval(Color(0xFF060A1B).copy(alpha = 0.32f), Offset(px - 1.78f * u + u * 0.10f, py - 1.62f * uz + h + u * 0.08f), Size(3.56f * u, 3.24f * uz))
    drawOval(Color(0xFF1E293B), Offset(px - 1.74f * u, py - 1.68f * uz + h), Size(3.48f * u, 3.36f * uz))
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(c.copy(alpha = 0.42f), Color(0xFF1E293B)),
            center = Offset(px, py),
            radius = 1.9f * u,
        ),
        topLeft = Offset(px - 1.70f * u, py - 1.64f * uz),
        size = Size(3.40f * u, 3.28f * uz),
    )
    drawOval(c.copy(alpha = 0.55f), Offset(px - 1.70f * u, py - 1.64f * uz), Size(3.40f * u, 3.28f * uz), style = Stroke(1.6f * ps))

    // Staggered dual 3D orbiting rings floating at two heights
    for (ringIdx in 0..1) {
        val lift = u * (0.14f + ringIdx * 0.52f + 0.08f * sin(worldTime * 3f + ringIdx * 2f))
        val rr = (1.30f - ringIdx * 0.24f) * u
        withTransform({
            scale(1f, Z_SCALE, Offset(px, py - lift))
            rotate(worldTime * (if (ringIdx == 0) 130f else -105f), Offset(px, py - lift))
        }) {
            drawArc(
                color = c.copy(alpha = if (ringIdx == 0) 0.90f else 0.65f),
                startAngle = 0f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(px - rr, (py - lift) - rr),
                size = Size(rr * 2f, rr * 2f),
                style = Stroke((3.2f - ringIdx * 0.8f) * ps, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.72f),
                startAngle = 180f,
                sweepAngle = 135f,
                useCenter = false,
                topLeft = Offset(px - rr, (py - lift) - rr),
                size = Size(rr * 2f, rr * 2f),
                style = Stroke((2.6f - ringIdx * 0.7f) * ps, cap = StrokeCap.Round),
            )
        }
    }
}

internal fun DrawScope.drawShrine25D(sh: Shrine, cx: Float, cy: Float, u: Float, ps: Float, worldTime: Float) {
    val bob = sin(worldTime * 3.2f) * u * 0.12f
    val crystal = if (sh.done) Color(0xFF4ADE80) else Color(0xFF38BDF8)
    val crystalHi = if (sh.done) Color(0xFFDCFCE7) else Color(0xFFE0F2FE)
    val crystalDark = crystal.mulShade(0.62f)
    val sideX = u * 0.20f
    val sideY = u * 0.13f

    // Cast SE shadow on ground
    drawBoxCastShadow(cx - u * 0.74f, cy - u * 0.22f, u * 1.48f, u * 0.44f, u * 1.35f, alpha = 0.28f)

    // Lower 3D stepped base slab
    val bw = u * 1.48f
    val bh = u * 0.28f
    drawRect(Color(0xFF1E293B), Offset(cx - bw * 0.5f, cy - bh), Size(bw, bh))
    drawPath(
        Path().apply {
            moveTo(cx + bw * 0.5f, cy - bh)
            lineTo(cx + bw * 0.5f + sideX, cy - bh - sideY)
            lineTo(cx + bw * 0.5f + sideX, cy - sideY)
            lineTo(cx + bw * 0.5f, cy)
            close()
        },
        Color(0xFF0F172A),
    )
    drawRect(Color(0xFF475569), Offset(cx - bw * 0.5f, cy - bh - u * 0.16f), Size(bw, u * 0.16f))
    drawRect(SoftInk, Offset(cx - bw * 0.5f, cy - bh - u * 0.16f), Size(bw, bh + u * 0.16f), style = Stroke(1.4f * ps))

    // Upper 3D stone column with rune glow
    val pw = u * 0.96f
    val ph = u * 0.82f
    val pyTop = cy - bh - u * 0.12f - ph
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF52637A), Color(0xFF28344B)), startY = pyTop, endY = pyTop + ph),
        topLeft = Offset(cx - pw * 0.5f, pyTop),
        size = Size(pw, ph),
    )
    val colRight = Path().apply {
        moveTo(cx + pw * 0.5f, pyTop)
        lineTo(cx + pw * 0.5f + sideX * 0.8f, pyTop - sideY * 0.8f)
        lineTo(cx + pw * 0.5f + sideX * 0.8f, pyTop + ph - sideY * 0.8f)
        lineTo(cx + pw * 0.5f, pyTop + ph)
        close()
    }
    drawPath(colRight, Color(0xFF1A2438))
    drawRect(Color(0xFF7B8FA8), Offset(cx - u * 0.62f, pyTop - u * 0.22f), Size(u * 1.24f, u * 0.24f))
    drawRect(crystal.copy(alpha = 0.72f), Offset(cx - u * 0.22f, pyTop + ph * 0.34f), Size(u * 0.44f, u * 0.16f))
    drawRect(SoftInk, Offset(cx - pw * 0.5f, pyTop), Size(pw, ph), style = Stroke(1.5f * ps))
    drawPath(colRight, SoftInk, style = Stroke(1.4f * ps, join = StrokeJoin.Round))
    drawRect(SoftInk, Offset(cx - u * 0.62f, pyTop - u * 0.22f), Size(u * 1.24f, u * 0.24f), style = Stroke(1.5f * ps))

    val cryY = pyTop - u * 1.05f + bob

    // Soft halo behind floating crystal
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(crystal.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(cx, cryY),
            radius = u * 1.08f,
        ),
        radius = u * 1.08f,
        center = Offset(cx, cryY),
    )

    // Back orbiting rune stones
    for (k in 0..1) {
        val oa = worldTime * 1.8f + k * PI.toFloat()
        if (sin(oa) >= 0f) continue
        val rx = cx + cos(oa) * u * 0.86f
        val ry = cryY + sin(oa) * u * 0.24f
        drawCircle(crystalDark, radius = u * 0.14f, center = Offset(rx, ry))
        drawCircle(SoftInk, radius = u * 0.14f, center = Offset(rx, ry), style = Stroke(1.1f * ps))
    }

    // Rotating 3D octahedron crystal (4 visible facets shifting specular shade smoothly!)
    val rot = worldTime * 1.4f
    val ridgeX = sin(rot) * u * 0.40f
    val topPt = Offset(cx, cryY - u * 0.72f)
    val botPt = Offset(cx, cryY + u * 0.72f)
    val leftPt = Offset(cx - u * 0.44f, cryY)
    val rightPt = Offset(cx + u * 0.44f, cryY)
    val midPt = Offset(cx + ridgeX, cryY + u * 0.08f)

    drawPath(Path().apply { moveTo(topPt.x, topPt.y); lineTo(midPt.x, midPt.y); lineTo(leftPt.x, leftPt.y); close() }, crystalHi)
    drawPath(Path().apply { moveTo(topPt.x, topPt.y); lineTo(rightPt.x, rightPt.y); lineTo(midPt.x, midPt.y); close() }, crystal)
    drawPath(Path().apply { moveTo(botPt.x, botPt.y); lineTo(leftPt.x, leftPt.y); lineTo(midPt.x, midPt.y); close() }, crystal)
    drawPath(Path().apply { moveTo(botPt.x, botPt.y); lineTo(midPt.x, midPt.y); lineTo(rightPt.x, rightPt.y); close() }, crystalDark)
    val outer = Path().apply {
        moveTo(topPt.x, topPt.y); lineTo(rightPt.x, rightPt.y); lineTo(botPt.x, botPt.y); lineTo(leftPt.x, leftPt.y); close()
    }
    drawPath(outer, SoftInk, style = Stroke(1.5f * ps, join = StrokeJoin.Round))

    // Front orbiting rune stones
    for (k in 0..1) {
        val oa = worldTime * 1.8f + k * PI.toFloat()
        if (sin(oa) < 0f) continue
        val rx = cx + cos(oa) * u * 0.86f
        val ry = cryY + sin(oa) * u * 0.24f
        drawCircle(crystalHi, radius = u * 0.15f, center = Offset(rx, ry))
        drawCircle(SoftInk, radius = u * 0.15f, center = Offset(rx, ry), style = Stroke(1.2f * ps))
    }
}

internal fun DrawScope.drawGem25D(g: Gem, px: Float, py: Float, u: Float, ps: Float, worldTime: Float) {
    val bobFrac = 0.5f + 0.5f * sin(worldTime * 4.5f + g.bobPhase)
    val lift = u * (0.24f + bobFrac * 0.16f)
    val gy = py - lift
    val shadowScale = (1.05f - bobFrac * 0.25f)

    // Height-reactive ground contact shadow
    drawOval(
        Color(0xFF060A1B).copy(alpha = 0.26f * shadowScale),
        Offset(px - u * 0.22f * shadowScale, py + u * 0.04f),
        Size(u * 0.44f * shadowScale, u * 0.16f * shadowScale),
    )
    if (g.kind == GemKind.XP) {
        // Rotating 3D emerald octahedron crystal
        val spin = worldTime * 2.6f + g.bobPhase
        val ridgeX = sin(spin) * u * 0.22f
        val hw = u * 0.24f
        val hh = u * 0.34f
        drawCircle(Color(0xFF4ADE80).copy(alpha = 0.18f), radius = u * 0.42f, center = Offset(px, gy))
        val topPt = Offset(px, gy - hh)
        val botPt = Offset(px, gy + hh)
        val leftPt = Offset(px - hw, gy)
        val rightPt = Offset(px + hw, gy)
        val midPt = Offset(px + ridgeX, gy + hh * 0.10f)
        drawPath(Path().apply { moveTo(topPt.x, topPt.y); lineTo(midPt.x, midPt.y); lineTo(leftPt.x, leftPt.y); close() }, Color(0xFFBBF7D0))
        drawPath(Path().apply { moveTo(topPt.x, topPt.y); lineTo(rightPt.x, rightPt.y); lineTo(midPt.x, midPt.y); close() }, Color(0xFF4ADE80))
        drawPath(Path().apply { moveTo(botPt.x, botPt.y); lineTo(leftPt.x, leftPt.y); lineTo(midPt.x, midPt.y); close() }, Color(0xFF22C55E))
        drawPath(Path().apply { moveTo(botPt.x, botPt.y); lineTo(midPt.x, midPt.y); lineTo(rightPt.x, rightPt.y); close() }, Color(0xFF15803D))
        val outline = Path().apply {
            moveTo(topPt.x, topPt.y); lineTo(rightPt.x, rightPt.y); lineTo(botPt.x, botPt.y); lineTo(leftPt.x, leftPt.y); close()
        }
        drawPath(outline, SoftInk, style = Stroke(1.2f * ps, join = StrokeJoin.Round))
    } else {
        // Spinning 3D thick gold coin with extruded metallic rim edge
        val spin = worldTime * 3.4f + g.bobPhase
        val faceW = (abs(cos(spin)) * 0.72f + 0.28f) * u * 0.50f
        val coinH = u * 0.50f
        val rimShift = (if (sin(spin) >= 0f) 1f else -1f) * u * 0.08f
        drawCircle(Color(0xFFFBBF24).copy(alpha = 0.18f), radius = u * 0.40f, center = Offset(px, gy))
        // Extruded shaded rim side
        drawOval(Color(0xFFB45309), Offset(px - faceW * 0.5f + rimShift, gy - coinH * 0.5f), Size(faceW, coinH))
        drawOval(SoftInk, Offset(px - faceW * 0.5f + rimShift, gy - coinH * 0.5f), Size(faceW, coinH), style = Stroke(1.1f * ps))
        // Front face with top-left specular gleam
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706)),
                center = Offset(px - faceW * 0.16f, gy - coinH * 0.16f),
                radius = coinH * 0.72f,
            ),
            topLeft = Offset(px - faceW * 0.5f, gy - coinH * 0.5f),
            size = Size(faceW, coinH),
        )
        drawOval(SoftInk, Offset(px - faceW * 0.5f, gy - coinH * 0.5f), Size(faceW, coinH), style = Stroke(1.2f * ps))
    }
}

internal fun DrawScope.drawPickup25D(pk: WorldPickup, px: Float, py: Float, u: Float, ps: Float, worldTime: Float) {
    val bobFrac = 0.5f + 0.5f * sin(worldTime * 3.8f + pk.bobPhase)
    val lift = u * (0.36f + bobFrac * 0.22f)
    val shadowScale = 1.05f - bobFrac * 0.26f
    drawOval(
        Color(0xFF060A1B).copy(alpha = 0.28f * shadowScale),
        Offset(px - u * 0.40f * shadowScale, py + u * 0.05f),
        Size(u * 0.80f * shadowScale, u * 0.28f * shadowScale),
    )
    val gy = py - lift
    when (pk.kind) {
        PickupKind.HEAL -> {
            val depth = u * 0.08f
            drawCircle(Color(0xFF4ADE80).copy(alpha = 0.22f), radius = u * 0.62f, center = Offset(px, gy))
            // Extruded 3D dark-emerald backing
            drawRoundRect(Color(0xFF15803D), Offset(px - u * 0.36f + depth, gy - u * 0.14f + depth), Size(u * 0.72f, u * 0.28f), CornerRadius(u * 0.08f))
            drawRoundRect(Color(0xFF15803D), Offset(px - u * 0.14f + depth, gy - u * 0.36f + depth), Size(u * 0.28f, u * 0.72f), CornerRadius(u * 0.08f))
            // Lit front face
            drawRoundRect(Color(0xFF4ADE80), Offset(px - u * 0.36f, gy - u * 0.14f), Size(u * 0.72f, u * 0.28f), CornerRadius(u * 0.08f))
            drawRoundRect(Color(0xFF4ADE80), Offset(px - u * 0.14f, gy - u * 0.36f), Size(u * 0.28f, u * 0.72f), CornerRadius(u * 0.08f))
            drawRoundRect(Color(0xFFDCFCE7).copy(alpha = 0.72f), Offset(px - u * 0.07f, gy - u * 0.27f), Size(u * 0.14f, u * 0.54f), CornerRadius(u * 0.05f))
        }
        PickupKind.MAGNET -> {
            val depth = u * 0.08f
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.22f), radius = u * 0.62f, center = Offset(px, gy))
            drawArc(Color(0xFF0369A1), 180f, 180f, false, Offset(px - u * 0.32f + depth, gy - u * 0.30f + depth), Size(u * 0.64f, u * 0.60f), style = Stroke(u * 0.17f, cap = StrokeCap.Round))
            drawArc(Color(0xFF38BDF8), 180f, 180f, false, Offset(px - u * 0.32f, gy - u * 0.30f), Size(u * 0.64f, u * 0.60f), style = Stroke(u * 0.17f, cap = StrokeCap.Round))
            drawCircle(Color(0xFFF87171), radius = u * 0.10f, center = Offset(px - u * 0.32f, gy + u * 0.02f))
            drawCircle(Color(0xFFE0F2FE), radius = u * 0.10f, center = Offset(px + u * 0.32f, gy + u * 0.02f))
        }
        PickupKind.FRENZY -> {
            drawCircle(Color(0xFFF59E0B).copy(alpha = 0.24f), radius = u * 0.62f, center = Offset(px, gy))
            val bolt = Path().apply {
                moveTo(px + u * 0.08f, gy - u * 0.42f)
                lineTo(px - u * 0.26f, gy + u * 0.04f)
                lineTo(px - u * 0.02f, gy + u * 0.04f)
                lineTo(px - u * 0.12f, gy + u * 0.42f)
                lineTo(px + u * 0.26f, gy - u * 0.04f)
                lineTo(px + u * 0.02f, gy - u * 0.04f)
                close()
            }
            withTransform({ translate(u * 0.06f, u * 0.06f) }) {
                drawPath(bolt, Color(0xFFB45309))
            }
            drawPath(bolt, Color(0xFFFDE047))
            drawPath(bolt, SoftInk, style = Stroke(1.3f * ps, join = StrokeJoin.Round))
        }
        PickupKind.FREEZE -> {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.24f), radius = u * 0.62f, center = Offset(px, gy))
            val spin = worldTime * 2.1f + pk.bobPhase
            val ridge = sin(spin) * u * 0.26f
            val top = Offset(px, gy - u * 0.44f); val bot = Offset(px, gy + u * 0.44f)
            val lft = Offset(px - u * 0.32f, gy); val rgt = Offset(px + u * 0.32f, gy)
            val mid = Offset(px + ridge, gy + u * 0.05f)
            drawPath(Path().apply { moveTo(top.x, top.y); lineTo(mid.x, mid.y); lineTo(lft.x, lft.y); close() }, Color(0xFFE0F2FE))
            drawPath(Path().apply { moveTo(top.x, top.y); lineTo(rgt.x, rgt.y); lineTo(mid.x, mid.y); close() }, Color(0xFF7DD3FC))
            drawPath(Path().apply { moveTo(bot.x, bot.y); lineTo(lft.x, lft.y); lineTo(mid.x, mid.y); close() }, Color(0xFF38BDF8))
            drawPath(Path().apply { moveTo(bot.x, bot.y); lineTo(mid.x, mid.y); lineTo(rgt.x, rgt.y); close() }, Color(0xFF0284C7))
            val out = Path().apply { moveTo(top.x, top.y); lineTo(rgt.x, rgt.y); lineTo(bot.x, bot.y); lineTo(lft.x, lft.y); close() }
            drawPath(out, Color.White.copy(alpha = 0.85f), style = Stroke(1.3f * ps, join = StrokeJoin.Round))
        }
        PickupKind.GIANT -> {
            drawCircle(Color(0xFFC084FC).copy(alpha = 0.24f), radius = u * 0.64f, center = Offset(px, gy))
            // 3D sphere-shaded orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF5D0FE), Color(0xFFC084FC), Color(0xFF6B21A8)),
                    center = Offset(px - u * 0.11f, gy - u * 0.11f),
                    radius = u * 0.48f,
                ),
                radius = u * 0.37f,
                center = Offset(px, gy),
            )
            drawCircle(Color(0xFFFEF08A), radius = u * 0.14f, center = Offset(px - u * 0.09f, gy - u * 0.10f))
            drawCircle(SoftInk, radius = u * 0.37f, center = Offset(px, gy), style = Stroke(1.4f * ps))
        }
        PickupKind.RELIC -> {
            val haloR = u * 1.02f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.44f), Color(0xFFF59E0B).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(px, gy),
                    radius = haloR,
                ),
                radius = haloR,
                center = Offset(px, gy),
            )
            // Back half of tilted 3D golden halo ring
            withTransform({
                scale(1f, 0.38f, Offset(px, gy))
                rotate(worldTime * 60f, Offset(px, gy))
            }) {
                drawArc(Color(0xFFFBBF24).copy(alpha = 0.65f), 180f, 180f, false, Offset(px - u * 0.72f, gy - u * 0.72f), Size(u * 1.44f, u * 1.44f), style = Stroke(2.4f * ps, cap = StrokeCap.Round))
            }
            // Rotating 3D double-pyramid relic gem
            val spin = worldTime * 2.0f + pk.bobPhase
            val ridge = sin(spin) * u * 0.32f
            val top = Offset(px, gy - u * 0.56f); val bot = Offset(px, gy + u * 0.56f)
            val lft = Offset(px - u * 0.42f, gy); val rgt = Offset(px + u * 0.42f, gy)
            val mid = Offset(px + ridge, gy + u * 0.06f)
            drawPath(Path().apply { moveTo(top.x, top.y); lineTo(mid.x, mid.y); lineTo(lft.x, lft.y); close() }, Color(0xFFFEF9C3))
            drawPath(Path().apply { moveTo(top.x, top.y); lineTo(rgt.x, rgt.y); lineTo(mid.x, mid.y); close() }, Color(0xFFFDE047))
            drawPath(Path().apply { moveTo(bot.x, bot.y); lineTo(lft.x, lft.y); lineTo(mid.x, mid.y); close() }, Color(0xFFF59E0B))
            drawPath(Path().apply { moveTo(bot.x, bot.y); lineTo(mid.x, mid.y); lineTo(rgt.x, rgt.y); close() }, Color(0xFFB45309))
            val outer = Path().apply { moveTo(top.x, top.y); lineTo(rgt.x, rgt.y); lineTo(bot.x, bot.y); lineTo(lft.x, lft.y); close() }
            drawPath(outer, SoftInk, style = Stroke(1.6f * ps, join = StrokeJoin.Round))
            // Front half of tilted 3D golden halo ring
            withTransform({
                scale(1f, 0.38f, Offset(px, gy))
                rotate(worldTime * 60f, Offset(px, gy))
            }) {
                drawArc(Color(0xFFFEF08A).copy(alpha = 0.90f), 0f, 180f, false, Offset(px - u * 0.72f, gy - u * 0.72f), Size(u * 1.44f, u * 1.44f), style = Stroke(2.6f * ps, cap = StrokeCap.Round))
            }
            drawCircle(Color.White, radius = u * 0.085f, center = Offset(px - u * 0.10f, gy - u * 0.16f))
        }
    }
}

internal fun DrawScope.drawProjectile25D(p: Projectile, px: Float, py: Float, u: Float, ps: Float, worldTime: Float = 0f) {
    drawOval(
        Color(0xFF060A1B).copy(alpha = 0.24f),
        Offset(px - u * 0.18f, py + u * 0.04f),
        Size(u * 0.36f, u * 0.14f),
    )
    val gy = py - u * 0.44f
    val c = Color(p.colorHex)
    val sp = hypot(p.vx, p.vz).coerceAtLeast(0.01f)
    val trailLen = u * 0.92f
    val tx = px - (p.vx / sp) * trailLen
    val ty = gy - (p.vz / sp) * trailLen * Z_SCALE

    when {
        p.isBoomerang -> {
            drawCircle(c.copy(alpha = 0.18f), radius = u * 0.56f, center = Offset(px, gy))
            withTransform({ rotate(p.spin * 180f / PI.toFloat(), Offset(px, gy)) }) {
                val bPath = Path().apply {
                    moveTo(px - u * 0.44f, gy + u * 0.20f)
                    quadraticTo(px, gy - u * 0.50f, px + u * 0.46f, gy + u * 0.20f)
                    quadraticTo(px, gy - u * 0.12f, px - u * 0.44f, gy + u * 0.20f)
                    close()
                }
                withTransform({ translate(0f, u * 0.08f) }) {
                    drawPath(bPath, c.mulShade(0.55f))
                }
                drawPath(bPath, c)
                drawPath(bPath, SoftInk, style = Stroke(1.4f * ps, join = StrokeJoin.Round))
            }
        }
        p.isFireball -> {
            val flameFlicker = sin(worldTime * 22f + p.distTraveled * 2.1f)
            drawLine(
                brush = Brush.linearGradient(listOf(Color.Transparent, c.copy(alpha = 0.48f)), Offset(tx, ty), Offset(px, gy)),
                start = Offset(tx, ty),
                end = Offset(px, gy),
                strokeWidth = u * 0.36f,
                cap = StrokeCap.Round,
            )
            drawCircle(c.copy(alpha = 0.32f), radius = u * 0.60f, center = Offset(px, gy))
            val flame = Path().apply {
                moveTo(tx + (px - tx) * 0.10f, ty + (gy - ty) * 0.10f)
                cubicTo(tx - u * 0.24f, ty - u * (0.16f + flameFlicker * 0.05f), px - u * 0.62f, gy - u * 0.52f, px - u * 0.10f, gy - u * 0.34f)
                cubicTo(px - u * 0.06f, gy - u * 0.62f, px + u * 0.24f, gy - u * 0.56f, px + u * 0.27f, gy - u * 0.20f)
                close()
            }
            drawPath(flame, Brush.linearGradient(listOf(Color(0xFFFF3B1D).copy(alpha = 0.08f), Color(0xFFFF7A1A).copy(alpha = 0.76f), Color(0xFFFFF1A8)), Offset(tx, ty), Offset(px, gy)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047), c, c.mulShade(0.62f)),
                    center = Offset(px - u * 0.10f, gy - u * 0.10f),
                    radius = u * 0.48f,
                ),
                radius = u * 0.36f,
                center = Offset(px, gy),
            )
        }
        p.visual == ProjectileVisual.FROST -> {
            val spin = worldTime * (150f + (p.distTraveled % 2f) * 24f) + p.distTraveled * 42f
            drawLine(Brush.linearGradient(listOf(Color.Transparent, c.copy(alpha = 0.36f), Color.White.copy(alpha = 0.16f)), Offset(tx, ty), Offset(px, gy)), Offset(tx, ty), Offset(px, gy), u * 0.32f, StrokeCap.Round)
            drawCircle(Color(0xFF7DD3FC).copy(alpha = 0.28f), radius = u * 0.54f, center = Offset(px, gy))
            withTransform({ rotate(spin, Offset(px, gy)) }) {
                val crystal = Path().apply {
                    moveTo(px, gy - u * 0.48f)
                    lineTo(px + u * 0.29f, gy - u * 0.14f)
                    lineTo(px + u * 0.22f, gy + u * 0.30f)
                    lineTo(px, gy + u * 0.44f)
                    lineTo(px - u * 0.22f, gy + u * 0.30f)
                    lineTo(px - u * 0.29f, gy - u * 0.14f)
                    close()
                }
                drawPath(crystal, Brush.linearGradient(listOf(Color.White, c, c.mulShade(0.58f)), Offset(px - u * 0.22f, gy - u * 0.38f), Offset(px + u * 0.22f, gy + u * 0.32f)))
                drawPath(crystal, Color(0xFFDBF7FF), style = Stroke(1.8f * ps, join = StrokeJoin.Round))
                drawLine(Color.White.copy(alpha = 0.90f), Offset(px, gy - u * 0.30f), Offset(px, gy + u * 0.23f), 1.2f * ps, StrokeCap.Round)
                for (side in listOf(-1f, 1f)) {
                    drawLine(Color.White.copy(alpha = 0.86f), Offset(px, gy - u * 0.02f), Offset(px + side * u * 0.14f, gy - u * 0.17f), 1.1f * ps, StrokeCap.Round)
                }
            }
            for (i in 0..2) {
                val a = worldTime * 5f + i * (2f * PI.toFloat() / 3f) + p.distTraveled
                val ox = px + cos(a) * u * 0.48f
                val oy = gy + sin(a) * u * 0.31f
                drawCircle(Color.White.copy(alpha = 0.70f), u * 0.045f, Offset(ox, oy))
            }
            drawCircle(Color.White, radius = u * 0.11f, center = Offset(px - u * 0.07f, gy - u * 0.10f))
        }
        p.visual == ProjectileVisual.VENOM -> {
            drawLine(Brush.linearGradient(listOf(Color.Transparent, c.copy(alpha = 0.40f)), Offset(tx, ty), Offset(px, gy)), Offset(tx, ty), Offset(px, gy), u * 0.34f, StrokeCap.Round)
            drawCircle(c.copy(alpha = 0.22f), radius = u * 0.58f, center = Offset(px, gy))
            val drop = Path().apply {
                moveTo(px, gy - u * 0.39f)
                cubicTo(px + u * 0.34f, gy - u * 0.10f, px + u * 0.30f, gy + u * 0.34f, px, gy + u * 0.38f)
                cubicTo(px - u * 0.30f, gy + u * 0.34f, px - u * 0.34f, gy - u * 0.10f, px, gy - u * 0.39f)
                close()
            }
            drawPath(drop, Brush.radialGradient(listOf(Color(0xFFE7FFC1), c, c.mulShade(0.46f)), Offset(px - u * 0.10f, gy - u * 0.16f), u * 0.53f))
            drawPath(drop, Color(0xFFD9FF9C), style = Stroke(1.6f * ps))
            drawCircle(Color.White.copy(alpha = 0.86f), u * 0.075f, Offset(px - u * 0.11f, gy - u * 0.14f))
            for (i in 0..1) {
                val a = worldTime * 6f + p.distTraveled * 2f + i * PI.toFloat()
                drawCircle(c.copy(alpha = 0.52f), u * 0.065f, Offset(px + cos(a) * u * 0.43f, gy + sin(a) * u * 0.26f))
            }
        }
        p.visual == ProjectileVisual.LIGHTNING -> {
            drawLine(Brush.linearGradient(listOf(Color.Transparent, c.copy(alpha = 0.45f), Color.White.copy(alpha = 0.20f)), Offset(tx, ty), Offset(px, gy)), Offset(tx, ty), Offset(px, gy), u * 0.27f, StrokeCap.Round)
            drawCircle(c.copy(alpha = 0.26f), radius = u * 0.56f, center = Offset(px, gy))
            for (side in listOf(-1f, 1f)) {
                val bolt = Path().apply {
                    moveTo(px - side * u * 0.12f, gy + side * u * 0.04f)
                    lineTo(px + side * u * 0.12f, gy - u * 0.16f)
                    lineTo(px + side * u * 0.02f, gy - u * 0.11f)
                    lineTo(px + side * u * 0.20f, gy - u * 0.38f)
                }
                drawPath(bolt, Color.White.copy(alpha = 0.76f), style = Stroke(1.6f * ps, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawCircle(Brush.radialGradient(listOf(Color.White, c, c.mulShade(0.64f)), Offset(px - u * 0.08f, gy - u * 0.09f), u * 0.43f), radius = u * 0.31f, center = Offset(px, gy))
            drawOval(c.copy(alpha = 0.82f), Offset(px - u * 0.43f, gy - u * 0.18f), Size(u * 0.86f, u * 0.36f), style = Stroke(1.4f * ps))
        }
        p.visual == ProjectileVisual.ARCANE -> {
            drawLine(Brush.linearGradient(listOf(Color.Transparent, c.copy(alpha = 0.34f)), Offset(tx, ty), Offset(px, gy)), Offset(tx, ty), Offset(px, gy), u * 0.25f, StrokeCap.Round)
            drawCircle(c.copy(alpha = 0.24f), radius = u * 0.58f, center = Offset(px, gy))
            withTransform({ rotate(worldTime * 130f + p.distTraveled * 36f, Offset(px, gy)) }) {
                drawOval(c.copy(alpha = 0.85f), Offset(px - u * 0.40f, gy - u * 0.22f), Size(u * 0.80f, u * 0.44f), style = Stroke(1.7f * ps))
                for (side in listOf(-1f, 1f)) {
                    val shard = Path().apply {
                        moveTo(px + side * u * 0.45f, gy)
                        lineTo(px + side * u * 0.32f, gy - u * 0.10f)
                        lineTo(px + side * u * 0.20f, gy)
                        lineTo(px + side * u * 0.32f, gy + u * 0.10f)
                        close()
                    }
                    drawPath(shard, Color.White.copy(alpha = 0.78f))
                }
            }
            drawCircle(Brush.radialGradient(listOf(Color.White, c, c.mulShade(0.52f)), Offset(px - u * 0.08f, gy - u * 0.08f), u * 0.46f), radius = u * 0.30f, center = Offset(px, gy))
        }
        p.isEnemy -> {
            drawLine(
                brush = Brush.linearGradient(listOf(Color.Transparent, c.copy(alpha = 0.50f)), Offset(tx, ty), Offset(px, gy)),
                start = Offset(tx, ty),
                end = Offset(px, gy),
                strokeWidth = u * 0.22f,
                cap = StrokeCap.Round,
            )
            drawCircle(c.copy(alpha = 0.24f), radius = u * 0.44f, center = Offset(px, gy))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, c, c.mulShade(0.58f)),
                    center = Offset(px - u * 0.08f, gy - u * 0.08f),
                    radius = u * 0.36f,
                ),
                radius = u * 0.27f,
                center = Offset(px, gy),
            )
        }
        else -> {
            drawLine(
                brush = Brush.linearGradient(listOf(Color.Transparent, c.copy(alpha = 0.42f)), Offset(tx, ty), Offset(px, gy)),
                start = Offset(tx, ty),
                end = Offset(px, gy),
                strokeWidth = u * 0.18f,
                cap = StrokeCap.Round,
            )
            drawCircle(c.copy(alpha = 0.20f), radius = u * 0.38f, center = Offset(px, gy))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, c, c.mulShade(0.60f)),
                    center = Offset(px - u * 0.07f, gy - u * 0.07f),
                    radius = u * 0.30f,
                ),
                radius = u * 0.22f,
                center = Offset(px, gy),
            )
        }
    }
}

internal fun DrawScope.drawBiomeLandmarks25D(
    b: BiomePad,
    cx: Float,
    cy: Float,
    u: Float,
    uz: Float,
    ps: Float,
    worldTime: Float,
) {
    val border = Color(b.borderHex).blendToward(Color(0xFFE2E8F0), 0.14f)
    val ls = (b.w.coerceAtMost(b.d) / 52f).coerceIn(0.65f, 1.15f)
    val su = u * ls
    val suz = uz * ls

    when (b.name) {
        "Lava Foundry" -> {
            val pulse = 0.94f + sin(worldTime * 3.0f) * 0.06f
            // Sunken dark basalt basin rim giving concave 3D depth
            drawOval(Color(0xFF1F0C0C).copy(alpha = 0.72f), Offset(cx - 9.8f * su, cy - 7.1f * suz), Size(19.6f * su, 14.2f * suz))
            drawOval(Color(0xFFFB923C).copy(alpha = 0.36f), Offset(cx - 9f * su, cy - 6.3f * suz), Size(18f * su * pulse, 12.6f * suz * pulse))
            drawOval(Color(0xFFFDE047).copy(alpha = 0.28f), Offset(cx - 4.8f * su, cy - 3.2f * suz), Size(9.6f * su, 6.4f * suz))
            drawArc(Color(0xFF7C2D12).copy(alpha = 0.55f), 190f, 160f, false, Offset(cx - 9.4f * su, cy - 6.8f * suz), Size(18.8f * su, 13.6f * suz), style = Stroke(2.2f * ps))
            for (k in 0 until 6) {
                val a = k * (PI.toFloat() / 3f) + 0.3f
                drawLine(
                    Color(0xFFFB923C).copy(alpha = 0.26f),
                    Offset(cx + cos(a) * 5.2f * su, cy + sin(a) * 5.2f * suz),
                    Offset(cx + cos(a) * 15.5f * su, cy + sin(a) * 15.5f * suz),
                    strokeWidth = 2.0f * ps,
                    cap = StrokeCap.Round,
                )
            }
        }
        "Frost Garden" -> {
            // Raised beveled ice dais
            drawOval(Color(0xFF0A1D33).copy(alpha = 0.45f), Offset(cx - 9.8f * su, cy - 6.6f * suz + 3f * ps), Size(19.6f * su, 14.2f * suz))
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE0F2FE).copy(alpha = 0.32f), Color(0xFF38BDF8).copy(alpha = 0.22f)),
                    center = Offset(cx - 2f * su, cy - 1.5f * suz),
                    radius = 12f * su,
                ),
                topLeft = Offset(cx - 9.5f * su, cy - 7f * suz),
                size = Size(19f * su, 14f * suz),
            )
            drawOval(Color(0xFFBAE6FD).copy(alpha = 0.34f), Offset(cx - 9.5f * su, cy - 7f * suz), Size(19f * su, 14f * suz), style = Stroke(1.8f * ps))
            for (k in 0 until 6) {
                val a = k * (PI.toFloat() / 3f)
                drawLine(
                    Color(0xFFBAE6FD).copy(alpha = 0.28f),
                    Offset(cx, cy),
                    Offset(cx + cos(a) * 15f * su, cy + sin(a) * 15f * suz),
                    strokeWidth = 1.8f * ps,
                    cap = StrokeCap.Round,
                )
            }
        }
        "Neon Arcade" -> {
            drawRect(Color(0xFFC084FC).copy(alpha = 0.22f), Offset(cx - 10.5f * su, cy - 10.5f * suz), Size(21f * su, 21f * suz), style = Stroke(2.0f * ps))
            drawRect(Color(0xFF2CE8F5).copy(alpha = 0.22f), Offset(cx - 5.8f * su, cy - 5.8f * suz), Size(11.6f * su, 11.6f * suz), style = Stroke(1.8f * ps))
            drawLine(Color(0xFFC084FC).copy(alpha = 0.16f), Offset(cx - 14f * su, cy - 14f * suz), Offset(cx + 14f * su, cy + 14f * suz), 1.4f * ps)
            drawLine(Color(0xFF2CE8F5).copy(alpha = 0.16f), Offset(cx + 14f * su, cy - 14f * suz), Offset(cx - 14f * su, cy + 14f * suz), 1.4f * ps)
        }
        "Mossy Ruins" -> {
            drawOval(Color(0xFF0A1F17).copy(alpha = 0.35f), Offset(cx - 11.4f * su, cy - 11.0f * suz + 2.5f * ps), Size(22.8f * su, 22.8f * suz))
            drawOval(Color(0xFF4ADE80).copy(alpha = 0.18f), Offset(cx - 11f * su, cy - 11f * suz), Size(22f * su, 22f * suz), style = Stroke(2.4f * ps))
            drawOval(Color(0xFF4ADE80).copy(alpha = 0.14f), Offset(cx - 6f * su, cy - 6f * suz), Size(12f * su, 12f * suz))
            for (k in 0 until 4) {
                val a = k * (PI.toFloat() / 2f) + 0.78f
                val sxp = cx + cos(a) * 13f * su
                val syp = cy + sin(a) * 13f * suz
                drawOval(Color(0xFF06150E).copy(alpha = 0.4f), Offset(sxp - 1.5f * su, syp - 0.8f * suz + 2f * ps), Size(3f * su, 2f * suz))
                drawCircle(Color(0xFF4ADE80).copy(alpha = 0.32f), radius = 1.4f * su, center = Offset(sxp, syp))
            }
        }
        "Desert Oasis" -> {
            // Sunken turquoise water pool with shadowed inner stone rim
            drawOval(Color(0xFF2E2212).copy(alpha = 0.65f), Offset(cx - 8.8f * su, cy - 6.5f * suz), Size(17.6f * su, 13f * suz))
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.46f), Color(0xFF0284C7).copy(alpha = 0.42f)),
                    center = Offset(cx, cy + 0.5f * suz),
                    radius = 9f * su,
                ),
                topLeft = Offset(cx - 8f * su, cy - 5.6f * suz),
                size = Size(16f * su, 11.2f * suz),
            )
            drawArc(Color(0xFF0C4A6E).copy(alpha = 0.55f), 185f, 170f, false, Offset(cx - 8.2f * su, cy - 5.8f * suz), Size(16.4f * su, 11.6f * suz), style = Stroke(2.0f * ps))
            drawOval(Color(0xFFFAC740).copy(alpha = 0.20f), Offset(cx - 13.5f * su, cy - 10.5f * suz), Size(27f * su, 21f * suz), style = Stroke(1.8f * ps))
        }
        "Crystal Cavern" -> {
            drawOval(Color(0xFFE879F9).copy(alpha = 0.18f), Offset(cx - 9f * su, cy - 9f * suz), Size(18f * su, 18f * suz))
            for (k in 0 until 4) {
                val a = k * (PI.toFloat() / 2f)
                val sxp = cx + cos(a) * 13f * su
                val syp = cy + sin(a) * 13f * suz
                val bob = sin(worldTime * 2.2f + k) * su * 0.24f
                drawOval(Color(0xFF09071A).copy(alpha = 0.36f), Offset(sxp - 1.1f * su, syp + 0.4f * suz), Size(2.2f * su, 0.9f * suz))
                drawPath(Path().apply { moveTo(sxp, syp - 2.6f * su + bob); lineTo(sxp, syp + 1.2f * su + bob); lineTo(sxp - 1.2f * su, syp - 0.7f * su + bob); close() }, Color(0xFFF5D0FE).copy(alpha = 0.42f))
                drawPath(Path().apply { moveTo(sxp, syp - 2.6f * su + bob); lineTo(sxp + 1.2f * su, syp - 0.7f * su + bob); lineTo(sxp, syp + 1.2f * su + bob); close() }, Color(0xFFE879F9).copy(alpha = 0.36f))
            }
        }
        "North Citadel" -> {
            drawOval(WarmBrass.copy(alpha = 0.22f), Offset(cx - 11f * su, cy - 11f * suz), Size(22f * su, 22f * suz), style = Stroke(2.4f * ps))
            drawOval(WarmBrass.copy(alpha = 0.12f), Offset(cx - 6f * su, cy - 6f * suz), Size(12f * su, 12f * suz))
            drawLine(WarmBrass.copy(alpha = 0.18f), Offset(cx - 14.5f * su, cy), Offset(cx + 14.5f * su, cy), 1.6f * ps)
            drawLine(WarmBrass.copy(alpha = 0.18f), Offset(cx, cy - 14.5f * suz), Offset(cx, cy + 14.5f * suz), 1.6f * ps)
        }
        "Void Rift" -> {
            val rot = worldTime * 0.65f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF04020B).copy(alpha = 0.78f), Color(0xFF3B0764).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = 11f * su,
                ),
                topLeft = Offset(cx - 10.5f * su, cy - 10.5f * suz),
                size = Size(21f * su, 21f * suz),
            )
            for (k in 0 until 4) {
                val a = rot + k * (PI.toFloat() / 2f)
                val ox = cx + cos(a) * 11f * su
                val oy = cy + sin(a) * 11f * suz
                drawOval(Color(0xFF05020E).copy(alpha = 0.4f), Offset(ox - 0.9f * su, oy + 0.5f * suz), Size(1.8f * su, 0.7f * suz))
                drawCircle(Color(0xFFD8B4FE).copy(alpha = 0.36f), radius = 1.0f * su, center = Offset(ox, oy - 0.5f * su))
            }
        }
        "Solar Dunes" -> {
            drawOval(Color(0xFFFBBF24).copy(alpha = 0.20f), Offset(cx - 12.5f * su, cy - 9.5f * suz), Size(25f * su, 19f * suz), style = Stroke(2.0f * ps))
            drawOval(Color(0xFFFDE047).copy(alpha = 0.14f), Offset(cx - 6.2f * su, cy - 6.2f * suz), Size(12.4f * su, 12.4f * suz))
        }
        "Emerald Sanctum" -> {
            drawOval(Color(0xFF34D399).copy(alpha = 0.20f), Offset(cx - 11.5f * su, cy - 11.5f * suz), Size(23f * su, 23f * suz), style = Stroke(2.0f * ps))
            drawOval(Color(0xFF10B981).copy(alpha = 0.14f), Offset(cx - 6f * su, cy - 6f * suz), Size(12f * su, 12f * suz))
        }
        "Starlight Spire" -> {
            val pulse = 0.72f + 0.28f * sin(worldTime * 2.2f)
            drawOval(Color(0xFF60A5FA).copy(alpha = 0.20f * pulse), Offset(cx - 10.5f * su, cy - 10.5f * suz), Size(21f * su, 21f * suz), style = Stroke(2.0f * ps))
            for (k in 0 until 6) {
                val a = worldTime * 0.28f + k * (PI.toFloat() / 3f)
                val ox = cx + cos(a) * 11.5f * su
                val oy = cy + sin(a) * 11.5f * suz
                drawCircle(Color(0xFFBAE6FD).copy(alpha = 0.34f * pulse), radius = 0.8f * su, center = Offset(ox, oy - 0.6f * su))
            }
        }
        else -> {
            drawOval(border.copy(alpha = 0.16f), Offset(cx - 9f * su, cy - 9f * suz), Size(18f * su, 18f * suz), style = Stroke(2.0f * ps))
            drawOval(border.copy(alpha = 0.10f), Offset(cx - 5f * su, cy - 5f * suz), Size(10f * su, 10f * suz))
        }
    }
}

/**
 * Draws the Center Spawn Portal at (0, 0) in 2.5D.
 * Glows gently in the floor's theme while mobs remain, then ignites into a blazing
 * multi-ring dimensional vortex when the floor is cleared to take the player to the next stage.
 */
internal fun DrawScope.drawCenterSpawnPortal25D(
    portal: CenterPortal,
    cx: Float,
    cy: Float,
    u: Float,
    uz: Float,
    ps: Float,
    worldTime: Float,
    theme: FloorTheme,
    bossLocked: Boolean,
) {
    val active = portal.open && !bossLocked
    val accent = when {
        bossLocked -> Color(0xFFFF4D6D)
        active -> Color(0xFF2CE8F5)
        else -> Color(theme.accentHex)
    }
    val secondary = if (active) Color(0xFFFDE047) else Color(theme.wallTrimHex)
    val pulse = 0.88f + 0.12f * sin(worldTime * if (active) 5.5f else 2.6f)
    val r = portal.radius * u
    val rz = portal.radius * uz

    // Vertical dimensional light shaft when active
    if (active) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.18f * pulse), secondary.copy(alpha = 0.34f * pulse)),
                startY = cy - u * 6.4f,
                endY = cy,
            ),
            topLeft = Offset(cx - r * 0.72f, cy - u * 6.4f),
            size = Size(r * 1.44f, u * 6.4f),
        )
    }

    // Outer ground glow halo
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = if (active) 0.42f * pulse else 0.18f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.45f,
        ),
        topLeft = Offset(cx - r * 1.38f, cy - rz * 1.38f),
        size = Size(r * 2.76f, rz * 2.76f),
    )

    // Stepped 3D stone circular dais
    val daisH = u * 0.28f
    drawOval(Color(0xFF060A1B).copy(alpha = 0.42f), Offset(cx - r * 1.06f, cy - rz * 1.02f + daisH), Size(r * 2.12f, rz * 2.04f))
    drawOval(Color(theme.wallFrontLoHex), Offset(cx - r * 1.02f, cy - rz * 1.02f + daisH * 0.75f), Size(r * 2.04f, rz * 2.04f))
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                if (active) accent.copy(alpha = 0.88f) else Color(theme.floorBaseHex).blendToward(accent, 0.28f),
                if (active) Color(0xFF0E1B3A) else Color(theme.wallFrontLoHex),
            ),
            center = Offset(cx, cy),
            radius = r * 0.96f,
        ),
        topLeft = Offset(cx - r * 0.98f, cy - rz * 0.98f),
        size = Size(r * 1.96f, rz * 1.96f),
    )
    drawOval(
        color = accent.copy(alpha = if (active) 0.95f else 0.55f),
        topLeft = Offset(cx - r * 0.98f, cy - rz * 0.98f),
        size = Size(r * 1.96f, rz * 1.96f),
        style = Stroke(width = (if (active) 3.0f else 1.8f) * ps),
    )

    // Swirling vortex core
    val vortexR = r * (if (active) 0.72f * pulse else 0.52f)
    val vortexRz = rz * (if (active) 0.72f * pulse else 0.52f)
    drawOval(
        brush = Brush.radialGradient(
            colors = if (active) {
                listOf(Color.White.copy(alpha = 0.92f), accent.copy(alpha = 0.78f), secondary.copy(alpha = 0.36f), Color.Transparent)
            } else {
                listOf(accent.copy(alpha = 0.40f), Color(0xFF080D1F).copy(alpha = 0.85f))
            },
            center = Offset(cx, cy),
            radius = vortexR.coerceAtLeast(4f),
        ),
        topLeft = Offset(cx - vortexR, cy - vortexRz),
        size = Size(vortexR * 2f, vortexRz * 2f),
    )

    // Counter-rotating arcane vortex rings hovering above the dais
    val ringCount = if (active) 3 else 1
    for (k in 0 until ringCount) {
        val lift = u * (0.16f + k * 0.52f + 0.08f * sin(worldTime * 3.8f + k * 1.8f))
        val rr = r * (0.86f - k * 0.14f)
        withTransform({
            scale(1f, Z_SCALE, Offset(cx, cy - lift))
            rotate(worldTime * (if (k % 2 == 0) 115f else -95f), Offset(cx, cy - lift))
        }) {
            drawArc(
                color = (if (k == 1) secondary else accent).copy(alpha = if (active) 0.92f else 0.50f),
                startAngle = 0f,
                sweepAngle = 145f,
                useCenter = false,
                topLeft = Offset(cx - rr, (cy - lift) - rr),
                size = Size(rr * 2f, rr * 2f),
                style = Stroke((3.2f - k * 0.5f) * ps, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color.White.copy(alpha = if (active) 0.82f else 0.35f),
                startAngle = 180f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(cx - rr, (cy - lift) - rr),
                size = Size(rr * 2f, rr * 2f),
                style = Stroke((2.4f - k * 0.4f) * ps, cap = StrokeCap.Round),
            )
        }
    }

    // Twin flanking 2.5D Portal Arch Obelisks (left & right of the dais)
    val obeliskH = u * 2.25f
    val obeliskW = u * 0.58f
    for (side in listOf(-1f, 1f)) {
        val ox = cx + side * r * 0.92f
        val oy = cy - rz * 0.12f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(theme.wallTopHiHex), Color(theme.wallFrontLoHex)),
                startY = oy - obeliskH,
                endY = oy,
            ),
            topLeft = Offset(ox - obeliskW * 0.5f, oy - obeliskH),
            size = Size(obeliskW, obeliskH),
        )
        drawRect(
            color = SoftInk,
            topLeft = Offset(ox - obeliskW * 0.5f, oy - obeliskH),
            size = Size(obeliskW, obeliskH),
            style = Stroke(1.4f * ps),
        )
        // Glowing rune crystal atop each obelisk
        drawCircle(accent.copy(alpha = if (active) 0.96f else 0.55f), radius = u * 0.24f * pulse, center = Offset(ox, oy - obeliskH - u * 0.16f))
        drawCircle(Color.White.copy(alpha = if (active) 0.90f else 0.40f), radius = u * 0.10f, center = Offset(ox - u * 0.05f, oy - obeliskH - u * 0.20f))
    }

    // Activation progress arc when player stands in the open Center Portal
    if (portal.charge > 0.01f) {
        withTransform({ scale(1f, Z_SCALE, Offset(cx, cy)) }) {
            drawArc(
                color = Color(0xFFFDE047),
                startAngle = -90f,
                sweepAngle = portal.charge.coerceIn(0f, 1f) * 360f,
                useCenter = false,
                topLeft = Offset(cx - r * 1.12f, cy - r * 1.12f),
                size = Size(r * 2.24f, r * 2.24f),
                style = Stroke(5.4f * ps, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Draws a vibrant 2.5D teleportation light pillar with swirling dimensional rings,
 * rising/descending energy streaks, and a white-hot inner core beam.
 */
internal fun DrawScope.drawTeleportBeam25D(
    tb: TeleportBeamEffect,
    cx: Float,
    cy: Float,
    u: Float,
    uz: Float,
    ps: Float,
    worldTime: Float,
) {
    val prog = (1f - (tb.life / tb.maxLife).coerceIn(0f, 1f))
    val swell = sin(prog * PI.toFloat()).coerceIn(0f, 1f)
    val fade = (1f - prog * prog * 0.92f).coerceIn(0f, 1f) * (0.45f + 0.55f * swell).coerceAtLeast(if (prog < 0.15f) 0.85f else 0f)
    val beamCol = Color(tb.colorHex)
    val pillarH = u * (8.2f + swell * 1.1f)
    val beamHalfW = u * (if (tb.isArrival) (1.45f * (1f - prog * 0.52f)) else (0.52f + prog * 1.05f))

    // 1. Ground dimensional flare oval
    val groundR = u * (1.85f + prog * 1.75f)
    val groundRz = groundR * Z_SCALE
    drawOval(
        color = beamCol.copy(alpha = 0.30f * fade),
        topLeft = Offset(cx - groundR, cy - groundRz),
        size = Size(groundR * 2f, groundRz * 2f),
    )
    drawOval(
        color = Color.White.copy(alpha = 0.68f * fade),
        topLeft = Offset(cx - groundR * 0.68f, cy - groundRz * 0.68f),
        size = Size(groundR * 1.36f, groundRz * 1.36f),
        style = Stroke(2.4f * ps),
    )

    // 2. Outer translucent teleport pillar
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, beamCol.copy(alpha = 0.38f * fade), beamCol.copy(alpha = 0.65f * fade)),
            startY = cy - pillarH,
            endY = cy,
        ),
        topLeft = Offset(cx - beamHalfW, cy - pillarH),
        size = Size(beamHalfW * 2f, pillarH),
    )

    // 3. White-hot inner core shaft
    val coreW = (beamHalfW * 0.44f).coerceAtLeast(2.5f * ps)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.74f * fade), Color.White.copy(alpha = 0.96f * fade)),
            startY = cy - pillarH * 0.92f,
            endY = cy,
        ),
        topLeft = Offset(cx - coreW, cy - pillarH * 0.92f),
        size = Size(coreW * 2f, pillarH * 0.92f),
    )

    // 4. Three counter-rotating dimensional warp rings sweeping along the beam
    for (k in 0 until 3) {
        val rawPhase = if (tb.isArrival) (1f - prog + k * 0.24f) else (prog + k * 0.24f)
        val clampedPhase = (rawPhase % 1.0f).coerceIn(0f, 1f)
        val liftY = cy - clampedPhase * u * 4.4f
        val ringR = u * (1.20f + (1f - clampedPhase) * 0.62f + k * 0.08f)
        val ringAlpha = (0.45f + 0.55f * sin(clampedPhase * PI.toFloat())) * fade
        withTransform({
            scale(1f, Z_SCALE, Offset(cx, liftY))
            rotate(worldTime * (if (k % 2 == 0) 225f else -185f) + k * 45f, Offset(cx, liftY))
        }) {
            drawArc(
                color = (if (k == 0) Color.White else beamCol).copy(alpha = 0.90f * ringAlpha),
                startAngle = 0f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - ringR, liftY - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke((3.3f - k * 0.35f) * ps, cap = StrokeCap.Round),
            )
            drawArc(
                color = beamCol.copy(alpha = 0.80f * ringAlpha),
                startAngle = 185f,
                sweepAngle = 135f,
                useCenter = false,
                topLeft = Offset(cx - ringR, liftY - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke((2.4f - k * 0.25f) * ps, cap = StrokeCap.Round),
            )
        }
    }

    // 5. Six vertical warp light streaks shimmering up (departure) or down (arrival)
    for (s in 0 until 6) {
        val sxOff = (s - 2.5f) * beamHalfW * 0.34f
        val phaseShift = (prog * 1.45f + s * 0.17f) % 1.0f
        val travel = if (tb.isArrival) (1f - phaseShift) else phaseShift
        val syBase = cy - (0.30f + travel * 4.8f) * u
        val streakLen = u * (0.90f + (s % 3) * 0.35f)
        drawLine(
            color = (if (s % 2 == 0) Color.White else beamCol).copy(alpha = 0.84f * fade),
            start = Offset(cx + sxOff, syBase),
            end = Offset(cx + sxOff, syBase - streakLen),
            strokeWidth = (2.0f + (s % 2) * 0.6f) * ps,
            cap = StrokeCap.Round,
        )
    }
}


