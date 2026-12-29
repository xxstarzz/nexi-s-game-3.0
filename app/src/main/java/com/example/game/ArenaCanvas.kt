package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private sealed class RenderItem(val sortZ: Float) {
    class Wall(val wall: RoomWall) : RenderItem(wall.z + wall.d / 2f)
    class CrateItem(val crate: Crate) : RenderItem(crate.z + 0.45f)
    class ShrineItem(val shrine: Shrine) : RenderItem(shrine.z + 0.35f)
    class GemItem(val gem: Gem) : RenderItem(gem.z)
    class PickupItem(val pk: WorldPickup) : RenderItem(pk.z)
    class EnemyItem(val enemy: Enemy) : RenderItem(if (enemy.climbY > 0.20f) enemy.z + 4.5f else enemy.z)
    class HeroItem(val z: Float) : RenderItem(z)
    class WeaponItem(val w: WeaponInstance, val wx: Float, val wy: Float, z: Float) : RenderItem(z)
    class ProjectileItem(val p: Projectile) : RenderItem(p.z)
}

@Composable
fun ArenaCanvas(
    engine: GameEngine,
    frameTick: Long,
    modifier: Modifier = Modifier,
    mouseAimScreenPos: Offset? = null,
) {
    ArenaCanvas(
        engine = engine,
        frameTickProvider = { frameTick },
        modifier = modifier,
        mouseAimScreenPos = mouseAimScreenPos,
    )
}

@Composable
fun ArenaCanvas(
    engine: GameEngine,
    frameTickProvider: () -> Long,
    modifier: Modifier = Modifier,
    mouseAimScreenPos: Offset? = null,
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = 256)
    val density = LocalDensity.current
    val renderQueue = remember { ArrayList<RenderItem>(256) }
    val tilePath = remember { Path() }
    val boltPath = remember { Path() }
    val arrowPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frame tick inside the DrawScope so only the canvas redraws at 60fps
        // without triggering full Compose UI recomposition every frame.
        @Suppress("UNUSED_EXPRESSION") frameTickProvider()

        val minU = 10.dp.toPx()
        val maxU = 16.dp.toPx()
        val baseU = (size.minDimension / 24.5f).coerceIn(minU, maxU)
        val u = baseU * engine.cameraZoom.coerceIn(0.55f, 1.85f)
        val uz = u * Z_SCALE
        val ps = (u / 26f).coerceIn(0.85f, 2.2f)
        val halfW = size.width / 2f
        val halfH = size.height / 2f

        val shakeX = if (engine.screenShakeEnabled && engine.shakeMag > 0f) (sin(engine.worldTime * 90f) * engine.shakeMag * u * 0.45f) else 0f
        val shakeZ = if (engine.screenShakeEnabled && engine.shakeMag > 0f) (cos(engine.worldTime * 110f) * engine.shakeMag * uz * 0.45f) else 0f

        // A mild perspective projection makes the south of the arena feel closer
        // without distorting the HUD or changing world-space collision coordinates.
        fun depthScale(wz: Float) = (1f + (wz - engine.camZ) * 0.0024f).coerceIn(0.82f, 1.18f)
        fun sx(wx: Float, wz: Float = engine.camZ) = halfW + (wx - engine.camX) * u * depthScale(wz) + shakeX
        fun sy(wz: Float) = halfH + (wz - engine.camZ) * uz * depthScale(wz) + shakeZ

        val theme = engine.currentFloorTheme
        val themeAccent = Color(theme.accentHex)
        val themeMote = Color(theme.moteHex)
        val themeWallTrim = Color(theme.wallTrimHex)
        val bossLocked = engine.isBossFloorLocked()
        val portalLocked = engine.isPortalLocked()

        // Per-floor themed sky backdrop + multi-layer parallax atmospheric sparks
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(theme.skyTopHex), Color(theme.skyMidHex), Color(theme.skyBotHex)),
            ),
        )
        for (s in 0 until 28) {
            val depth = if (s % 3 == 0) 0.14f else if (s % 3 == 1) 0.08f else 0.04f
            val baseFx = ((s * 173 + 41) % 97) / 97f
            val baseFy = ((s * 251 + 19) % 89) / 89f
            val starX = (((baseFx * size.width - engine.camX * u * depth) % size.width) + size.width) % size.width
            val starY = (((baseFy * size.height - engine.camZ * uz * depth) % size.height) + size.height) % size.height
            val twinkle = 0.16f + 0.36f * (0.5f + 0.5f * sin(engine.worldTime * (1.2f + (s % 4) * 0.4f) + s))
            drawCircle(
                color = if (s % 3 == 0) themeAccent.copy(alpha = twinkle) else themeMote.copy(alpha = twinkle * 0.85f),
                radius = (0.9f + depth * 9f) * ps,
                center = Offset(starX, starY),
            )
        }

        val arenaHalf = PlaygroundWorld.currentArenaHalf()
        val viewPad = 14f
        val viewMinX = engine.camX - halfW / u - viewPad
        val viewMaxX = engine.camX + halfW / u + viewPad
        val viewMinZ = engine.camZ - halfH / uz - viewPad
        val viewMaxZ = engine.camZ + halfH / uz + viewPad
        val borderWallH = WALL_HEIGHT_U * 1.15f * u

        val floorMinX = viewMinX.coerceAtLeast(-arenaHalf)
        val floorMaxX = viewMaxX.coerceAtMost(arenaHalf)
        val floorMinZ = viewMinZ.coerceAtLeast(-arenaHalf)
        val floorMaxZ = viewMaxZ.coerceAtMost(arenaHalf)

        // Outer North perimeter: full themed 3D fortress wall
        if (viewMinZ <= -arenaHalf + borderWallH / uz + 8f && floorMaxX > floorMinX) {
            val nl = sx(floorMinX, -arenaHalf)
            val nw = (sx(floorMaxX, -arenaHalf) - nl)
            val arenaTop = sy(-arenaHalf)
            val wFrontHi = Color(theme.wallFrontHiHex)
            val wFrontLo = Color(theme.wallFrontLoHex)
            val wTopHi = Color(theme.wallTopHiHex)
            val wTopLo = Color(theme.wallTopLoHex)
            val extL = if (floorMinX <= -arenaHalf + 0.01f) u * 0.55f else 0f
            val extR = if (floorMaxX >= arenaHalf - 0.01f) u * 0.55f else 0f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(wFrontHi, wFrontHi.blendToward(wFrontLo, 0.55f), wFrontLo),
                    startY = arenaTop - borderWallH,
                    endY = arenaTop,
                ),
                topLeft = Offset(nl - extL, arenaTop - borderWallH),
                size = Size(nw + extL + extR, borderWallH),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(wTopHi, wTopLo),
                    startY = arenaTop - borderWallH - u * 0.42f,
                    endY = arenaTop - borderWallH,
                ),
                topLeft = Offset(nl - extL, arenaTop - borderWallH - u * 0.42f),
                size = Size(nw + extL + extR, u * 0.42f),
            )
            drawLine(themeWallTrim.copy(alpha = 0.65f), Offset(nl - extL, arenaTop - borderWallH), Offset(nl + nw + extR, arenaTop - borderWallH), 1.8f * ps)
            var nx = floor((floorMinX + arenaHalf) / 4f) * 4f - arenaHalf + 4f
            if (nx < -arenaHalf + 4f) nx = -arenaHalf + 4f
            while (nx < floorMaxX - 0.5f) {
                drawLine(wFrontLo.mulShade(0.50f).copy(alpha = 0.65f), Offset(sx(nx, -arenaHalf), arenaTop - borderWallH + u * 0.06f), Offset(sx(nx, -arenaHalf), arenaTop), 1.5f * ps)
                drawLine(wTopHi.copy(alpha = 0.24f), Offset(sx(nx, -arenaHalf) + 1.4f * ps, arenaTop - borderWallH + u * 0.08f), Offset(sx(nx, -arenaHalf) + 1.4f * ps, arenaTop - u * 0.08f), 1.1f * ps)
                nx += 4f
            }
        }

        // Courtyard 2.5D base floor (themed per tower floor)
        if (floorMaxX > floorMinX && floorMaxZ > floorMinZ) {
            val floorPlane = Path().apply {
                moveTo(sx(floorMinX, floorMinZ), sy(floorMinZ))
                lineTo(sx(floorMaxX, floorMinZ), sy(floorMinZ))
                lineTo(sx(floorMaxX, floorMaxZ), sy(floorMaxZ))
                lineTo(sx(floorMinX, floorMaxZ), sy(floorMaxZ))
                close()
            }
            drawPath(floorPlane, Color(theme.floorBaseHex))
        }

        // Subtle checkered stone deck tiles (batched into one Path draw call per frame)
        val tileStep = 4f
        val startTileX = floor(floorMinX / tileStep).toInt()
        val endTileX = floor(floorMaxX / tileStep).toInt()
        val startTileZ = floor(floorMinZ / tileStep).toInt()
        val endTileZ = floor(floorMaxZ / tileStep).toInt()
        val floorTileColor = Color(theme.floorTileHex)
        tilePath.reset()
        for (ix in startTileX..endTileX) {
            val x0 = (ix * tileStep).coerceAtLeast(-arenaHalf)
            val x1 = ((ix + 1) * tileStep).coerceAtMost(arenaHalf)
            if (x1 <= x0) continue
            for (iz in startTileZ..endTileZ) {
                if (((ix + iz) and 1) != 0) continue
                val z0 = (iz * tileStep).coerceAtLeast(-arenaHalf)
                val z1 = ((iz + 1) * tileStep).coerceAtMost(arenaHalf)
                if (z1 <= z0) continue
                tilePath.moveTo(sx(x0, z0), sy(z0))
                tilePath.lineTo(sx(x1, z0), sy(z0))
                tilePath.lineTo(sx(x1, z1), sy(z1))
                tilePath.lineTo(sx(x0, z1), sy(z1))
                tilePath.close()
            }
        }
        drawPath(tilePath, floorTileColor)

        // Inner Ambient Occlusion gradients hugging North & West perimeter walls
        if (floorMaxX > floorMinX && floorMaxZ > floorMinZ) {
            if (viewMinZ <= -arenaHalf + 3f) {
                val topY = sy(-arenaHalf)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF060A1B).copy(alpha = 0.36f), Color.Transparent),
                        startY = topY,
                        endY = topY + u * 1.4f,
                    ),
                    topLeft = Offset(sx(floorMinX), topY),
                    size = Size((floorMaxX - floorMinX) * u, u * 1.4f),
                )
            }
            if (viewMinX <= -arenaHalf + 3f) {
                val leftX = sx(-arenaHalf)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF060A1B).copy(alpha = 0.30f), Color.Transparent),
                        startX = leftX,
                        endX = leftX + u * 1.2f,
                    ),
                    topLeft = Offset(leftX, sy(floorMinZ)),
                    size = Size(u * 1.2f, (floorMaxZ - floorMinZ) * uz),
                )
            }
        }

        // Cardinal inlaid energy walkways (tinted to match the floor theme)
        val roadFill = Color(theme.roadFillHex).copy(alpha = 0.08f)
        val roadEdge = Color(theme.roadEdgeHex).copy(alpha = 0.22f)
        if (floorMaxZ > floorMinZ) {
            val lane = Path().apply {
                moveTo(sx(-2.6f, floorMinZ), sy(floorMinZ))
                lineTo(sx(2.6f, floorMinZ), sy(floorMinZ))
                lineTo(sx(2.6f, floorMaxZ), sy(floorMaxZ))
                lineTo(sx(-2.6f, floorMaxZ), sy(floorMaxZ))
                close()
            }
            drawPath(lane, roadFill)
            drawLine(roadEdge, Offset(sx(-2.6f, floorMinZ), sy(floorMinZ)), Offset(sx(-2.6f, floorMaxZ), sy(floorMaxZ)), strokeWidth = 1.2f * ps)
            drawLine(roadEdge, Offset(sx(2.6f, floorMinZ), sy(floorMinZ)), Offset(sx(2.6f, floorMaxZ), sy(floorMaxZ)), strokeWidth = 1.2f * ps)
            drawLine(roadEdge.copy(alpha = 0.12f), Offset(sx(0f, floorMinZ), sy(floorMinZ)), Offset(sx(0f, floorMaxZ), sy(floorMaxZ)), strokeWidth = 1.6f * ps)
        }
        if (floorMaxX > floorMinX) {
            val lane = Path().apply {
                moveTo(sx(floorMinX, -2.6f), sy(-2.6f))
                lineTo(sx(floorMaxX, -2.6f), sy(-2.6f))
                lineTo(sx(floorMaxX, 2.6f), sy(2.6f))
                lineTo(sx(floorMinX, 2.6f), sy(2.6f))
                close()
            }
            drawPath(lane, roadFill)
            drawLine(roadEdge, Offset(sx(floorMinX, -2.6f), sy(-2.6f)), Offset(sx(floorMaxX, -2.6f), sy(-2.6f)), strokeWidth = 1.2f * ps)
            drawLine(roadEdge, Offset(sx(floorMinX, 2.6f), sy(2.6f)), Offset(sx(floorMaxX, 2.6f), sy(2.6f)), strokeWidth = 1.2f * ps)
            drawLine(roadEdge.copy(alpha = 0.12f), Offset(sx(floorMinX, 0f), sy(0f)), Offset(sx(floorMaxX, 0f), sy(0f)), strokeWidth = 1.6f * ps)
        }

        // Random Floor Biome Pads (raised 3D beveled stone terraces + south lip thickness)
        val slabLip = u * 0.22f
        for (b in PlaygroundWorld.biomePads) {
            if (b.x + b.w / 2f < viewMinX || b.x - b.w / 2f > viewMaxX || b.z + b.d / 2f < viewMinZ || b.z - b.d / 2f > viewMaxZ) continue
            val bScale = depthScale(b.z)
            val bu = u * bScale
            val buz = uz * bScale
            val bl = sx(b.x - b.w / 2f, b.z)
            val bt = sy(b.z - b.d / 2f)
            val bw = sx(b.x + b.w / 2f, b.z) - bl
            val bd = sy(b.z + b.d / 2f) - bt
            val bcx = sx(b.x, b.z)
            val bcy = sy(b.z)
            val borderCol = Color(b.borderHex).blendToward(Color(0xFFE2E8F0), 0.14f)
            val floorCol = Color(b.floorHex).blendToward(DeepTwilight, 0.26f)

            // 3D terrace south cliff thickness + drop shadow
            drawRoundRect(
                color = Color(0xFF060A1B).copy(alpha = 0.36f),
                topLeft = Offset(bl + bu * 0.10f, bt + slabLip * bScale + bu * 0.08f),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(bu * 0.95f, buz * 0.95f),
            )
            drawRoundRect(
                color = floorCol.mulShade(0.55f),
                topLeft = Offset(bl, bt + slabLip * bScale),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(bu * 0.90f, buz * 0.90f),
            )
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        floorCol.blendToward(borderCol, 0.16f),
                        floorCol,
                        floorCol.blendToward(DeepTwilight, 0.36f),
                    ),
                    center = Offset(bcx - bw * 0.12f, bcy - bd * 0.12f),
                    radius = (bw.coerceAtLeast(bd) * 0.68f).coerceAtLeast(10f),
                ),
                topLeft = Offset(bl, bt),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(bu * 0.9f, buz * 0.9f),
            )
            val inset = 4.5f * ps
            drawRoundRect(
                color = borderCol.copy(alpha = 0.16f),
                topLeft = Offset(bl + inset, bt + inset),
                size = Size((bw - inset * 2f).coerceAtLeast(1f), (bd - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(bu * 0.72f, buz * 0.72f),
                style = Stroke(width = 1.2f * ps),
            )
            drawRoundRect(
                color = borderCol.copy(alpha = 0.58f),
                topLeft = Offset(bl, bt),
                size = Size(bw, bd),
                cornerRadius = CornerRadius(bu * 0.9f, buz * 0.9f),
                style = Stroke(width = 2.4f * ps),
            )
            drawBiomeLandmarks25D(b, bcx, bcy, bu, buz, ps * bScale, engine.worldTime)
        }

        // Center Courtyard Nexus Hub + 2.5D Center Spawn Portal (takes player to next Tower Floor when cleared)
        val hubX = sx(0f, 0f)
        val hubY = sy(0f)
        if (abs(engine.camX) < halfW / u + 16f && abs(engine.camZ) < halfH / uz + 16f) {
            drawOval(
                color = themeAccent.copy(alpha = 0.24f),
                topLeft = Offset(hubX - 9.2f * u, hubY - 9.2f * uz),
                size = Size(18.4f * u, 18.4f * uz),
                style = Stroke(2.0f * ps),
            )
            withTransform({
                scale(1f, Z_SCALE, Offset(hubX, hubY))
                rotate(engine.worldTime * 16f, Offset(hubX, hubY))
            }) {
                for (k in 0 until 4) {
                    drawArc(
                        color = themeWallTrim.copy(alpha = 0.50f),
                        startAngle = k * 90f + 14f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = Offset(hubX - 6.8f * u, hubY - 6.8f * u),
                        size = Size(13.6f * u, 13.6f * u),
                        style = Stroke(width = 2.6f * ps, cap = StrokeCap.Round),
                    )
                }
            }
            drawCenterSpawnPortal25D(
                portal = engine.centerPortal,
                cx = hubX,
                cy = hubY,
                u = u,
                uz = uz,
                ps = ps,
                worldTime = engine.worldTime,
                theme = theme,
                bossLocked = bossLocked,
            )
        }

        // Viewport-clipped Side & South 3D diorama cliff slab borders (themed per floor)
        val cliffHi = Color(theme.wallFrontHiHex)
        val cliffLo = Color(theme.wallFrontLoHex)
        if (floorMaxZ > floorMinZ) {
            val topSy = sy(floorMinZ)
            val spanH = (floorMaxZ - floorMinZ) * uz
            val railW = u * 0.55f
            val sideCol = cliffHi.blendToward(cliffLo, 0.45f)
            val trimCol = themeWallTrim.copy(alpha = 0.62f)
            if (viewMinX <= -arenaHalf + 1f) {
                val lx = sx(-arenaHalf)
                drawRect(sideCol, Offset(lx - railW, topSy), Size(railW, spanH))
                drawRect(trimCol, Offset(lx - railW * 0.36f, topSy), Size(railW * 0.36f, spanH))
            }
            if (viewMaxX >= arenaHalf - 1f) {
                val rx = sx(arenaHalf)
                drawRect(sideCol.mulShade(0.76f), Offset(rx, topSy), Size(railW, spanH))
                drawRect(trimCol, Offset(rx, topSy), Size(railW * 0.36f, spanH))
            }
        }
        if (viewMaxZ >= arenaHalf - 1f && floorMaxX > floorMinX) {
            val sl = sx(floorMinX)
            val sw = (floorMaxX - floorMinX) * u
            val by = sy(arenaHalf)
            val railH = u * 1.45f
            val extL = if (floorMinX <= -arenaHalf + 0.01f) u * 0.55f else 0f
            val extR = if (floorMaxX >= arenaHalf - 0.01f) u * 0.55f else 0f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(cliffHi.mulShade(0.85f), cliffLo, cliffLo.mulShade(0.55f)),
                    startY = by,
                    endY = by + railH,
                ),
                topLeft = Offset(sl - extL, by),
                size = Size(sw + extL + extR, railH),
            )
            drawRect(
                color = themeWallTrim.copy(alpha = 0.65f),
                topLeft = Offset(sl - extL, by),
                size = Size(sw + extL + extR, u * 0.14f),
            )
        }

        // 3D Sculpted Jump Pads
        for (jp in PlaygroundWorld.jumpPads) {
            if (jp.x < viewMinX || jp.x > viewMaxX || jp.z < viewMinZ || jp.z > viewMaxZ) continue
            val scale = depthScale(jp.z)
            drawJumpPad3D(sx(jp.x, jp.z), sy(jp.z), u * scale, uz * scale, ps * scale, engine.worldTime, jp.x)
        }

        // 3D Stepped Linked Teleporters
        for (tp in PlaygroundWorld.teleporters) {
            if (tp.fromX < viewMinX || tp.fromX > viewMaxX || tp.fromZ < viewMinZ || tp.fromZ > viewMaxZ) continue
            val scale = depthScale(tp.fromZ)
            drawTeleporter3D(
                sx(tp.fromX, tp.fromZ),
                sy(tp.fromZ),
                u * scale,
                uz * scale,
                ps * scale,
                Color(tp.colorHex).blendToward(Color(0xFFE2E8F0), 0.12f),
                engine.worldTime,
            )
        }

        // Shrine ground aura ring
        engine.shrine?.let { sh ->
            if (sh.x + sh.r >= viewMinX && sh.x - sh.r <= viewMaxX && sh.z + sh.r >= viewMinZ && sh.z - sh.r <= viewMaxZ) {
                val scale = depthScale(sh.z)
                val su = u * scale
                val suz = uz * scale
                val sps = ps * scale
                val px = sx(sh.x, sh.z)
                val py = sy(sh.z)
                val ringColor = if (sh.done) Color(0xFF4ADE80) else Color(0xFF38BDF8)
                if (!sh.done) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, ringColor.copy(alpha = 0.16f)),
                            startY = py - su * 4.8f,
                            endY = py,
                        ),
                        topLeft = Offset(px - su * 0.85f, py - su * 4.8f),
                        size = Size(su * 1.7f, su * 4.8f),
                    )
                }
                drawOval(ringColor.copy(alpha = 0.14f), Offset(px - sh.r * su, py - sh.r * suz), Size(sh.r * 2f * su, sh.r * 2f * suz))
                drawOval(ringColor.copy(alpha = 0.54f), Offset(px - sh.r * su, py - sh.r * suz), Size(sh.r * 2f * su, sh.r * 2f * suz), style = Stroke(2.2f * sps))
                if (!sh.done && sh.progress > 0f) {
                    withTransform({ scale(1f, Z_SCALE, Offset(px, py)) }) {
                        drawArc(
                            color = Color(0xFFFDE047),
                            startAngle = -90f,
                            sweepAngle = sh.progress * 360f,
                            useCenter = false,
                            topLeft = Offset(px - sh.r * su, py - sh.r * su),
                            size = Size(sh.r * 2f * su, sh.r * 2f * su),
                            style = Stroke(4.8f * sps, cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }

        // Ground Shock Rings (viewport-culled)
        for (rg in engine.rings) {
            if (rg.x + rg.maxR < viewMinX || rg.x - rg.maxR > viewMaxX || rg.z + rg.maxR < viewMinZ || rg.z - rg.maxR > viewMaxZ) continue
            val ratio = (1f - rg.life / rg.maxLife).coerceIn(0f, 1f)
            val scale = depthScale(rg.z)
            val rx = rg.maxR * u * scale * (0.25f + ratio * 0.75f)
            val ry = rx * Z_SCALE
            drawOval(
                color = Color(rg.colorHex).copy(alpha = (1f - ratio) * 0.72f),
                topLeft = Offset(sx(rg.x, rg.z) - rx, sy(rg.z) - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = ((1f - ratio) * 5.2f + 1.4f) * ps),
            )
        }

        // Telegraphed Boss Danger Zones (viewport-culled)
        for (dz in engine.dangerZones) {
            if (dz.x + dz.radius < viewMinX || dz.x - dz.radius > viewMaxX || dz.z + dz.radius < viewMinZ || dz.z - dz.radius > viewMaxZ) continue
            val prog = (1f - (dz.life / dz.maxLife).coerceAtLeast(0f)).coerceIn(0f, 1f)
            val scale = depthScale(dz.z)
            val rx = dz.radius * u * scale
            val ry = dz.radius * uz * scale
            val cx = sx(dz.x, dz.z)
            val cy = sy(dz.z)
            val zCol = Color(dz.colorHex)
            val pulse = 0.84f + 0.16f * sin(engine.worldTime * 18f + dz.x * 0.7f + dz.z)
            val alpha = (0.10f + prog * 0.10f) * pulse
            // The fill and rim now share the attack's element color. A white
            // perimeter sweep acts as a readable fuse as the impact approaches.
            drawOval(zCol.copy(alpha = alpha), Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f))
            val inner = (0.20f + prog * 0.22f).coerceIn(0.20f, 0.42f)
            drawOval(zCol.copy(alpha = inner * pulse), Offset(cx - rx * inner, cy - ry * inner), Size(rx * 2f * inner, ry * 2f * inner))
            drawOval(zCol.copy(alpha = 0.70f + prog * 0.24f), Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = Stroke(width = (1.8f + prog * 1.3f) * ps))
            if (prog > 0.015f) {
                drawArc(
                    color = Color.White.copy(alpha = (0.66f + prog * 0.30f) * pulse),
                    startAngle = -90f,
                    sweepAngle = 360f * prog,
                    useCenter = false,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = (2.4f + prog * 1.2f) * ps, cap = StrokeCap.Round),
                )
            }
            // Four short cardinal marks keep the boundary visible over busy
            // floor tiles without filling the whole target with a solid disk.
            for (mark in 0 until 4) {
                val a = mark * (PI.toFloat() / 2f) + PI.toFloat() / 4f
                val x0 = cx + cos(a) * rx * 0.88f
                val y0 = cy + sin(a) * ry * 0.88f
                val x1 = cx + cos(a) * rx * 0.98f
                val y1 = cy + sin(a) * ry * 0.98f
                drawLine(zCol.copy(alpha = (0.60f + prog * 0.35f) * pulse), Offset(x0, y0), Offset(x1, y1), (2f + prog) * ps, StrokeCap.Round)
            }
        }

        // Directional 3D wall cast shadow polygons stretching SE
        val wallShadowH = WALL_HEIGHT_U * u * 1.1f
        for (w in PlaygroundWorld.roomWalls) {
            if (w.x + w.w / 2f < viewMinX || w.x - w.w / 2f > viewMaxX || w.z + w.d / 2f < viewMinZ || w.z - w.d / 2f > viewMaxZ) continue
            val scale = depthScale(w.z)
            drawBoxCastShadow(sx(w.x - w.w / 2f, w.z), sy(w.z - w.d / 2f), w.w * u * scale, w.d * uz * scale, wallShadowH * scale, alpha = 0.28f)
        }

        // Soft weapon nexus tethers + 3D ground shadows underneath secondary orbiting weapons
        // (Primary weapon index 0 is held directly in the hero's gripping hand inside drawHero)
        val heroScale = depthScale(engine.playerZ)
        val hu = u * heroScale
        val huz = uz * heroScale
        val hps = ps * heroScale
        val hx = sx(engine.playerX, engine.playerZ)
        val hy = sy(engine.playerZ)
        val heroDrawY = hy - engine.jumpY * hu * 0.72f
        val orbitCount = (engine.weapons.size - 1).coerceAtLeast(1)
        val weaponPositions = engine.weapons.drop(1).mapIndexed { i, w ->
            val orbAngle = (i.toFloat() / orbitCount) * (PI * 2.0).toFloat() + engine.worldTime * 0.55f
            val ox = cos(orbAngle) * 1.56f
            val oz = sin(orbAngle) * 1.56f
            val orbZ = engine.playerZ + oz
            val orbScale = depthScale(orbZ)
            val wx = sx(engine.playerX + ox, orbZ)
            val groundY = sy(orbZ)
            val wy = heroDrawY + oz * huz - hu * 0.16f
            drawOval(
                color = Color(0xFF060A1B).copy(alpha = 0.24f),
                topLeft = Offset(wx - u * orbScale * 0.24f, groundY + u * orbScale * 0.04f),
                size = Size(u * orbScale * 0.48f, u * orbScale * 0.18f),
            )
            Triple(w, wx to wy, engine.playerZ + oz)
        }
        weaponPositions.forEach { (w, pos, _) ->
            drawWeaponTether(hx, heroDrawY - hu * 0.2f, pos.first, pos.second, w.type.accentHex, hu)
        }

        // ---- Unified 2.5D Painter's Algorithm Depth Sort (reused queue + full viewport culling) ----
        renderQueue.clear()
        for (w in PlaygroundWorld.roomWalls) {
            if (w.x + w.w / 2f >= viewMinX && w.x - w.w / 2f <= viewMaxX && w.z + w.d / 2f >= viewMinZ && w.z - w.d / 2f <= viewMaxZ) {
                renderQueue.add(RenderItem.Wall(w))
            }
        }
        for (c in engine.crates) {
            if (c.x in viewMinX..viewMaxX && c.z in viewMinZ..viewMaxZ) {
                renderQueue.add(RenderItem.CrateItem(c))
            }
        }
        engine.shrine?.let { sh ->
            if (sh.x in viewMinX..viewMaxX && sh.z in viewMinZ..viewMaxZ) {
                renderQueue.add(RenderItem.ShrineItem(sh))
            }
        }
        for (g in engine.gems) {
            if (g.x in viewMinX..viewMaxX && g.z in viewMinZ..viewMaxZ) {
                renderQueue.add(RenderItem.GemItem(g))
            }
        }
        for (pk in engine.pickups) {
            if (pk.x in viewMinX..viewMaxX && pk.z in viewMinZ..viewMaxZ) {
                renderQueue.add(RenderItem.PickupItem(pk))
            }
        }
        for (e in engine.enemies) {
            if (!e.dead && e.x in viewMinX..viewMaxX && e.z in viewMinZ..viewMaxZ) {
                renderQueue.add(RenderItem.EnemyItem(e))
            }
        }
        renderQueue.add(RenderItem.HeroItem(engine.playerZ))
        for ((w, pos, wz) in weaponPositions) {
            renderQueue.add(RenderItem.WeaponItem(w, pos.first, pos.second, wz))
        }
        for (p in engine.projectiles) {
            if (p.x in viewMinX..viewMaxX && p.z in viewMinZ..viewMaxZ) {
                renderQueue.add(RenderItem.ProjectileItem(p))
            }
        }

        renderQueue.sortBy { it.sortZ }

        for (item in renderQueue) {
            val itemScale = depthScale(item.sortZ)
            val itemU = u * itemScale
            val itemUz = uz * itemScale
            val itemPs = ps * itemScale
            when (item) {
                is RenderItem.Wall -> drawExtrudedWall25D(item.wall, sx(item.wall.x - item.wall.w / 2f, item.wall.z), sy(item.wall.z - item.wall.d / 2f), itemU, itemUz, itemPs, theme)
                is RenderItem.CrateItem -> drawExtrudedCrate25D(item.crate, sx(item.crate.x, item.crate.z), sy(item.crate.z), itemU, itemUz, itemPs)
                is RenderItem.ShrineItem -> drawShrine25D(item.shrine, sx(item.shrine.x, item.shrine.z), sy(item.shrine.z), itemU, itemPs, engine.worldTime)
                is RenderItem.GemItem -> drawGem25D(item.gem, sx(item.gem.x, item.gem.z), sy(item.gem.z), itemU, itemPs, engine.worldTime)
                is RenderItem.PickupItem -> drawPickup25D(item.pk, sx(item.pk.x, item.pk.z), sy(item.pk.z), itemU, itemPs, engine.worldTime)
                is RenderItem.EnemyItem -> drawEnemyEntity(item.enemy, sx(item.enemy.x, item.enemy.z), sy(item.enemy.z), itemU, engine.worldTime)
                is RenderItem.HeroItem -> drawHero(engine, hx, hy, hu)
                is RenderItem.WeaponItem -> drawWeaponIconWorld(item.w, item.wx, item.wy, itemU, engine.worldTime)
                is RenderItem.ProjectileItem -> drawProjectile25D(item.p, sx(item.p.x, item.p.z), sy(item.p.z), itemU, itemPs, engine.worldTime)
            }
        }

        // 2.5D Teleportation Warp Beams (wraps hero, teleporters, and floor portals)
        for (tb in engine.teleportBeams) {
            if (tb.x in viewMinX..viewMaxX && tb.z in viewMinZ..viewMaxZ) {
                val scale = depthScale(tb.z)
                drawTeleportBeam25D(tb, sx(tb.x, tb.z), sy(tb.z), u * scale, uz * scale, ps * scale, engine.worldTime)
            }
        }

        // Jagged Lightning Bolts (viewport-culled + reused Path)
        for (b in engine.bolts) {
            if ((b.x1 !in viewMinX..viewMaxX && b.x2 !in viewMinX..viewMaxX) ||
                (b.z1 !in viewMinZ..viewMaxZ && b.z2 !in viewMinZ..viewMaxZ)
            ) continue
            val alpha = (b.life / b.maxLife).coerceIn(0f, 1f)
            val x1 = sx(b.x1, b.z1)
            val y1 = sy(b.z1) - u * 0.45f
            val x2 = sx(b.x2, b.z2)
            val y2 = sy(b.z2) - u * 0.45f
            val jitter = 8.5f * ps
            boltPath.reset()
            boltPath.moveTo(x1, y1)
            boltPath.lineTo(x1 + (x2 - x1) * 0.33f + sin(engine.worldTime * 80f + b.x1) * jitter, y1 + (y2 - y1) * 0.33f + cos(engine.worldTime * 80f + b.z1) * jitter)
            boltPath.lineTo(x1 + (x2 - x1) * 0.66f - sin(engine.worldTime * 70f + b.x2) * jitter, y1 + (y2 - y1) * 0.66f - cos(engine.worldTime * 70f + b.z2) * jitter)
            boltPath.lineTo(x2, y2)
            drawPath(boltPath, Color(b.colorHex).copy(alpha = alpha * 0.85f), style = Stroke(width = 3.8f * ps, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(boltPath, Color.White.copy(alpha = alpha * 0.92f), style = Stroke(width = 1.5f * ps, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Elevated 3D Particles with faint sphere gleam (viewport-culled)
        for (pt in engine.particles) {
            if (pt.x !in viewMinX..viewMaxX || pt.z !in viewMinZ..viewMaxZ) continue
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val scale = depthScale(pt.z)
            val center = Offset(sx(pt.x, pt.z), sy(pt.z) - pt.y * u * scale * 0.7f)
            val tint = Color(pt.colorHex).copy(alpha = alpha * 0.92f)
            when (pt.style) {
                1 -> {
                    val dropR = (u * 0.10f * pt.sizeScale * (0.55f + alpha * 0.45f) * scale).coerceAtLeast(2f)
                    withTransform({ rotate(kotlin.math.atan2(pt.vx, pt.vz) * 57.29578f, center) }) {
                        val drop = Path().apply {
                            moveTo(center.x, center.y - dropR * 1.65f)
                            cubicTo(center.x + dropR * 0.30f, center.y - dropR * 0.85f, center.x + dropR * 1.05f, center.y + dropR * 0.20f, center.x, center.y + dropR * 0.82f)
                            cubicTo(center.x - dropR * 1.05f, center.y + dropR * 0.20f, center.x - dropR * 0.30f, center.y - dropR * 0.85f, center.x, center.y - dropR * 1.65f)
                            close()
                        }
                        drawPath(drop, tint)
                        drawCircle(Color(0xFFFFB3BD).copy(alpha = alpha * 0.55f), radius = dropR * 0.20f, center = Offset(center.x - dropR * 0.25f, center.y - dropR * 0.38f))
                    }
                }
                2 -> {
                    val splatR = (u * 0.20f * pt.sizeScale * scale).coerceAtLeast(2.5f)
                    val splat = Path()
                    for (k in 0 until 12) {
                        val a = k * (2f * PI.toFloat() / 12f)
                        val spike = if (k % 2 == 0) 1.0f else 0.72f
                        val ox = center.x + kotlin.math.cos(a) * splatR * spike
                        val oy = center.y + kotlin.math.sin(a) * splatR * 0.54f * spike
                        if (k == 0) splat.moveTo(ox, oy) else splat.lineTo(ox, oy)
                    }
                    splat.close()
                    drawPath(splat, tint)
                    drawOval(Color(0xFFFF6B7B).copy(alpha = alpha * 0.38f), Offset(center.x - splatR * 0.30f, center.y - splatR * 0.14f), Size(splatR * 0.54f, splatR * 0.18f))
                }
                3 -> {
                    val sparkR = (u * 0.15f * pt.sizeScale * scale * (0.55f + alpha * 0.45f)).coerceAtLeast(2.1f)
                    val angle = atan2(-pt.vz * Z_SCALE, pt.vx) * 180f / PI.toFloat()
                    withTransform({ rotate(angle, center) }) {
                        drawLine(tint.copy(alpha = alpha * 0.22f), Offset(center.x - sparkR * 1.7f, center.y), Offset(center.x + sparkR * 0.6f, center.y), sparkR * 0.62f, StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = alpha * 0.82f), Offset(center.x - sparkR * 1.35f, center.y), Offset(center.x + sparkR * 0.66f, center.y), (sparkR * 0.12f).coerceAtLeast(0.8f), StrokeCap.Round)
                        val flare = Path().apply {
                            moveTo(center.x + sparkR * 1.55f, center.y)
                            lineTo(center.x + sparkR * 0.08f, center.y + sparkR * 0.25f)
                            lineTo(center.x - sparkR * 0.36f, center.y + sparkR * 0.66f)
                            lineTo(center.x - sparkR * 0.18f, center.y + sparkR * 0.08f)
                            lineTo(center.x - sparkR * 1.08f, center.y)
                            lineTo(center.x - sparkR * 0.18f, center.y - sparkR * 0.08f)
                            lineTo(center.x - sparkR * 0.36f, center.y - sparkR * 0.66f)
                            lineTo(center.x + sparkR * 0.08f, center.y - sparkR * 0.25f)
                            close()
                        }
                        drawPath(flare, Brush.horizontalGradient(listOf(tint.copy(alpha = alpha * 0.18f), Color.White.copy(alpha = alpha * 0.98f), tint.copy(alpha = alpha * 0.56f)), center.x - sparkR, center.x + sparkR))
                    }
                }
                else -> drawCircle(tint, radius = (2.8f * alpha + 0.9f) * ps * scale, center = center)
            }
        }

        // Foreground parallax atmospheric dust motes (tinted to floor theme)
        for (m in 0 until 12) {
            val mx = ((m * 137f + engine.worldTime * (12f + (m % 3) * 6f) - engine.camX * u * 0.20f) % size.width + size.width) % size.width
            val my = ((m * 211f - engine.worldTime * (9f + (m % 4) * 4f) - engine.camZ * uz * 0.20f) % size.height + size.height) % size.height
            val a = 0.08f + 0.11f * (0.5f + 0.5f * sin(engine.worldTime * 2.0f + m))
            drawCircle(
                color = if (m % 2 == 0) themeAccent.copy(alpha = a) else themeMote.copy(alpha = a),
                radius = (if (m % 3 == 0) 2.2f else 1.4f) * ps,
                center = Offset(mx, my),
            )
        }

        // Gentle radial edge vignette for natural diorama focus
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.58f to Color.Transparent,
                    1.0f to Color(0xFF070B1A).copy(alpha = 0.34f),
                ),
                center = Offset(halfW, halfH),
                radius = size.maxDimension * 0.68f,
            ),
        )

        // PC mouse aim world conversion & tactile targeting reticle
        if (mouseAimScreenPos != null) {
            val worldDx = (mouseAimScreenPos.x - hx) / hu
            val worldDz = (mouseAimScreenPos.y - hy) / huz
            if (worldDx * worldDx + worldDz * worldDz > 0.01f) {
                engine.mouseAimAngle = atan2(worldDx, worldDz)
                engine.mouseAimActive = true
            }
            val manualLocked = !engine.autoAim || engine.manualAimHeld
            val retColor = if (manualLocked) Color(0xFFFACC15) else Color(0xFF38BDF8)
            val heroTopY = heroDrawY - hu * 0.45f
            val adx = mouseAimScreenPos.x - hx
            val ady = mouseAimScreenPos.y - heroTopY
            val adist = hypot(adx, ady)
            if (adist > hu * 1.4f) {
                val ux = adx / adist
                val uy = ady / adist
                val startR = hu * 1.15f
                val endR = (adist - hu * 0.55f).coerceAtMost(if (manualLocked) hu * 5.2f else hu * 3.1f)
                if (endR > startR) {
                    drawLine(
                        color = retColor.copy(alpha = if (manualLocked) 0.34f else 0.16f),
                        start = Offset(hx + ux * startR, heroTopY + uy * startR),
                        end = Offset(hx + ux * endR, heroTopY + uy * endR),
                        strokeWidth = (if (manualLocked) 2.0f else 1.4f) * hps,
                        cap = StrokeCap.Round,
                    )
                }
            }
            val mx = mouseAimScreenPos.x
            val my = mouseAimScreenPos.y
            val cr = (if (manualLocked) 10.5f else 8.5f) * ps
            if (manualLocked) {
                drawCircle(
                    color = retColor.copy(alpha = 0.16f),
                    radius = cr * 1.35f,
                    center = mouseAimScreenPos,
                )
            }
            drawCircle(
                color = retColor.copy(alpha = if (manualLocked) 0.85f else 0.50f),
                radius = cr,
                center = mouseAimScreenPos,
                style = Stroke(width = (if (manualLocked) 1.8f else 1.3f) * ps),
            )
            drawCircle(
                color = if (manualLocked) Color(0xFFFEF08A) else Color(0xFFE0F2FE).copy(alpha = 0.85f),
                radius = (if (manualLocked) 2.4f else 1.8f) * ps,
                center = mouseAimScreenPos,
            )
            val tick = (if (manualLocked) 4.4f else 3.2f) * ps
            val tickCol = if (manualLocked) Color(0xFFFEF08A).copy(alpha = 0.90f) else Color(0xFF7DD3FC).copy(alpha = 0.55f)
            drawLine(tickCol, Offset(mx - cr - tick, my), Offset(mx - cr + tick * 0.45f, my), 1.4f * ps, StrokeCap.Round)
            drawLine(tickCol, Offset(mx + cr - tick * 0.45f, my), Offset(mx + cr + tick, my), 1.4f * ps, StrokeCap.Round)
            drawLine(tickCol, Offset(mx, my - cr - tick), Offset(mx, my - cr + tick * 0.45f), 1.4f * ps, StrokeCap.Round)
            drawLine(tickCol, Offset(mx, my + cr - tick * 0.45f), Offset(mx, my + cr + tick), 1.4f * ps, StrokeCap.Round)
        } else {
            engine.mouseAimActive = false
        }

        // Elite Champion Nameplates (viewport-culled, follows wall-climbing elevation)
        val eliteFontSp = with(density) { (u * 0.31f).toSp() }
        for (e in engine.enemies) {
            if (e.dead || !e.isElite || e.isBoss) continue
            if (e.x !in viewMinX..viewMaxX || e.z !in viewMinZ..viewMaxZ) continue
            val trait = e.eliteTrait ?: continue
            val r = e.def.radius * u * 1.24f
            val atkWave = sin(e.attackAnim * PI.toFloat())
            val moveHop = abs(sin(e.walkPhase)) * u * 0.13f * e.moveRatio.coerceAtMost(1.2f)
            val lungeX = sin(e.facing) * atkWave * r * 0.45f
            val lungeY = cos(e.facing) * atkWave * r * 0.28f
            val drawSx = sx(e.x, e.z) + lungeX
            val drawSy = sy(e.z) + lungeY - e.climbY * u * 0.94f
            val bodyY = drawSy - r * 0.58f - moveHop
            val bh = 5.8f * ps
            val hpBarTop = bodyY - r * 1.48f - bh - 4f * ps
            val pillH = u * 0.50f
            val pillBottom = hpBarTop - 4.5f * ps
            val label = "★ ${trait.title}"
            val c = Color(trait.colorHex).blendToward(Color(0xFFFFFFFF), 0.16f)
            val layout = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    color = c.copy(alpha = 0.96f),
                    fontSize = eliteFontSp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                ),
            )
            val pillW = layout.size.width + u * 0.42f
            val pillTop = pillBottom - pillH

            drawRoundRect(SoftInk.copy(alpha = 0.78f), Offset(drawSx - pillW / 2f, pillTop), Size(pillW, pillH), CornerRadius(pillH * 0.5f))
            drawRoundRect(c.copy(alpha = 0.45f), Offset(drawSx - pillW / 2f, pillTop), Size(pillW, pillH), CornerRadius(pillH * 0.5f), style = Stroke(1.0f * ps))
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    drawSx - layout.size.width * 0.5f,
                    pillTop + (pillH - layout.size.height) * 0.5f,
                ),
            )
        }

        // Floating Damage & Ability Callouts (constant-color TextStyle so TextMeasurer caches hits across frames!)
        val texts = engine.texts
        val startIdx = (texts.size - 42).coerceAtLeast(0)
        val textShadow = Shadow(
            color = Color(0xFF060A1B).copy(alpha = 0.88f),
            offset = Offset(1.1f * ps, 1.5f * ps),
            blurRadius = 2.0f * ps,
        )
        for (i in startIdx until texts.size) {
            val ft = texts[i]
            if (ft.x !in viewMinX..viewMaxX || ft.z !in viewMinZ..viewMaxZ) continue
            val ratio = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            if (ratio <= 0.02f) continue
            val alpha = (ratio * 1.15f).coerceIn(0f, 1f)
            val popScale = if (ratio > 0.84f) 1f + (ratio - 0.84f) * 1.15f else 1f
            val basePx = (ft.sizePx * ps * 0.72f).coerceIn(u * 0.30f, u * 0.64f)
            val quantizedSp = (with(density) { basePx.toSp().value } * 2f).roundToInt() * 0.5f
            val layout = textMeasurer.measure(
                text = ft.text,
                style = TextStyle(
                    color = Color(ft.colorHex),
                    fontSize = quantizedSp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.SansSerif,
                    shadow = textShadow,
                ),
            )
            val txPos = sx(ft.x, ft.z)
            val tyPos = sy(ft.z) - ft.y * u * 0.72f
            val topLeft = Offset(
                txPos - layout.size.width * 0.5f,
                tyPos - layout.size.height * 0.5f,
            )
            if (popScale > 1.01f) {
                withTransform({ scale(popScale, popScale, pivot = Offset(txPos, tyPos)) }) {
                    drawText(textLayoutResult = layout, topLeft = topLeft, alpha = alpha)
                }
            } else {
                drawText(textLayoutResult = layout, topLeft = topLeft, alpha = alpha)
            }
        }

        // World-space floating pill above the Center Spawn Portal + Off-screen Compass Arrow
        val navFontSp = with(density) { (u * 0.31f).toSp() }
        val enemiesAlive = engine.enemies.count { !it.dead } + engine.wavePendingSpawns

        fun drawWorldPill(wx: Float, wz: Float, liftU: Float, label: String, accent: Color) {
            val px = sx(wx, wz)
            val py = sy(wz) - liftU * u
            if (px < -100f || px > size.width + 100f || py < -60f || py > size.height + 60f) return
            val layout = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    color = accent,
                    fontSize = navFontSp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.SansSerif,
                ),
            )
            val padX = u * 0.42f
            val pillW = layout.size.width + padX * 2f
            val pillH = layout.size.height + u * 0.24f
            drawRoundRect(
                color = SoftInk.copy(alpha = 0.86f),
                topLeft = Offset(px - pillW * 0.5f, py - pillH * 0.5f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH * 0.5f),
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.85f),
                topLeft = Offset(px - pillW * 0.5f, py - pillH * 0.5f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH * 0.5f),
                style = Stroke(1.3f * ps),
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(px - layout.size.width * 0.5f, py - layout.size.height * 0.5f),
            )
        }

        // Center Spawn Portal floating sign
        val portalActive = engine.centerPortal.open && !portalLocked
        val onBossFinalWave = bossLocked && engine.stageWave == PlaygroundWorld.WAVES_PER_STAGE
        val portalLabel = when {
            onBossFinalWave -> "PORTAL • DEFEAT BOSS"
            portalActive -> "PORTAL → FLOOR ${engine.wave + 1}"
            else -> "WAVE ${engine.stageWave}/${PlaygroundWorld.WAVES_PER_STAGE} • $enemiesAlive LEFT"
        }
        val portalCol = when {
            onBossFinalWave -> Color(0xFFFF4D6D)
            portalActive -> Color(0xFF2CE8F5)
            else -> themeAccent.blendToward(Color.White, 0.25f)
        }
        drawWorldPill(0f, 0f, 2.95f, portalLabel, portalCol)

        // Off-screen directional waypoint arrow so the player can always locate the open Center Portal
        fun drawOffscreenWaypoint(wx: Float, wz: Float, tag: String, col: Color, edgeOffsetDp: Float = 0f) {
            val tx = sx(wx, wz)
            val ty = sy(wz)
            val edgeMargin = 48.dp.toPx()
            if (tx in edgeMargin..(size.width - edgeMargin) && ty in edgeMargin..(size.height - edgeMargin)) return
            val dx = tx - halfW
            val dy = ty - halfH
            val maxHalfX = (halfW - edgeMargin).coerceAtLeast(24f)
            val maxHalfY = (halfH - edgeMargin - 28.dp.toPx()).coerceAtLeast(24f)
            val scaleX = if (abs(dx) > 0.001f) maxHalfX / abs(dx) else Float.MAX_VALUE
            val scaleY = if (abs(dy) > 0.001f) maxHalfY / abs(dy) else Float.MAX_VALUE
            val t = scaleX.coerceAtMost(scaleY).coerceAtMost(1f)
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val spread = edgeOffsetDp * density.density
            val tangentX = -dy / dist
            val tangentY = dx / dist
            val ax = (halfW + dx * t + tangentX * spread).coerceIn(edgeMargin, size.width - edgeMargin)
            val ay = (halfH + dy * t + tangentY * spread).coerceIn(edgeMargin + 36.dp.toPx(), size.height - edgeMargin - 20.dp.toPx())
            val angleRad = atan2(dy, dx)
            val angleDeg = (angleRad * 180.0 / PI).toFloat()

            val badgeR = 13.dp.toPx()
            drawCircle(SoftInk.copy(alpha = 0.88f), radius = badgeR, center = Offset(ax, ay))
            drawCircle(col.copy(alpha = 0.90f), radius = badgeR, center = Offset(ax, ay), style = Stroke(2.dp.toPx()))
            withTransform({ rotate(angleDeg, Offset(ax, ay)) }) {
                arrowPath.reset()
                arrowPath.moveTo(ax + badgeR * 0.56f, ay)
                arrowPath.lineTo(ax - badgeR * 0.34f, ay - badgeR * 0.44f)
                arrowPath.lineTo(ax - badgeR * 0.14f, ay)
                arrowPath.lineTo(ax - badgeR * 0.34f, ay + badgeR * 0.44f)
                arrowPath.close()
                drawPath(arrowPath, col)
            }
            val lblLayout = textMeasurer.measure(
                text = tag,
                style = TextStyle(
                    color = col,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.SansSerif,
                ),
            )
            val lx = (ax - lblLayout.size.width * 0.5f).coerceIn(8f, (size.width - lblLayout.size.width - 8f).coerceAtLeast(8f))
            val ly = (ay + badgeR + 2.dp.toPx()).coerceAtMost(size.height - lblLayout.size.height - 6f)
            drawRoundRect(
                SoftInk.copy(alpha = 0.84f),
                Offset(lx - 4.dp.toPx(), ly - 1.dp.toPx()),
                Size(lblLayout.size.width + 8.dp.toPx(), lblLayout.size.height + 2.dp.toPx()),
                CornerRadius(6.dp.toPx()),
            )
            drawText(lblLayout, topLeft = Offset(lx, ly))
        }

        if (portalActive) {
            drawOffscreenWaypoint(0f, 0f, "PORTAL", Color(0xFF2CE8F5))
        }

        // When a wave is nearly cleared, guide the player to each remaining
        // enemy that has slipped outside the camera bounds. Small tangent
        // offsets keep multiple enemies in the same direction readable.
        if (enemiesAlive in 1..6) {
            val finalEnemies = engine.enemies
                .filter { !it.dead }
                .sortedBy { hypot(it.x - engine.playerX, it.z - engine.playerZ) }
                .take(6)
            finalEnemies.forEachIndexed { index, enemy ->
                val distance = hypot(enemy.x - engine.playerX, enemy.z - engine.playerZ).roundToInt()
                val kind = when {
                    enemy.isBoss -> "BOSS"
                    enemy.isElite -> "ELITE"
                    else -> "MOB"
                }
                val color = when {
                    enemy.isBoss -> Color(0xFFFF718B)
                    enemy.isElite -> enemy.eliteTrait?.colorHex?.let { Color(it) } ?: Color(0xFFFFC857)
                    else -> Color(0xFFFF8797)
                }
                val offset = (index - (finalEnemies.size - 1) * 0.5f) * 22f
                drawOffscreenWaypoint(enemy.x, enemy.z, "$kind ${distance}m", color, offset)
            }
        }
    }
}

@Composable
fun PlaygroundMinimap(
    engine: GameEngine,
    frameTick: Long,
    modifier: Modifier = Modifier,
) {
    PlaygroundMinimap(
        engine = engine,
        frameTickProvider = { frameTick },
        modifier = modifier,
    )
}

@Composable
fun PlaygroundMinimap(
    engine: GameEngine,
    frameTickProvider: () -> Long,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        @Suppress("UNUSED_EXPRESSION") frameTickProvider()
        val mapSize = size.minDimension
        val ms = (mapSize / 88f).coerceIn(0.85f, 3.0f)
        val viewHalf = PlaygroundWorld.currentArenaHalf()
        val worldSpan = viewHalf * 2f
        val s = mapSize / worldSpan
        val cr = CornerRadius(8f * ms)

        fun mapX(wx: Float) = (wx + viewHalf) * s
        fun mapY(wz: Float) = (wz + viewHalf) * s

        drawRoundRect(Color(0xFF0E1328).copy(alpha = 0.88f), Offset.Zero, Size(mapSize, mapSize), cr)

        for (b in PlaygroundWorld.biomePads) {
            drawRect(Color(b.floorHex).blendToward(DeepTwilight, 0.2f).copy(alpha = 0.90f), Offset(mapX(b.x - b.w / 2f), mapY(b.z - b.d / 2f)), Size((b.w * s).coerceAtLeast(1f), (b.d * s).coerceAtLeast(1f)))
            drawRect(Color(b.borderHex).copy(alpha = 0.42f), Offset(mapX(b.x - b.w / 2f), mapY(b.z - b.d / 2f)), Size((b.w * s).coerceAtLeast(1f), (b.d * s).coerceAtLeast(1f)), style = Stroke(0.7f * ms))
        }

        for (w in PlaygroundWorld.roomWalls) {
            drawRect(Color(0xFF94A3B8).copy(alpha = 0.78f), Offset(mapX(w.x - w.w / 2f), mapY(w.z - w.d / 2f)), Size((w.w * s).coerceAtLeast(0.8f * ms), (w.d * s).coerceAtLeast(0.8f * ms)))
        }
        for (tp in PlaygroundWorld.teleporters) {
            drawCircle(Color(tp.colorHex), radius = 1.6f * ms, center = Offset(mapX(tp.fromX), mapY(tp.fromZ)))
        }
        engine.shrine?.let { sh ->
            if (!sh.done) drawCircle(Color(0xFFFDE047), radius = 2.1f * ms, center = Offset(mapX(sh.x), mapY(sh.z)))
        }
        for (pk in engine.pickups) {
            if (pk.kind == PickupKind.RELIC) {
                val rx = mapX(pk.x); val ry = mapY(pk.z)
                drawCircle(Color(0xFFFBBF24).copy(alpha = 0.42f), radius = 3.1f * ms, center = Offset(rx, ry))
                drawCircle(Color(0xFFFEF08A), radius = 1.7f * ms, center = Offset(rx, ry))
            }
        }

        for (e in engine.enemies) {
            if (e.dead) continue
            when {
                e.isBoss -> drawCircle(Color(0xFFFB7185), radius = 2.8f * ms, center = Offset(mapX(e.x), mapY(e.z)))
                e.isGoblin -> {
                    drawCircle(Color(0xFFFACC15), radius = 2.1f * ms, center = Offset(mapX(e.x), mapY(e.z)))
                    drawCircle(Color.White, radius = 0.9f * ms, center = Offset(mapX(e.x), mapY(e.z)))
                }
                e.isElite -> drawCircle(Color(0xFFFBBF24), radius = 1.6f * ms, center = Offset(mapX(e.x), mapY(e.z)))
                else -> drawCircle(Color(0xFFF43F5E).copy(alpha = 0.72f), radius = 1.0f * ms, center = Offset(mapX(e.x), mapY(e.z)))
            }
        }

        val themeAccent = Color(engine.currentFloorTheme.accentHex)

        // Center Spawn Portal indicator on minimap (pulsing cyan when open!)
        val portalMx = mapX(0f)
        val portalMy = mapY(0f)
        val portalOpen = engine.centerPortal.open && !engine.isPortalLocked()
        val portalPulse = 0.85f + 0.15f * sin(engine.worldTime * 5f)
        drawCircle(
            color = (if (portalOpen) Color(0xFF2CE8F5) else themeAccent).copy(alpha = if (portalOpen) 0.45f else 0.25f),
            radius = (if (portalOpen) 4.2f else 2.6f) * ms * portalPulse,
            center = Offset(portalMx, portalMy),
        )
        drawCircle(
            color = if (portalOpen) Color(0xFF2CE8F5) else themeAccent,
            radius = (if (portalOpen) 2.2f else 1.5f) * ms,
            center = Offset(portalMx, portalMy),
            style = Stroke(1.1f * ms),
        )

        val px = mapX(engine.playerX)
        val py = mapY(engine.playerZ)
        drawCircle(Color(0xFF38BDF8).copy(alpha = 0.34f), radius = 3.8f * ms, center = Offset(px, py))
        drawCircle(Color(0xFF38BDF8), radius = 2.1f * ms, center = Offset(px, py))
        drawCircle(Color.White, radius = 0.95f * ms, center = Offset(px, py))

        drawRoundRect(themeAccent.copy(alpha = 0.65f), Offset.Zero, Size(mapSize, mapSize), cr, style = Stroke(1.4f * ms))
    }
}
