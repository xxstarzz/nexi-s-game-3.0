package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.HeroType
import com.example.game.RelicDef
import com.example.game.WeaponType
import com.example.game.drawWeaponArtwork
import com.example.game.weaponUiIconAngle
import kotlin.math.sin

import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.EvoGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.ObsidianVoid

private val InkDark = Color(0xFF0C0F21)

/**
 * Sleek dark-obsidian glass action button. Keeps the legacy [ComicButton] name
 * for compatibility while replacing chunky comic slabs with crisp hairline borders
 * and subtle luminous sheen.
 */
@Composable
fun ComicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AmberGold,
    shadowColor: Color = AmberGoldDark,
    contentColor: Color = ObsidianVoid,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    keyHint: String? = null,
    height: Dp = 46.dp,
    tag: String = "action_button",
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = 800f),
        label = "btn_scale",
    )
    val shape = RoundedCornerShape(12.dp)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(
            colors = listOf(
                lighten(containerColor, 0.14f),
                containerColor,
                shadowColor.copy(alpha = 0.95f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF1F273D), Color(0xFF171E30)),
        )
    }
    val borderColor = if (enabled) lighten(containerColor, 0.35f).copy(alpha = 0.65f) else GlassBorder
    val fg = if (enabled) contentColor else CreamMuted.copy(alpha = 0.5f)

    Box(
        modifier = modifier
            .testTag(tag)
            .scale(scale)
            .defaultMinSize(minHeight = 40.dp)
            .height(height)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .drawWithContent {
                drawContent()
                if (enabled) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.42f),
                                Color.Transparent,
                            ),
                        ),
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = 1.5f,
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(color = Color.White.copy(alpha = 0.22f)),
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (keyHint != null && enabled) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(fg.copy(alpha = 0.14f))
                        .border(0.8.dp, fg.copy(alpha = 0.28f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = keyHint,
                        color = fg.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    backgroundColor: Color = GlassPanel.copy(alpha = 0.84f),
    borderColor: Color = GlassBorder,
    borderWidth: Dp = 1.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, shape),
        contentAlignment = contentAlignment,
    ) {
        content()
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "icon_btn",
    sizeDp: Dp = 36.dp,
    iconSizeDp: Dp = 18.dp,
    activeBorder: Color = GlassBorder,
) {
    Box(
        modifier = modifier
            .size(sizeDp)
            .testTag(tag)
            .clip(RoundedCornerShape(10.dp))
            .background(GlassDeep.copy(alpha = 0.78f))
            .border(1.dp, activeBorder, RoundedCornerShape(10.dp))
            .clickable(
                indication = ripple(color = tint.copy(alpha = 0.25f)),
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSizeDp),
        )
    }
}

@Composable
fun KeycapBadge(
    key: String,
    modifier: Modifier = Modifier,
    accent: Color = CreamParchment,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(ObsidianVoid.copy(alpha = 0.86f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = key,
            color = accent.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun StatMeterBar(
    label: String,
    ratio: Float,
    color: Color,
    valueText: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = CreamMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.7.sp),
            )
            if (valueText != null) {
                Text(
                    text = valueText,
                    color = CreamParchment,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(ObsidianVoid.copy(alpha = 0.75f))
                .border(0.75.dp, GlassBorder, CircleShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(color.copy(alpha = 0.75f), lighten(color, 0.2f)),
                        ),
                    ),
            )
        }
    }
}

@Composable
fun LevelPips(
    level: Int,
    maxLevel: Int = 5,
    activeColor: Color,
    isEvolved: Boolean = false,
    modifier: Modifier = Modifier,
    pipSize: Dp = 4.dp,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isEvolved) {
            Box(
                modifier = Modifier
                    .height(pipSize)
                    .width((pipSize * maxLevel) + (2.dp * (maxLevel - 1)))
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(EvoGold, Color(0xFFFF5C8A), EvoGold),
                        ),
                    ),
            )
        } else {
            for (i in 1..maxLevel) {
                Box(
                    modifier = Modifier
                        .size(pipSize)
                        .clip(CircleShape)
                        .background(
                            if (i <= level) activeColor else Color.White.copy(alpha = 0.16f),
                        ),
                )
            }
        }
    }
}

@Composable
fun HeroAvatarCanvas(
    hero: HeroType,
    modifier: Modifier = Modifier.size(48.dp),
    showPedestalGlow: Boolean = true,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f - size.minDimension * 0.06f
        val r = size.minDimension * 0.25f
        val body = Color(hero.bodyColor)
        val shade = Color(hero.shadeColor)
        val highlight = lighten(body, 0.4f)
        val accent = Color(hero.accentColor)
        val outline = Color(0xFF0A0F1F)

        if (showPedestalGlow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(body.copy(alpha = 0.34f), accent.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(cx, cy + r * 0.5f),
                    radius = r * 1.85f,
                ),
                radius = r * 1.85f,
                center = Offset(cx, cy + r * 0.5f),
            )
        }

        val bodyBrush = Brush.radialGradient(
            colors = listOf(highlight, body, shade),
            center = Offset(cx - r * 0.28f, cy - r * 0.35f),
            radius = r * 1.55f,
        )
        val strokeW = (size.minDimension * 0.032f).coerceIn(1.3f, 2.8f)

        // Full-body legs, boots, torso, belt & gloved hands behind/below hero head
        val torsoTop = cy + r * 0.62f
        val torsoH = r * 0.96f
        val torsoW = r * 1.38f
        val legTop = torsoTop + torsoH - r * 0.10f
        val bootY = legTop + r * 0.44f
        // Legs
        drawLine(outline, Offset(cx - r * 0.34f, legTop), Offset(cx - r * 0.42f, bootY), strokeW * 2.5f, StrokeCap.Round)
        drawLine(outline, Offset(cx + r * 0.34f, legTop), Offset(cx + r * 0.42f, bootY), strokeW * 2.5f, StrokeCap.Round)
        drawLine(shade, Offset(cx - r * 0.34f, legTop), Offset(cx - r * 0.42f, bootY), strokeW * 1.6f, StrokeCap.Round)
        drawLine(shade, Offset(cx + r * 0.34f, legTop), Offset(cx + r * 0.42f, bootY), strokeW * 1.6f, StrokeCap.Round)
        // Boots
        drawRoundRect(outline, Offset(cx - r * 0.66f, bootY - r * 0.08f), Size(r * 0.46f, r * 0.26f), CornerRadius(r * 0.12f))
        drawRoundRect(outline, Offset(cx + r * 0.20f, bootY - r * 0.08f), Size(r * 0.46f, r * 0.26f), CornerRadius(r * 0.12f))
        drawLine(accent, Offset(cx - r * 0.56f, bootY - r * 0.03f), Offset(cx - r * 0.30f, bootY - r * 0.03f), strokeW * 0.6f, StrokeCap.Round)
        drawLine(accent, Offset(cx + r * 0.30f, bootY - r * 0.03f), Offset(cx + r * 0.56f, bootY - r * 0.03f), strokeW * 0.6f, StrokeCap.Round)
        // Arms & gloved hands
        val lShoulder = Offset(cx - torsoW * 0.48f, torsoTop + r * 0.22f)
        val rShoulder = Offset(cx + torsoW * 0.48f, torsoTop + r * 0.22f)
        val lHand = Offset(cx - r * 1.12f, torsoTop + r * 0.62f)
        val rHand = Offset(cx + r * 1.12f, torsoTop + r * 0.44f)
        drawLine(outline, lShoulder, lHand, strokeW * 2.4f, StrokeCap.Round)
        drawLine(outline, rShoulder, rHand, strokeW * 2.4f, StrokeCap.Round)
        drawLine(body, lShoulder, lHand, strokeW * 1.5f, StrokeCap.Round)
        drawLine(body, rShoulder, rHand, strokeW * 1.5f, StrokeCap.Round)
        drawCircle(highlight, radius = r * 0.26f, center = lHand)
        drawCircle(outline, radius = r * 0.26f, center = lHand, style = Stroke(strokeW * 0.7f))
        drawCircle(highlight, radius = r * 0.26f, center = rHand)
        drawCircle(outline, radius = r * 0.26f, center = rHand, style = Stroke(strokeW * 0.7f))
        // Torso & belt
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(highlight, body, shade), torsoTop, torsoTop + torsoH),
            topLeft = Offset(cx - torsoW / 2f, torsoTop),
            size = Size(torsoW, torsoH),
            cornerRadius = CornerRadius(r * 0.30f),
        )
        drawRoundRect(outline, Offset(cx - torsoW / 2f, torsoTop), Size(torsoW, torsoH), CornerRadius(r * 0.30f), style = Stroke(strokeW * 0.85f))
        drawRoundRect(outline, Offset(cx - torsoW * 0.48f, torsoTop + torsoH - r * 0.24f), Size(torsoW * 0.96f, r * 0.18f), CornerRadius(r * 0.08f))
        drawRoundRect(accent, Offset(cx - r * 0.18f, torsoTop + torsoH - r * 0.27f), Size(r * 0.36f, r * 0.24f), CornerRadius(r * 0.07f))

        when (hero.avatarStyle) {
            "nexi" -> {
                val hoodBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF334982), Color(0xFF111A36)),
                    startY = cy - r * 0.95f,
                    endY = cy + r * 0.85f,
                )
                val finL = Path().apply {
                    moveTo(cx - r * 0.72f, cy - r * 0.62f)
                    lineTo(cx - r * 1.18f, cy - r * 1.44f)
                    lineTo(cx - r * 0.20f, cy - r * 0.78f)
                    close()
                }
                val finR = Path().apply {
                    moveTo(cx + r * 0.72f, cy - r * 0.62f)
                    lineTo(cx + r * 1.18f, cy - r * 1.44f)
                    lineTo(cx + r * 0.20f, cy - r * 0.78f)
                    close()
                }
                drawPath(finL, Color(0xFFFFC247))
                drawPath(finL, outline, style = Stroke(strokeW * 0.65f))
                drawPath(finR, Color(0xFFFFC247))
                drawPath(finR, outline, style = Stroke(strokeW * 0.65f))

                // Flowing cyan & gold scarf collar
                drawRoundRect(accent.copy(alpha = 0.85f), Offset(cx - r * 0.86f, cy + r * 0.56f), Size(r * 1.72f, r * 0.34f), CornerRadius(r * 0.16f))
                drawLine(Color(0xFFFFD166), Offset(cx - r * 0.70f, cy + r * 0.73f), Offset(cx + r * 0.70f, cy + r * 0.73f), strokeW * 0.9f, StrokeCap.Round)

                drawRoundRect(hoodBrush, Offset(cx - r * 0.94f, cy - r * 0.88f), Size(r * 1.88f, r * 1.56f), CornerRadius(r * 0.58f))
                drawRoundRect(accent, Offset(cx - r * 0.94f, cy - r * 0.88f), Size(r * 1.88f, r * 1.56f), CornerRadius(r * 0.58f), style = Stroke(strokeW))

                // Dark visor slit
                drawRoundRect(Color(0xFF070C1A), Offset(cx - r * 0.74f, cy - r * 0.34f), Size(r * 1.48f, r * 0.56f), CornerRadius(r * 0.18f))
            }

            "spud" -> {
                drawOval(bodyBrush, Offset(cx - r, cy - r * 0.85f), Size(r * 2f, r * 1.72f))
                drawOval(outline, Offset(cx - r, cy - r * 0.85f), Size(r * 2f, r * 1.72f), style = Stroke(strokeW))
                drawRoundRect(accent, Offset(cx - r * 0.96f, cy - r * 0.42f), Size(r * 1.92f, r * 0.34f), CornerRadius(6f))
                drawRoundRect(outline, Offset(cx - r * 0.96f, cy - r * 0.42f), Size(r * 1.92f, r * 0.34f), CornerRadius(6f), style = Stroke(strokeW * 0.65f))
                val leaf = Path().apply {
                    moveTo(cx, cy - r * 0.82f)
                    quadraticTo(cx + r * 0.65f, cy - r * 1.48f, cx + r * 0.25f, cy - r * 1.55f)
                    quadraticTo(cx - r * 0.22f, cy - r * 1.22f, cx, cy - r * 0.82f)
                }
                drawPath(leaf, Color(0xFF4ADE80))
                drawPath(leaf, outline, style = Stroke(strokeW * 0.65f))
            }

            "skull" -> {
                drawRoundRect(shade, Offset(cx - r * 0.56f, cy + r * 0.40f), Size(r * 1.12f, r * 0.48f), CornerRadius(6f))
                drawRoundRect(outline, Offset(cx - r * 0.56f, cy + r * 0.40f), Size(r * 1.12f, r * 0.48f), CornerRadius(6f), style = Stroke(strokeW * 0.7f))
                drawCircle(bodyBrush, radius = r * 0.94f, center = Offset(cx, cy - r * 0.1f))
                drawCircle(outline, radius = r * 0.94f, center = Offset(cx, cy - r * 0.1f), style = Stroke(strokeW))
                drawRoundRect(accent, Offset(cx - r * 0.9f, cy - r * 0.54f), Size(r * 1.8f, r * 0.32f), CornerRadius(5f))
                drawRoundRect(outline, Offset(cx - r * 0.9f, cy - r * 0.54f), Size(r * 1.8f, r * 0.32f), CornerRadius(5f), style = Stroke(strokeW * 0.65f))
            }

            "knight" -> {
                drawRoundRect(bodyBrush, Offset(cx - r, cy - r * 0.96f), Size(r * 2f, r * 1.92f), CornerRadius(r * 0.3f))
                drawRoundRect(shade, Offset(cx - r * 0.85f, cy + r * 0.26f), Size(r * 1.7f, r * 0.68f), CornerRadius(r * 0.2f))
                drawRoundRect(outline, Offset(cx - r, cy - r * 0.96f), Size(r * 2f, r * 1.92f), CornerRadius(r * 0.3f), style = Stroke(strokeW))
                drawRoundRect(accent, Offset(cx - r * 0.94f, cy - r * 0.66f), Size(r * 1.88f, r * 0.3f), CornerRadius(4f))
                drawCircle(accent, radius = r * 0.18f, center = Offset(cx, cy + r * 0.60f))
            }

            "fox" -> {
                val lEar = Path().apply {
                    moveTo(cx - r * 0.85f, cy - r * 0.45f)
                    lineTo(cx - r * 0.6f, cy - r * 1.48f)
                    lineTo(cx - r * 0.1f, cy - r * 0.8f)
                    close()
                }
                val rEar = Path().apply {
                    moveTo(cx + r * 0.85f, cy - r * 0.45f)
                    lineTo(cx + r * 0.6f, cy - r * 1.48f)
                    lineTo(cx + r * 0.1f, cy - r * 0.8f)
                    close()
                }
                drawPath(lEar, body); drawPath(lEar, outline, style = Stroke(strokeW * 0.85f))
                drawPath(rEar, body); drawPath(rEar, outline, style = Stroke(strokeW * 0.85f))
                drawOval(bodyBrush, Offset(cx - r * 0.95f, cy - r * 0.82f), Size(r * 1.9f, r * 1.65f))
                drawOval(outline, Offset(cx - r * 0.95f, cy - r * 0.82f), Size(r * 1.9f, r * 1.65f), style = Stroke(strokeW))
                drawOval(accent, Offset(cx - r * 0.56f, cy + r * 0.08f), Size(r * 1.12f, r * 0.56f))
                drawCircle(outline, radius = r * 0.12f, center = Offset(cx, cy + r * 0.22f))
            }

            "hood" -> {
                val cape = Path().apply {
                    moveTo(cx - r * 1.18f, cy - r * 0.96f)
                    lineTo(cx, cy - r * 0.4f)
                    lineTo(cx + r * 1.18f, cy - r * 0.96f)
                    lineTo(cx + r * 0.95f, cy + r * 0.92f)
                    lineTo(cx - r * 0.95f, cy + r * 0.92f)
                    close()
                }
                drawPath(cape, shade)
                drawPath(cape, accent.copy(alpha = 0.85f), style = Stroke(strokeW * 0.8f))
                drawRoundRect(bodyBrush, Offset(cx - r * 0.86f, cy - r * 0.82f), Size(r * 1.72f, r * 1.66f), CornerRadius(r * 0.72f))
                drawRoundRect(outline, Offset(cx - r * 0.86f, cy - r * 0.82f), Size(r * 1.72f, r * 1.66f), CornerRadius(r * 0.72f), style = Stroke(strokeW))
                drawRoundRect(Color(0xFF1F1635), Offset(cx - r * 0.62f, cy - r * 0.36f), Size(r * 1.24f, r * 0.44f), CornerRadius(8f))
            }

            "winged" -> {
                val lWing = Path().apply {
                    moveTo(cx - r * 0.6f, cy - r * 0.1f)
                    lineTo(cx - r * 1.48f, cy - r * 0.85f)
                    lineTo(cx - r * 1.25f, cy + r * 0.2f)
                    close()
                }
                val rWing = Path().apply {
                    moveTo(cx + r * 0.6f, cy - r * 0.1f)
                    lineTo(cx + r * 1.48f, cy - r * 0.85f)
                    lineTo(cx + r * 1.25f, cy + r * 0.2f)
                    close()
                }
                drawPath(lWing, accent); drawPath(lWing, InkDark, style = Stroke(2f))
                drawPath(rWing, accent); drawPath(rWing, InkDark, style = Stroke(2f))
                drawCircle(bodyBrush, radius = r * 0.92f, center = Offset(cx, cy))
                drawCircle(InkDark, radius = r * 0.92f, center = Offset(cx, cy), style = Stroke(2.8f))
                drawOval(accent, Offset(cx - r * 0.62f, cy - r * 1.28f), Size(r * 1.24f, r * 0.28f), style = Stroke(3f))
            }

            "mage" -> {
                drawRoundRect(bodyBrush, Offset(cx - r * 0.9f, cy - r * 0.7f), Size(r * 1.8f, r * 1.55f), CornerRadius(r * 0.5f))
                drawRoundRect(InkDark, Offset(cx - r * 0.9f, cy - r * 0.7f), Size(r * 1.8f, r * 1.55f), CornerRadius(r * 0.5f), style = Stroke(2.8f))
                val hat = Path().apply {
                    moveTo(cx - r * 1.15f, cy - r * 0.58f)
                    lineTo(cx, cy - r * 1.72f)
                    lineTo(cx + r * 1.15f, cy - r * 0.58f)
                    close()
                }
                drawPath(hat, shade); drawPath(hat, InkDark, style = Stroke(2.2f))
                drawOval(accent, Offset(cx - r * 1.1f, cy - r * 0.72f), Size(r * 2.2f, r * 0.30f))
            }

            "crown" -> {
                drawRoundRect(bodyBrush, Offset(cx - r * 0.92f, cy - r * 0.78f), Size(r * 1.84f, r * 1.66f), CornerRadius(r * 0.45f))
                drawRoundRect(InkDark, Offset(cx - r * 0.92f, cy - r * 0.78f), Size(r * 1.84f, r * 1.66f), CornerRadius(r * 0.45f), style = Stroke(2.8f))
                val crown = Path().apply {
                    moveTo(cx - r * 0.80f, cy - r * 0.70f)
                    lineTo(cx - r * 0.65f, cy - r * 1.45f)
                    lineTo(cx - r * 0.25f, cy - r * 0.98f)
                    lineTo(cx, cy - r * 1.56f)
                    lineTo(cx + r * 0.25f, cy - r * 0.98f)
                    lineTo(cx + r * 0.65f, cy - r * 1.45f)
                    lineTo(cx + r * 0.80f, cy - r * 0.70f)
                    close()
                }
                drawPath(crown, accent); drawPath(crown, InkDark, style = Stroke(2.2f))
            }

            "crystal" -> {
                val gem = Path().apply {
                    moveTo(cx, cy - r * 1.32f)
                    lineTo(cx + r * 0.98f, cy - r * 0.22f)
                    lineTo(cx + r * 0.66f, cy + r * 0.86f)
                    lineTo(cx - r * 0.66f, cy + r * 0.86f)
                    lineTo(cx - r * 0.98f, cy - r * 0.22f)
                    close()
                }
                drawPath(gem, bodyBrush); drawPath(gem, InkDark, style = Stroke(2.8f))
                drawCircle(accent, radius = r * 0.22f, center = Offset(cx, cy - r * 0.72f))
            }

            else -> { // "horned"
                val lHorn = Path().apply {
                    moveTo(cx - r * 0.72f, cy - r * 0.62f)
                    lineTo(cx - r * 1.24f, cy - r * 1.52f)
                    lineTo(cx - r * 0.24f, cy - r * 0.82f)
                    close()
                }
                val rHorn = Path().apply {
                    moveTo(cx + r * 0.72f, cy - r * 0.62f)
                    lineTo(cx + r * 1.24f, cy - r * 1.52f)
                    lineTo(cx + r * 0.24f, cy - r * 0.82f)
                    close()
                }
                drawPath(lHorn, accent); drawPath(lHorn, InkDark, style = Stroke(2f))
                drawPath(rHorn, accent); drawPath(rHorn, InkDark, style = Stroke(2f))
                drawRoundRect(bodyBrush, Offset(cx - r * 0.92f, cy - r * 0.78f), Size(r * 1.84f, r * 1.66f), CornerRadius(r * 0.45f))
                drawRoundRect(InkDark, Offset(cx - r * 0.92f, cy - r * 0.78f), Size(r * 1.84f, r * 1.66f), CornerRadius(r * 0.45f), style = Stroke(2.8f))
            }
        }

        val glowingEyes = hero.avatarStyle == "hood" || hero.avatarStyle == "horned" || hero.avatarStyle == "nexi"
        val eyeColor = if (glowingEyes) accent else Color(0xFF0A0D1C)
        drawCircle(eyeColor, radius = r * 0.17f, center = Offset(cx - r * 0.3f, cy - r * 0.06f))
        drawCircle(eyeColor, radius = r * 0.17f, center = Offset(cx + r * 0.3f, cy - r * 0.06f))
        if (!glowingEyes) {
            drawCircle(Color.White, radius = r * 0.065f, center = Offset(cx - r * 0.34f, cy - r * 0.11f))
            drawCircle(Color.White, radius = r * 0.065f, center = Offset(cx + r * 0.26f, cy - r * 0.11f))
        }
    }
}

@Composable
fun WeaponIconCanvas(
    type: WeaponType,
    modifier: Modifier = Modifier,
    isEvolved: Boolean = false,
    animate: Boolean = false,
    swingPulse: Float = 0f,
) {
    val animTime = if (animate || isEvolved) {
        val transition = rememberInfiniteTransition(label = "weapon_icon_${type.name}")
        val t by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.2831855f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "weapon_phase",
        )
        t
    } else {
        0f
    }
    val swingAnim by animateFloatAsState(
        targetValue = swingPulse.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 520f),
        label = "weapon_swing_pop",
    )
    val baseAngle = weaponUiIconAngle(type)
    val liveAngle = if (animate || isEvolved) baseAngle + sin(animTime * 2f) * 4.5f else baseAngle

    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val u = minDim * 0.68f
        val pop = 1f + swingAnim * 0.16f + if (animate || isEvolved) sin(animTime) * 0.03f else 0f
        drawWeaponArtwork(
            type = type,
            cx = size.width / 2f,
            cy = size.height / 2f,
            u = u * pop,
            deg = liveAngle - swingAnim * 18f,
            worldTime = animTime * 1.4f,
            punch = swingAnim,
            chargeRatio = if (animate) 0.5f + 0.5f * sin(animTime * 2f) else 0.5f,
            isUiIcon = true,
            isEvolved = isEvolved,
        )
    }
}

@Composable
fun WeaponGlyphBadge(
    type: WeaponType,
    borderColor: Color,
    modifier: Modifier = Modifier.size(40.dp),
    level: Int = 0,
    isEvolved: Boolean = false,
    animate: Boolean = false,
    swingPulse: Float = 0f,
) {
    val accent = if (isEvolved) EvoGold else Color(type.accentHex)
    val effectiveBorder = if (isEvolved) EvoGold else borderColor.copy(alpha = 0.85f)
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (isEvolved) {
                        listOf(EvoGold.copy(alpha = 0.28f), Color(0xFF2E1028).copy(alpha = 0.9f))
                    } else {
                        listOf(accent.copy(alpha = 0.18f), GlassDeep.copy(alpha = 0.92f))
                    },
                ),
            )
            .border(if (isEvolved) 1.5.dp else 1.dp, effectiveBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        WeaponIconCanvas(
            type = type,
            modifier = Modifier
                .fillMaxSize(0.76f)
                .padding(bottom = if (level > 0 && !isEvolved) 3.dp else 0.dp),
            isEvolved = isEvolved,
            animate = animate,
            swingPulse = swingPulse,
        )
        if (isEvolved) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(EvoGold),
            )
        } else if (level > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
            ) {
                LevelPips(level = level, maxLevel = 5, activeColor = accent, pipSize = 3.dp)
            }
        }
    }
}

fun upgradeIcon(key: String): ImageVector = when (key.lowercase()) {
    "heart", "heal", "vitality", "hp" -> Icons.Rounded.Favorite
    "hammer", "might", "dmg", "glove", "titan" -> Icons.Rounded.Hardware
    "bolt", "cd", "cooldown", "storm", "lightning" -> Icons.Rounded.Bolt
    "speed", "boot", "haste", "atkspd", "swift", "spd" -> Icons.Rounded.Speed
    "star", "luck", "clover" -> Icons.Rounded.Star
    "shield", "armor" -> Icons.Rounded.Shield
    "wave", "kb", "knockback" -> Icons.Rounded.Waves
    "target", "area", "aoe", "crit", "lens" -> Icons.Rounded.MyLocation
    "magnet", "xp" -> Icons.Rounded.AutoAwesome
    "boomerang", "agility" -> Icons.Rounded.Loop
    "snowflake", "frost" -> Icons.Rounded.AcUnit
    "hourglass", "chrono" -> Icons.Rounded.HourglassBottom
    "crown", "evo", "evolution" -> Icons.Rounded.WorkspacePremium
    "phoenix", "ember" -> Icons.Rounded.Whatshot
    "fire", "inferno" -> Icons.Rounded.LocalFireDepartment
    "fang", "pierce" -> Icons.Rounded.Bolt
    "run", "movespd" -> Icons.Rounded.DirectionsRun
    "poison", "venom" -> Icons.Rounded.Science
    "prism", "mirror", "diamond" -> Icons.Rounded.Diamond
    "drum", "war" -> Icons.Rounded.MusicNote
    "aegis" -> Icons.Rounded.Security
    "gravity" -> Icons.Rounded.BlurOn
    "book", "tome" -> Icons.Rounded.MenuBook
    "medkit", "regen" -> Icons.Rounded.MedicalServices
    "dice", "gold" -> Icons.Rounded.Casino
    "sun", "solar" -> Icons.Rounded.WbSunny
    "saw", "orbit" -> Icons.Rounded.Settings
    else -> Icons.Rounded.AutoAwesome
}

@Composable
fun RelicBadge(
    relic: RelicDef,
    modifier: Modifier = Modifier.size(28.dp),
    iconSize: Dp = 15.dp,
) {
    val accent = Color(relic.colorHex)
    Box(
        modifier = modifier
            .testTag("relic_badge_${relic.id}")
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = upgradeIcon(relic.iconKey),
            contentDescription = "${relic.name}: ${relic.desc}",
            tint = accent,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun RarityPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(0.9.dp, color.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = lighten(color, 0.2f),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            ),
            maxLines = 1,
        )
    }
}

internal fun lighten(color: Color, amount: Float): Color = Color(
    red = (color.red + (1f - color.red) * amount).coerceIn(0f, 1f),
    green = (color.green + (1f - color.green) * amount).coerceIn(0f, 1f),
    blue = (color.blue + (1f - color.blue) * amount).coerceIn(0f, 1f),
    alpha = color.alpha,
)
