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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val RigInk = Color(0xFF171D2A)

private fun Color.rigShade(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

private fun Color.rigTint(amount: Float): Color = Color(
    red = (red + (1f - red) * amount).coerceIn(0f, 1f),
    green = (green + (1f - green) * amount).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
    alpha = alpha,
)

/**
 * Full articulated pose snapshot computed once per hero frame so legs, torso,
 * arms, hands, and VFX all agree seamlessly across idle, run, dash, melee,
 * shoot, cast, and signature ability states.
 */
internal data class HeroRigPose(
    val leftHip: Offset,
    val leftKnee: Offset,
    val leftFoot: Offset,
    val rightHip: Offset,
    val rightKnee: Offset,
    val rightFoot: Offset,
    val leftShoulder: Offset,
    val leftElbow: Offset,
    val leftHand: Offset,
    val rightShoulder: Offset,
    val rightElbow: Offset,
    val rightHand: Offset,
    val headShiftX: Float,
    val headShiftY: Float,
    val torsoLeanDeg: Float,
    val muzzlePos: Offset?,
    val castOrbLeft: Offset?,
    val castOrbRight: Offset?,
    val leftArmInFront: Boolean,
    val rightArmInFront: Boolean,
    val footPitchLeft: Float,
    val footPitchRight: Float,
    val heldWeaponUseRight: Boolean,
    val heldWeaponDeg: Float,
)

/** Computes articulated 2-segment limb targets for every action state. */
internal fun computeHeroRigPose(
    engine: GameEngine,
    drawX: Float,
    torsoY: Float,
    u: Float,
    facingX: Float,
): HeroRigPose {
    val move = engine.playerMoveBlend.coerceIn(0f, 1f)
    val phase = engine.walkPhase
    val atk = engine.playerAttackTimer.coerceIn(0f, 1f)
    val atkWave = sin(atk * PI.toFloat())
    val slam = engine.playerSlamAnim.coerceIn(0f, 1f)
    val slamWave = sin(slam * PI.toFloat())
    val recoil = engine.heroRecoilAnim.coerceIn(0f, 1f)
    val cast = engine.heroCastAnim.coerceIn(0f, 1f)
    val dashing = engine.dashTimer > 0f
    val aim = engine.playerAttackAngle
    val aimX = sin(aim)
    val aimY = cos(aim) * 0.68f
    val swingSign = engine.heroSwingSign
    val breath = sin(engine.worldTime * 3.8f) * u * 0.03f * (1f - move)

    val pelvicList = sin(phase) * u * 0.035f * move
    val hipY = torsoY + u * 0.34f
    val shoulderY = torsoY - u * 0.04f + breath
    val leftHip = Offset(drawX - u * 0.22f, hipY - pelvicList)
    val rightHip = Offset(drawX + u * 0.22f, hipY + pelvicList)
    val leftShoulder = Offset(drawX - u * 0.44f, shoulderY)
    val rightShoulder = Offset(drawX + u * 0.44f, shoulderY)

    // ---- Legs & Feet ----
    val leftKnee: Offset
    val leftFoot: Offset
    val rightKnee: Offset
    val rightFoot: Offset
    val footPitchL: Float
    val footPitchR: Float

    when {
        dashing -> {
            val ddx = engine.dashDirX
            val ddz = engine.dashDirZ * 0.55f
            // Front knee tucked high forward, trailing leg stretched sharply back
            leftKnee = Offset(leftHip.x + ddx * u * 0.34f, leftHip.y + ddz * u * 0.16f + u * 0.14f)
            leftFoot = Offset(leftKnee.x - ddx * u * 0.12f, leftKnee.y + u * 0.28f)
            rightKnee = Offset(rightHip.x - ddx * u * 0.30f, rightHip.y - ddz * u * 0.10f + u * 0.20f)
            rightFoot = Offset(rightKnee.x - ddx * u * 0.36f, rightKnee.y + u * 0.16f)
            footPitchL = -ddx * 18f
            footPitchR = -ddx * 32f
        }

        slam > 0.25f -> {
            // Heroic aerial tuck before slamming down wide
            val spread = if (slam > 0.62f) 0.18f else 0.34f
            val lift = slamWave * u * 0.18f
            leftKnee = Offset(leftHip.x - u * spread * 1.15f, leftHip.y + u * 0.24f - lift)
            leftFoot = Offset(leftHip.x - u * spread, leftHip.y + u * 0.50f - lift * 0.6f)
            rightKnee = Offset(rightHip.x + u * spread * 1.15f, rightHip.y + u * 0.24f - lift)
            rightFoot = Offset(rightHip.x + u * spread, rightHip.y + u * 0.50f - lift * 0.6f)
            footPitchL = -10f
            footPitchR = 10f
        }

        atk > 0.15f && (engine.heroAction == HeroAction.MELEE || engine.heroAction == HeroAction.SHOOT) -> {
            // Staggered combat lunge / recoil brace stance
            val lunge = if (engine.heroAction == HeroAction.MELEE) atkWave * 0.30f else recoil * 0.16f
            leftKnee = Offset(leftHip.x - u * 0.14f + aimX * u * 0.18f * lunge, leftHip.y + u * 0.28f)
            leftFoot = Offset(leftHip.x - u * 0.22f + aimX * u * 0.34f * lunge, leftHip.y + u * 0.56f + aimY * u * 0.16f * lunge)
            rightKnee = Offset(rightHip.x + u * 0.16f - aimX * u * 0.16f * lunge, rightHip.y + u * 0.28f)
            rightFoot = Offset(rightHip.x + u * 0.22f - aimX * u * 0.30f * lunge, rightHip.y + u * 0.56f - aimY * u * 0.14f * lunge)
            footPitchL = aimX * 14f
            footPitchR = aimX * 8f
        }

        else -> {
            // Crisp running stride with knee bend, stance cushioning & foot lift (blends smoothly to idle)
            val strideX = sin(phase) * u * 0.38f * move
            val strideY = sin(phase) * u * 0.08f * move
            val lLift = (-cos(phase)).coerceAtLeast(0f) * u * 0.26f * move
            val rLift = (cos(phase)).coerceAtLeast(0f) * u * 0.26f * move
            val stanceBendL = (cos(phase)).coerceAtLeast(0f) * u * 0.05f * move
            val stanceBendR = (-cos(phase)).coerceAtLeast(0f) * u * 0.05f * move
            val idleStance = (1f - move) * u * 0.07f
            leftKnee = Offset(
                leftHip.x + strideX * 0.55f - idleStance + facingX * u * 0.04f,
                leftHip.y + u * 0.29f - lLift * 0.7f + stanceBendL * 0.6f,
            )
            leftFoot = Offset(
                leftHip.x + strideX - idleStance,
                leftHip.y + u * 0.56f - lLift + strideY,
            )
            rightKnee = Offset(
                rightHip.x - strideX * 0.55f + idleStance + facingX * u * 0.04f,
                rightHip.y + u * 0.29f - rLift * 0.7f + stanceBendR * 0.6f,
            )
            rightFoot = Offset(
                rightHip.x - strideX + idleStance,
                rightHip.y + u * 0.56f - rLift - strideY,
            )
            // Articulated foot pitch: push-off angle -> swing -> flat plant
            footPitchL = (sin(phase) * 20f - lLift / (u * 0.26f + 0.001f) * 12f) * move
            footPitchR = (-sin(phase) * 20f - rLift / (u * 0.26f + 0.001f) * 12f) * move
        }
    }

    // ---- Arms & Hands ----
    var leftElbow: Offset
    var leftHand: Offset
    var rightElbow: Offset
    var rightHand: Offset
    var muzzlePos: Offset? = null
    var castOrbLeft: Offset? = null
    var castOrbRight: Offset? = null
    var leftInFront = false
    var rightInFront = true
    var torsoLeanDeg = facingX * (9f + 6f * move) * move
    var heldUseRight = facingX >= -0.1f
    val aimDeg = aim * 180f / PI.toFloat()
    var heldWeaponDeg = if (heldUseRight) 42f else -42f

    when {
        dashing -> {
            // Swept-back high-velocity ninja sprint pose
            val backX = -engine.dashDirX
            val backY = -engine.dashDirZ * 0.55f
            leftElbow = Offset(leftShoulder.x + backX * u * 0.30f - u * 0.14f, leftShoulder.y + backY * u * 0.14f + u * 0.12f)
            leftHand = Offset(leftElbow.x + backX * u * 0.32f - u * 0.12f, leftElbow.y + backY * u * 0.14f - u * 0.04f)
            rightElbow = Offset(rightShoulder.x + backX * u * 0.30f + u * 0.14f, rightShoulder.y + backY * u * 0.14f + u * 0.12f)
            rightHand = Offset(rightElbow.x + backX * u * 0.32f + u * 0.12f, rightElbow.y + backY * u * 0.14f - u * 0.04f)
            torsoLeanDeg = engine.dashDirX * 22f
            leftInFront = engine.dashDirX < 0f
            rightInFront = engine.dashDirX >= 0f
            heldUseRight = engine.dashDirX >= 0f
            heldWeaponDeg = -engine.dashDirX * 72f
        }

        slam > 0.05f || (engine.heroAction == HeroAction.ABILITY && cast > 0.1f) -> {
            // Dramatic ability cast -> slam down pose
            val rise = if (slam > 0.56f) 1f else (slam / 0.56f).coerceIn(0f, 1f)
            val armY = if (slam > 0.55f) -u * 0.66f else u * (0.28f - rise * 0.54f)
            leftElbow = Offset(leftShoulder.x - u * 0.34f, leftShoulder.y + armY * 0.55f)
            leftHand = Offset(leftShoulder.x - u * 0.48f, leftShoulder.y + armY)
            rightElbow = Offset(rightShoulder.x + u * 0.34f, rightShoulder.y + armY * 0.55f)
            rightHand = Offset(rightShoulder.x + u * 0.48f, rightShoulder.y + armY)
            castOrbLeft = leftHand
            castOrbRight = rightHand
            torsoLeanDeg = facingX * 6f
            leftInFront = true
            rightInFront = true
            heldUseRight = true
            heldWeaponDeg = if (slam > 0.55f) 18f else 115f
        }

        engine.heroAction == HeroAction.SHOOT && (atk > 0.08f || recoil > 0.05f) -> {
            // Crisp aimed shooting / javelin thrust stance with recoil or forward lunge
            val primaryType = engine.weapons.firstOrNull()?.type
            val isThrownLance = primaryType == WeaponType.SPEAR || primaryType == WeaponType.ICE_LANCE ||
                primaryType == WeaponType.BOOMERANG || primaryType == WeaponType.CHAKRAM || primaryType == WeaponType.SHURIKEN
            val aimRight = aimX >= 0f
            val kick = if (isThrownLance) -sin(recoil * PI.toFloat()) * u * 0.28f else recoil * u * 0.24f
            val reach = u * 0.84f - kick
            val dir = Offset(aimX, aimY)
            val targetHand = Offset(
                (if (aimRight) rightShoulder.x else leftShoulder.x) + dir.x * reach,
                (if (aimRight) rightShoulder.y else leftShoulder.y) + dir.y * reach - u * 0.06f,
            )
            val supportHand = Offset(
                drawX + dir.x * (u * 0.44f - kick * 0.6f),
                shoulderY + dir.y * (u * 0.44f - kick * 0.6f) + u * 0.08f,
            )
            if (aimRight) {
                rightElbow = Offset((rightShoulder.x + targetHand.x) * 0.5f, (rightShoulder.y + targetHand.y) * 0.5f + u * 0.12f)
                rightHand = targetHand
                leftElbow = Offset((leftShoulder.x + supportHand.x) * 0.5f - u * 0.10f, (leftShoulder.y + supportHand.y) * 0.5f + u * 0.14f)
                leftHand = supportHand
                rightInFront = true
                leftInFront = true
            } else {
                leftElbow = Offset((leftShoulder.x + targetHand.x) * 0.5f, (leftShoulder.y + targetHand.y) * 0.5f + u * 0.12f)
                leftHand = targetHand
                rightElbow = Offset((rightShoulder.x + supportHand.x) * 0.5f + u * 0.10f, (rightShoulder.y + supportHand.y) * 0.5f + u * 0.14f)
                rightHand = supportHand
                leftInFront = true
                rightInFront = true
            }
            if (!isThrownLance && recoil > 0.28f) {
                muzzlePos = Offset(targetHand.x + dir.x * u * 0.28f, targetHand.y + dir.y * u * 0.28f)
            }
            torsoLeanDeg = if (isThrownLance) aimX * (10f * recoil) else -aimX * (10f * recoil)
            heldUseRight = aimRight
            heldWeaponDeg = 180f - aimDeg
        }

        engine.heroAction == HeroAction.CAST && cast > 0.08f -> {
            // Arcane two-hand channel pose with glowing hand orbs
            val lift = sin(cast * PI.toFloat())
            val dir = Offset(aimX, aimY)
            leftElbow = Offset(leftShoulder.x - u * 0.26f + dir.x * u * 0.14f, leftShoulder.y - u * 0.22f * lift)
            leftHand = Offset(leftShoulder.x - u * 0.34f + dir.x * u * 0.36f * lift, leftShoulder.y - u * 0.44f * lift + dir.y * u * 0.20f)
            rightElbow = Offset(rightShoulder.x + u * 0.26f + dir.x * u * 0.14f, rightShoulder.y - u * 0.22f * lift)
            rightHand = Offset(rightShoulder.x + u * 0.34f + dir.x * u * 0.36f * lift, rightShoulder.y - u * 0.44f * lift + dir.y * u * 0.20f)
            castOrbLeft = leftHand
            castOrbRight = rightHand
            torsoLeanDeg = aimX * 7f * lift
            leftInFront = true
            rightInFront = true
            heldUseRight = aimX >= 0f
            heldWeaponDeg = if (heldUseRight) 22f else -22f
        }

        engine.heroAction == HeroAction.MELEE && atk > 0.05f -> {
            val primaryType = engine.weapons.firstOrNull()?.type
            val isThrust = primaryType == WeaponType.DRILL || primaryType == WeaponType.SPEAR || primaryType == WeaponType.ICE_LANCE
            val progress = 1f - atk
            if (isThrust) {
                // Snappy windup pullback -> piercing forward thrust lunge
                val useRight = aimX >= 0f
                val thrustWave = sin(progress * PI.toFloat())
                val reach = u * (0.48f + thrustWave * 0.56f)
                val sx = aimX
                val sy = aimY
                if (useRight) {
                    rightElbow = Offset(rightShoulder.x + sx * reach * 0.52f, rightShoulder.y + sy * reach * 0.52f + u * 0.08f)
                    rightHand = Offset(rightShoulder.x + sx * reach, rightShoulder.y + sy * reach)
                    leftElbow = Offset(leftShoulder.x - sx * u * 0.20f - u * 0.08f, leftShoulder.y + u * 0.18f)
                    leftHand = Offset(leftElbow.x - sx * u * 0.18f, leftElbow.y + u * 0.10f)
                    rightInFront = true
                    leftInFront = false
                } else {
                    leftElbow = Offset(leftShoulder.x + sx * reach * 0.52f, leftShoulder.y + sy * reach * 0.52f + u * 0.08f)
                    leftHand = Offset(leftShoulder.x + sx * reach, leftShoulder.y + sy * reach)
                    rightElbow = Offset(rightShoulder.x - sx * u * 0.20f + u * 0.08f, rightShoulder.y + u * 0.18f)
                    rightHand = Offset(rightElbow.x - sx * u * 0.18f, rightElbow.y + u * 0.10f)
                    leftInFront = true
                    rightInFront = false
                }
                torsoLeanDeg = aimX * 15f * thrustWave
                heldUseRight = useRight
                heldWeaponDeg = 180f - aimDeg
            } else {
                // Eased wide melee combo sweep with brief anticipation -> explosive cleave
                val eased = if (progress < 0.20f) {
                    -(progress / 0.20f) * 0.18f
                } else {
                    val t = ((progress - 0.20f) / 0.80f).coerceIn(0f, 1f)
                    -0.18f + (1f - (1f - t) * (1f - t)) * 1.18f
                }
                val sweepAngle = aim + swingSign * (-1.38f + eased * 2.86f)
                val sx = sin(sweepAngle)
                val sy = cos(sweepAngle) * 0.70f
                val useRight = swingSign >= 0f
                val leadLen = u * (0.74f + atkWave * 0.24f)
                if (useRight) {
                    rightElbow = Offset(rightShoulder.x + sx * leadLen * 0.54f, rightShoulder.y + sy * leadLen * 0.54f)
                    rightHand = Offset(rightShoulder.x + sx * leadLen, rightShoulder.y + sy * leadLen)
                    // Off-hand counter-balances back
                    leftElbow = Offset(leftShoulder.x - sx * u * 0.24f - u * 0.10f, leftShoulder.y + u * 0.14f)
                    leftHand = Offset(leftElbow.x - sx * u * 0.22f - u * 0.12f, leftElbow.y + u * 0.08f)
                    rightInFront = true
                    leftInFront = false
                } else {
                    leftElbow = Offset(leftShoulder.x + sx * leadLen * 0.54f, leftShoulder.y + sy * leadLen * 0.54f)
                    leftHand = Offset(leftShoulder.x + sx * leadLen, leftShoulder.y + sy * leadLen)
                    rightElbow = Offset(rightShoulder.x - sx * u * 0.24f + u * 0.10f, rightShoulder.y + u * 0.14f)
                    rightHand = Offset(rightElbow.x - sx * u * 0.22f + u * 0.12f, rightElbow.y + u * 0.08f)
                    leftInFront = true
                    rightInFront = false
                }
                torsoLeanDeg = aimX * 14f * atkWave + swingSign * 8f * atkWave
                heldUseRight = useRight
                heldWeaponDeg = 180f - (sweepAngle * 180f / PI.toFloat())
            }
        }

        else -> {
            // Athletic weapon-type-aware combat hold + pumping off-hand during run/idle
            val pump = cos(phase) * u * 0.32f * move
            val pumpLift = sin(phase).coerceAtLeast(0f) * u * 0.10f * move
            val sway = sin(engine.worldTime * 3.4f) * u * 0.045f * (1f - move)
            val primaryType = engine.weapons.firstOrNull()?.type
            val holdRight = facingX >= -0.1f
            if (primaryType != null) {
                heldUseRight = holdRight
                val bob = sin(phase * 2f) * u * 0.055f * move + sway * 0.7f
                val guardAngle = when (primaryType) {
                    WeaponType.SHOTGUN, WeaponType.CROSSBOW, WeaponType.CANNON,
                    WeaponType.LASER_BEAM, WeaponType.SLINGSHOT -> 66f
                    WeaponType.SPEAR, WeaponType.ICE_LANCE, WeaponType.FROST_STAFF,
                    WeaponType.METEOR_ROD, WeaponType.SCYTHE, WeaponType.LIGHTNING, WeaponType.FIREWAND -> 24f
                    WeaponType.SHIELD_BASH, WeaponType.VOID_TOME, WeaponType.SOLAR_ORB, WeaponType.AURA -> 14f
                    else -> 40f
                }
                val idleTilt = sin(engine.worldTime * 2.6f) * 3.5f * (1f - move)
                val runTilt = sin(phase) * 9.5f * move
                if (holdRight) {
                    rightElbow = Offset(rightShoulder.x + u * 0.22f, rightShoulder.y + u * 0.20f + bob)
                    rightHand = Offset(rightShoulder.x + u * 0.42f, rightShoulder.y + u * 0.12f + bob)
                    leftElbow = Offset(leftShoulder.x - u * 0.16f, leftShoulder.y + u * 0.22f + pump * 0.45f)
                    leftHand = Offset(leftShoulder.x - u * 0.22f + facingX * u * 0.08f, leftShoulder.y + u * 0.40f + pump - pumpLift + sway)
                    rightInFront = true
                    leftInFront = pump < 0f
                    heldWeaponDeg = guardAngle + runTilt + idleTilt
                } else {
                    leftElbow = Offset(leftShoulder.x - u * 0.22f, leftShoulder.y + u * 0.20f + bob)
                    leftHand = Offset(leftShoulder.x - u * 0.42f, leftShoulder.y + u * 0.12f + bob)
                    rightElbow = Offset(rightShoulder.x + u * 0.16f, rightShoulder.y + u * 0.22f - pump * 0.45f)
                    rightHand = Offset(rightShoulder.x + u * 0.22f + facingX * u * 0.08f, rightShoulder.y + u * 0.40f - pump + pumpLift - sway)
                    leftInFront = true
                    rightInFront = pump >= 0f
                    heldWeaponDeg = -(guardAngle + runTilt + idleTilt)
                }
            } else {
                leftElbow = Offset(leftShoulder.x - u * 0.16f, leftShoulder.y + u * 0.22f + pump * 0.45f)
                leftHand = Offset(leftShoulder.x - u * 0.22f + facingX * u * 0.08f, leftShoulder.y + u * 0.40f + pump - pumpLift + sway)
                rightElbow = Offset(rightShoulder.x + u * 0.16f, rightShoulder.y + u * 0.22f - pump * 0.45f)
                rightHand = Offset(rightShoulder.x + u * 0.22f + facingX * u * 0.08f, rightShoulder.y + u * 0.40f - pump + pumpLift - sway)
                leftInFront = pump < 0f || facingX < 0f
                rightInFront = pump >= 0f || facingX >= 0f
            }
        }
    }

    // Each hero family gets a small signature in its idle and run cycle. These
    // offsets layer over the shared combat rig, so attacks still use the same
    // authored poses while the cast stays readable at arena scale.
    val style = engine.hero.avatarStyle
    val styleBeat = sin(engine.worldTime * (2.6f + (engine.hero.ordinal % 4) * 0.35f) + engine.hero.ordinal * 0.73f)
    val hover = if (style == "mage" || style == "crystal" || style == "winged") {
        abs(styleBeat) * u * 0.055f * (1f - move) * (1f - atkWave.coerceAtLeast(0f))
    } else 0f
    val spudBounce = if (style == "spud") abs(sin(engine.worldTime * 4.8f)) * u * 0.035f * (1f - move) else 0f
    val groundedSpread = if (style == "knight" || style == "horned") u * (0.045f + move * 0.035f) else 0f
    val quickTurn = if (style == "fox" || style == "nexi") styleBeat * u * 0.045f * (1f - move) else 0f
    val wingLift = if (style == "winged") abs(styleBeat) * u * 0.10f * (1f - move) else 0f
    val skullTick = if (style == "skull" && engine.heroAction == HeroAction.NONE) sin(engine.worldTime * 1.7f) * 1.2f else 0f
    val crownPoise = if (style == "crown") sin(engine.worldTime * 1.35f) * 1.4f * (1f - move) else 0f

    return HeroRigPose(
        leftHip = leftHip.copy(x = leftHip.x - groundedSpread * 0.45f),
        leftKnee = leftKnee.copy(x = leftKnee.x - groundedSpread),
        leftFoot = leftFoot.copy(x = leftFoot.x - groundedSpread),
        rightHip = rightHip.copy(x = rightHip.x + groundedSpread * 0.45f),
        rightKnee = rightKnee.copy(x = rightKnee.x + groundedSpread),
        rightFoot = rightFoot.copy(x = rightFoot.x + groundedSpread),
        leftShoulder = leftShoulder.copy(y = leftShoulder.y - wingLift),
        leftElbow = leftElbow,
        leftHand = leftHand,
        rightShoulder = rightShoulder.copy(y = rightShoulder.y - wingLift),
        rightElbow = rightElbow,
        rightHand = rightHand,
        headShiftX = facingX * u * 0.05f + quickTurn,
        headShiftY = breath * 0.8f - hover - spudBounce,
        torsoLeanDeg = torsoLeanDeg + quickTurn / u.coerceAtLeast(1f) * 22f + skullTick + crownPoise,
        muzzlePos = muzzlePos,
        castOrbLeft = castOrbLeft,
        castOrbRight = castOrbRight,
        leftArmInFront = leftInFront,
        rightArmInFront = rightInFront,
        footPitchLeft = footPitchL,
        footPitchRight = footPitchR,
        heldWeaponUseRight = heldUseRight,
        heldWeaponDeg = heldWeaponDeg,
    )
}

/** Draws a single 2-segment articulated leg with greave coloring and angled boot. */
internal fun DrawScope.drawArticulatedLeg(
    hip: Offset,
    knee: Offset,
    foot: Offset,
    bootPitch: Float,
    u: Float,
    pantColor: Color,
    bootColor: Color,
    trimColor: Color,
) {
    val thighW = (u * 0.22f).coerceAtLeast(4.5f)
    val calfW = (u * 0.18f).coerceAtLeast(4f)
    val inkBoost = (u * 0.08f).coerceAtLeast(2.4f)

    // Ink outline pass
    drawLine(RigInk, hip, knee, strokeWidth = thighW + inkBoost * 0.78f, cap = StrokeCap.Round)
    drawLine(RigInk, knee, foot, strokeWidth = calfW + inkBoost * 0.78f, cap = StrokeCap.Round)
    // Inner pants / greaves fill
    drawLine(Brush.linearGradient(listOf(pantColor.rigTint(0.16f), pantColor, pantColor.rigShade(0.70f)), hip, knee), hip, knee, strokeWidth = thighW, cap = StrokeCap.Round)
    drawLine(Brush.linearGradient(listOf(pantColor, pantColor.rigShade(0.84f), pantColor.rigShade(0.60f)), knee, foot), knee, foot, strokeWidth = calfW, cap = StrokeCap.Round)
    drawLine(pantColor.rigTint(0.32f).copy(alpha = 0.68f), Offset(hip.x - u * 0.035f, hip.y), Offset(knee.x - u * 0.035f, knee.y), (u * 0.035f).coerceAtLeast(1.2f), StrokeCap.Round)
    // A layered knee guard catches the top light without reading as a flat dot.
    drawOval(trimColor.rigShade(0.72f), Offset(knee.x - u * 0.10f, knee.y - u * 0.075f), Size(u * 0.20f, u * 0.15f))
    drawOval(trimColor.rigTint(0.28f), Offset(knee.x - u * 0.075f, knee.y - u * 0.065f), Size(u * 0.15f, u * 0.09f))
    drawOval(RigInk, Offset(knee.x - u * 0.10f, knee.y - u * 0.075f), Size(u * 0.20f, u * 0.15f), style = Stroke(1.1f))

    // Angled stylized boot
    withTransform({ rotate(bootPitch, foot) }) {
        drawRoundRect(
            color = bootColor,
            topLeft = Offset(foot.x - u * 0.15f, foot.y - u * 0.08f),
            size = Size(u * 0.34f, u * 0.20f),
            cornerRadius = CornerRadius(u * 0.09f),
        )
        // Boot sole / cuff accent
        drawLine(
            color = trimColor.copy(alpha = 0.85f),
            start = Offset(foot.x - u * 0.10f, foot.y - u * 0.05f),
            end = Offset(foot.x + u * 0.10f, foot.y - u * 0.05f),
            strokeWidth = (u * 0.05f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = RigInk,
            topLeft = Offset(foot.x - u * 0.15f, foot.y - u * 0.08f),
            size = Size(u * 0.34f, u * 0.20f),
            cornerRadius = CornerRadius(u * 0.09f),
            style = Stroke(2.0f),
        )
    }
}

/** Draws a single 2-segment articulated arm with wrist cuff and gloved hand/fist. */
internal fun DrawScope.drawArticulatedArm(
    shoulder: Offset,
    elbow: Offset,
    hand: Offset,
    u: Float,
    sleeveColor: Color,
    gloveColor: Color,
    trimColor: Color,
    isActionGlow: Boolean = false,
    glowColor: Color = trimColor,
) {
    val upperW = (u * 0.18f).coerceAtLeast(4f)
    val foreW = (u * 0.15f).coerceAtLeast(3.5f)
    val inkBoost = (u * 0.08f).coerceAtLeast(2.2f)

    if (isActionGlow) {
        drawLine(glowColor.copy(alpha = 0.35f), elbow, hand, strokeWidth = foreW + u * 0.16f, cap = StrokeCap.Round)
    }
    // Ink outline pass
    drawLine(RigInk, shoulder, elbow, strokeWidth = upperW + inkBoost * 0.78f, cap = StrokeCap.Round)
    drawLine(RigInk, elbow, hand, strokeWidth = foreW + inkBoost * 0.78f, cap = StrokeCap.Round)
    // Sleeve fill
    drawLine(Brush.linearGradient(listOf(sleeveColor.rigTint(0.15f), sleeveColor, sleeveColor.rigShade(0.68f)), shoulder, elbow), shoulder, elbow, strokeWidth = upperW, cap = StrokeCap.Round)
    drawLine(Brush.linearGradient(listOf(sleeveColor, sleeveColor.rigShade(0.86f), sleeveColor.rigShade(0.62f)), elbow, hand), elbow, hand, strokeWidth = foreW, cap = StrokeCap.Round)
    drawLine(sleeveColor.rigTint(0.30f).copy(alpha = 0.68f), Offset(shoulder.x - u * 0.03f, shoulder.y), Offset(elbow.x - u * 0.03f, elbow.y), (u * 0.025f).coerceAtLeast(1f), StrokeCap.Round)

    // Wrist bracer accent
    val wrist = Offset(
        elbow.x + (hand.x - elbow.x) * 0.78f,
        elbow.y + (hand.y - elbow.y) * 0.78f,
    )
    drawOval(trimColor.rigShade(0.68f), Offset(wrist.x - u * 0.10f, wrist.y - u * 0.07f), Size(u * 0.20f, u * 0.14f))
    drawOval(trimColor.rigTint(0.22f), Offset(wrist.x - u * 0.075f, wrist.y - u * 0.06f), Size(u * 0.15f, u * 0.08f))

    // Rounded gloved hand / gauntlet fist
    drawGrippingHandCap(hand, u, gloveColor, isActionGlow, glowColor)
}

/** Draws a gloved fist cap over a gripped weapon handle so fingers visibly wrap around it. */
internal fun DrawScope.drawGrippingHandCap(
    hand: Offset,
    u: Float,
    gloveColor: Color,
    isActionGlow: Boolean = false,
    glowColor: Color = gloveColor,
) {
    val handR = (u * 0.165f).coerceAtLeast(3.8f)
    if (isActionGlow) {
        drawCircle(glowColor.copy(alpha = 0.40f), radius = handR * 1.55f, center = hand)
    }
    drawCircle(gloveColor, radius = handR, center = hand)
    drawCircle(gloveColor.rigTint(0.32f), radius = handR * 0.42f, center = Offset(hand.x - handR * 0.25f, hand.y - handR * 0.28f))
    drawCircle(RigInk, radius = handR, center = hand, style = Stroke(2.0f))
}

/** Draws a styled hero torso, tunic/armor chestplate, belt, and shoulder pauldrons. */
internal fun DrawScope.drawHeroTorso(
    hero: HeroType,
    cx: Float,
    torsoY: Float,
    u: Float,
    bodyColor: Color,
    shadeColor: Color,
    accentColor: Color,
) {
    val highlight = bodyColor.rigTint(0.32f)
    val torsoW = u * when (hero.avatarStyle) {
        "knight" -> 1.04f
        "mage", "hood" -> 0.88f
        else -> 0.86f
    }
    val torsoH = u * 0.56f
    val top = torsoY - u * 0.14f
    val left = cx - torsoW / 2f

    // Shoulder pauldrons tailored to hero class
    val pauldronR = u * when (hero.avatarStyle) {
        "knight" -> 0.22f
        "horned", "crown", "winged" -> 0.17f
        else -> 0.14f
    }
    for (side in listOf(-1f, 1f)) {
        val center = Offset(cx + side * torsoW * 0.48f, top + u * 0.14f)
        drawCircle(shadeColor.rigShade(0.52f), radius = pauldronR * 1.12f, center = center)
        drawCircle(
            Brush.radialGradient(
                listOf(highlight, bodyColor, shadeColor.rigShade(0.64f)),
                Offset(center.x - pauldronR * 0.28f, center.y - pauldronR * 0.40f),
                pauldronR * 1.55f,
            ),
            radius = pauldronR,
            center = center,
        )
        drawCircle(accentColor.copy(alpha = 0.78f), radius = pauldronR, center = center, style = Stroke((u * 0.022f).coerceAtLeast(0.9f)))
        drawLine(Color.White.copy(alpha = 0.36f), Offset(center.x - side * pauldronR * 0.55f, center.y - pauldronR * 0.12f), Offset(center.x + side * pauldronR * 0.18f, center.y - pauldronR * 0.44f), (u * 0.035f).coerceAtLeast(1.1f), StrokeCap.Round)
        drawCircle(accentColor.rigTint(0.25f), pauldronR * 0.16f, Offset(center.x - side * pauldronR * 0.56f, center.y + pauldronR * 0.25f))
    }

    // Main sculpted chest / tunic silhouette
    val chestBrush = Brush.verticalGradient(
        colors = listOf(highlight, bodyColor, shadeColor),
        startY = top,
        endY = top + torsoH,
    )
    if (hero.avatarStyle == "mage" || hero.avatarStyle == "hood") {
        val robe = Path().apply {
            moveTo(left + u * 0.08f, top)
            lineTo(left + torsoW - u * 0.08f, top)
            lineTo(left + torsoW + u * 0.12f, top + torsoH + u * 0.08f)
            lineTo(left - u * 0.12f, top + torsoH + u * 0.08f)
            close()
        }
        drawPath(robe, chestBrush)
        drawPath(robe, accentColor.copy(alpha = 0.65f), style = Stroke(1.8f))
        drawPath(robe, RigInk, style = Stroke(2.2f, join = StrokeJoin.Round))
    } else {
        drawRoundRect(chestBrush, Offset(left, top), Size(torsoW, torsoH), CornerRadius(u * 0.22f))
        drawRoundRect(RigInk, Offset(left, top), Size(torsoW, torsoH), CornerRadius(u * 0.22f), style = Stroke(2.4f))
    }
    val collar = Path().apply {
        moveTo(cx - u * 0.27f, top + u * 0.02f)
        lineTo(cx, top + u * 0.22f)
        lineTo(cx + u * 0.27f, top + u * 0.02f)
        lineTo(cx + u * 0.19f, top + u * 0.30f)
        lineTo(cx - u * 0.19f, top + u * 0.30f)
        close()
    }
    drawPath(collar, shadeColor.rigShade(0.72f))
    drawPath(collar, accentColor.copy(alpha = 0.72f), style = Stroke((u * 0.018f).coerceAtLeast(0.8f), join = StrokeJoin.Round))
    drawLine(
        Color.White.copy(alpha = 0.16f),
        Offset(left + torsoW * 0.16f, top + u * 0.08f),
        Offset(left + torsoW * 0.20f, top + torsoH * 0.68f),
        (u * 0.025f).coerceAtLeast(1f),
        StrokeCap.Round,
    )
    drawLine(
        shadeColor.rigShade(0.72f).copy(alpha = 0.34f),
        Offset(left + torsoW * 0.82f, top + u * 0.10f),
        Offset(left + torsoW * 0.78f, top + torsoH * 0.74f),
        (u * 0.035f).coerceAtLeast(1f),
        StrokeCap.Round,
    )

    // Center emblem / chest core detail
    when (hero.avatarStyle) {
        "nexi" -> {
            drawLine(accentColor, Offset(cx, top + u * 0.08f), Offset(cx, top + u * 0.34f), 2.5f, StrokeCap.Round)
            drawCircle(accentColor, radius = u * 0.09f, center = Offset(cx, top + u * 0.22f))
            drawCircle(Color.White, radius = u * 0.04f, center = Offset(cx, top + u * 0.22f))
        }
        "knight" -> {
            drawRoundRect(shadeColor.rigShade(0.75f), Offset(cx - u * 0.28f, top + u * 0.08f), Size(u * 0.56f, u * 0.24f), CornerRadius(u * 0.08f))
            drawCircle(accentColor, radius = u * 0.095f, center = Offset(cx, top + u * 0.20f))
        }
        "skull" -> {
            drawLine(bodyColor, Offset(cx - u * 0.22f, top + u * 0.16f), Offset(cx + u * 0.22f, top + u * 0.16f), 2.6f, StrokeCap.Round)
            drawLine(bodyColor, Offset(cx - u * 0.18f, top + u * 0.28f), Offset(cx + u * 0.18f, top + u * 0.28f), 2.6f, StrokeCap.Round)
        }
        else -> {
            drawLine(Color.White.copy(alpha = 0.22f), Offset(cx - torsoW * 0.28f, top + u * 0.14f), Offset(cx + torsoW * 0.28f, top + u * 0.14f), 2.4f, StrokeCap.Round)
        }
    }

    // Tailored armor seams and inset side plates give the shared rig a more
    // sculpted surface; the offset changes by champion so duplicate body
    // silhouettes still carry different chest construction.
    val plateTop = top + u * (0.31f + (hero.ordinal % 3) * 0.045f)
    val plateBottom = top + torsoH - u * 0.20f
    val plateInset = if (hero.avatarStyle == "knight" || hero.avatarStyle == "horned") u * 0.15f else u * 0.20f
    for (side in listOf(-1f, 1f)) {
        val plate = Path().apply {
            moveTo(cx + side * (torsoW * 0.5f - u * 0.08f), top + u * 0.17f)
            lineTo(cx + side * plateInset, plateTop)
            lineTo(cx + side * (plateInset + u * 0.08f), plateBottom)
            lineTo(cx + side * (torsoW * 0.5f - u * 0.08f), top + torsoH - u * 0.11f)
            close()
        }
        drawPath(plate, shadeColor.copy(alpha = 0.48f))
        drawPath(plate, accentColor.copy(alpha = 0.52f), style = Stroke((u * 0.018f).coerceAtLeast(0.8f), join = StrokeJoin.Round))
        val rivetY = top + torsoH * (0.39f + side * 0.035f)
        val rivetX = cx + side * (torsoW * 0.34f)
        drawCircle(shadeColor.rigShade(0.58f), u * 0.045f, Offset(rivetX, rivetY))
        drawCircle(highlight.copy(alpha = 0.8f), u * 0.018f, Offset(rivetX - u * 0.012f, rivetY - u * 0.014f))
    }
    // Fine stitching/engraving catches light across both cloth and metal kits.
    val stitchX = cx + if (hero.ordinal % 2 == 0) -u * 0.04f else u * 0.04f
    for (i in 0..2) {
        val sy = top + u * (0.39f + i * 0.075f)
        drawLine(accentColor.copy(alpha = 0.34f), Offset(stitchX - u * 0.07f, sy), Offset(stitchX + u * 0.07f, sy + u * 0.025f), (u * 0.012f).coerceAtLeast(0.65f), StrokeCap.Round)
    }

    // Stylish waist belt + glowing buckle
    drawRoundRect(shadeColor.rigShade(0.55f), Offset(left + u * 0.02f, top + torsoH - u * 0.16f), Size(torsoW - u * 0.04f, u * 0.14f), CornerRadius(u * 0.05f))
    drawRoundRect(accentColor, Offset(cx - u * 0.11f, top + torsoH - u * 0.18f), Size(u * 0.22f, u * 0.18f), CornerRadius(u * 0.05f))
    drawRoundRect(RigInk, Offset(cx - u * 0.11f, top + torsoH - u * 0.18f), Size(u * 0.22f, u * 0.18f), CornerRadius(u * 0.05f), style = Stroke(1.5f))
}

/** Draws 3 fading full-silhouette afterimages and wind streaks during a Dash. */
internal fun DrawScope.drawHeroDashTrail(
    engine: GameEngine,
    cx: Float,
    drawY: Float,
    u: Float,
) {
    if (engine.dashTimer <= 0f) return
    val dashRatio = (engine.dashTimer / engine.dashDur).coerceIn(0f, 1f)
    val accent = Color(engine.hero.accentColor)
    val backX = -engine.dashDirX * u * 0.92f
    val backY = -engine.dashDirZ * u * 0.56f

    // Crisp horizontal speed wind lines behind hero
    val perpX = -engine.dashDirZ
    val perpY = engine.dashDirX * 0.55f
    for (k in -1..1) {
        val ox = perpX * k * u * 0.42f
        val oy = perpY * k * u * 0.42f
        val start = Offset(cx + ox + backX * 0.25f, drawY - u * 0.10f + oy + backY * 0.25f)
        val end = Offset(cx + ox + backX * (1.85f + abs(k) * 0.35f), drawY - u * 0.10f + oy + backY * (1.85f + abs(k) * 0.35f))
        drawLine(
            brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.72f * dashRatio), Color.Transparent), start, end),
            start = start,
            end = end,
            strokeWidth = (u * 0.10f).coerceAtLeast(2.2f),
            cap = StrokeCap.Round,
        )
    }

    // 3 full silhouette afterimages (head + torso + trailing leg)
    for (i in 3 downTo 1) {
        val alpha = (0.14f + (3 - i) * 0.10f) * dashRatio
        val gx = cx + backX * (i * 0.68f)
        val gy = drawY + backY * (i * 0.68f)
        val ghostCol = accent.copy(alpha = alpha)
        withTransform({ rotate(engine.dashDirX * 18f, Offset(gx, gy)) }) {
            // Trailing silhouette leg
            drawLine(ghostCol, Offset(gx, gy + u * 0.22f), Offset(gx + backX * 0.26f, gy + u * 0.62f), u * 0.18f, StrokeCap.Round)
            // Torso
            drawRoundRect(ghostCol, Offset(gx - u * 0.40f, gy - u * 0.20f), Size(u * 0.80f, u * 0.56f), CornerRadius(u * 0.22f))
            // Head silhouette
            drawCircle(ghostCol, radius = u * 0.48f, center = Offset(gx, gy - u * 0.50f))
        }
    }

    // Dash burst ring around hero
    drawCircle(
        color = accent.copy(alpha = 0.72f * dashRatio),
        radius = u * (0.98f + (1f - dashRatio) * 0.35f),
        center = Offset(cx, drawY - u * 0.12f),
        style = Stroke(width = 3.8f),
    )
}

/** Draws ground-projected rotating arcane glyph circle during casting/ability. */
internal fun DrawScope.drawHeroGroundAbilityCircle(
    cx: Float,
    groundY: Float,
    u: Float,
    worldTime: Float,
    slam: Float,
    cast: Float,
    color: Color,
) {
    val intensity = maxOf(slam, cast * 0.72f)
    if (intensity <= 0.04f) return
    val rx = u * (1.35f + (1f - intensity) * 0.95f)
    val ry = rx * 0.48f
    val rotDeg = worldTime * 115f

    withTransform({
        translate(cx, groundY)
        scale(1f, 0.48f, Offset.Zero)
        rotate(rotDeg, Offset.Zero)
    }) {
        drawCircle(color.copy(alpha = 0.18f * intensity), radius = rx, center = Offset.Zero)
        drawCircle(color.copy(alpha = 0.82f * intensity), radius = rx, center = Offset.Zero, style = Stroke(4.2f))
        drawCircle(Color.White.copy(alpha = 0.65f * intensity), radius = rx * 0.72f, center = Offset.Zero, style = Stroke(2.2f))
        for (i in 0 until 6) {
            val a = i * (PI.toFloat() / 3f)
            val p1 = Offset(cos(a) * rx, sin(a) * rx)
            val p2 = Offset(cos(a + PI.toFloat() * 2f / 3f) * rx, sin(a + PI.toFloat() * 2f / 3f) * rx)
            drawLine(color.copy(alpha = 0.55f * intensity), p1, p2, strokeWidth = 2.0f)
        }
    }
    // Keep ry unused warning away while documenting squash ratio
    if (ry < 0f) return
}

/** Renders melee tapered slash, ranged muzzle flash, cast hand orbs, and ability sky pillar. */
internal fun DrawScope.drawHeroActionVfx(
    engine: GameEngine,
    pose: HeroRigPose,
    drawX: Float,
    drawY: Float,
    groundY: Float,
    u: Float,
) {
    val actionColor = Color(engine.heroActionAccentHex)
    val abilityColor = Color(engine.hero.abilityColorHex)
    val atk = engine.playerAttackTimer.coerceIn(0f, 1f)
    val slam = engine.playerSlamAnim.coerceIn(0f, 1f)
    val recoil = engine.heroRecoilAnim.coerceIn(0f, 1f)
    val cast = engine.heroCastAnim.coerceIn(0f, 1f)

    // 1. MELEE tapered two-layer crescent slash arc OR piercing thrust streak for lances/drills
    if (engine.heroAction == HeroAction.MELEE && atk > 0.08f) {
        val primaryType = engine.weapons.firstOrNull()?.type
        val isThrust = primaryType == WeaponType.DRILL || primaryType == WeaponType.SPEAR || primaryType == WeaponType.ICE_LANCE
        if (isThrust) {
            val aim = engine.playerAttackAngle
            val ax = sin(aim)
            val ay = cos(aim) * 0.70f
            val tipDist = u * (1.25f + (1f - atk) * 1.10f)
            val p1 = Offset(drawX + ax * u * 0.45f, drawY - u * 0.14f + ay * u * 0.45f)
            val p2 = Offset(drawX + ax * tipDist, drawY - u * 0.14f + ay * tipDist)
            drawLine(actionColor.copy(alpha = atk * 0.85f), p1, p2, strokeWidth = (u * 0.24f * atk).coerceAtLeast(3.5f), cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = atk * 0.92f), p1, p2, strokeWidth = (u * 0.09f * atk).coerceAtLeast(1.6f), cap = StrokeCap.Round)
        } else {
            val atkDeg = 180f - (engine.playerAttackAngle * 180f / PI.toFloat())
            val progress = 1f - atk
            val arcR = u * (1.58f + progress * 0.28f)
            val sweep = engine.heroSwingSign * (110f + sin(atk * PI.toFloat()) * 42f)
            val start = if (engine.heroSwingSign >= 0f) -145f else -35f
            withTransform({ rotate(atkDeg, Offset(drawX, drawY - u * 0.14f)) }) {
                drawArc(
                    color = actionColor.copy(alpha = atk * 0.85f),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(drawX - arcR, drawY - u * 0.14f - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = (u * 0.30f * atk).coerceAtLeast(4f), cap = StrokeCap.Round),
                )
                drawArc(
                    color = Color.White.copy(alpha = atk * 0.90f),
                    startAngle = start,
                    sweepAngle = sweep * 0.92f,
                    useCenter = false,
                    topLeft = Offset(drawX - arcR, drawY - u * 0.14f - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = (u * 0.10f * atk).coerceAtLeast(1.8f), cap = StrokeCap.Round),
                )
            }
        }
    }

    // 2. SHOOT crisp starburst muzzle flash + shock puff
    val muzzle = pose.muzzlePos
    if (muzzle != null && recoil > 0.25f) {
        val mScale = recoil
        val mr = u * (0.42f * mScale)
        drawCircle(actionColor.copy(alpha = 0.55f * mScale), radius = mr * 1.35f, center = muzzle)
        val burst = Path().apply {
            for (k in 0 until 8) {
                val a = engine.playerAttackAngle + k * (PI.toFloat() / 4f)
                val rad = if (k % 2 == 0) mr * 1.65f else mr * 0.45f
                val px = muzzle.x + sin(a) * rad
                val py = muzzle.y + cos(a) * rad
                if (k == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(burst, Color.White.copy(alpha = 0.95f * mScale))
        drawCircle(
            color = Color.White.copy(alpha = 0.52f * mScale),
            radius = mr * (1.8f + (1f - mScale) * 1.2f),
            center = muzzle,
            style = Stroke(width = 2.0f),
        )
    }

    // 3. CAST & ABILITY glowing arcane hand orbs
    if (cast > 0.08f) {
        val orbCol = if (engine.heroAction == HeroAction.ABILITY) abilityColor else actionColor
        val orbR = u * (0.24f + sin(cast * PI.toFloat()) * 0.14f)
        listOfNotNull(pose.castOrbLeft, pose.castOrbRight).forEach { hand ->
            drawCircle(orbCol.copy(alpha = 0.45f * cast), radius = orbR * 1.6f, center = hand)
            drawCircle(orbCol.copy(alpha = 0.85f * cast), radius = orbR, center = hand)
            drawCircle(Color.White.copy(alpha = 0.92f * cast), radius = orbR * 0.46f, center = hand)
        }
    }

    // 4. ABILITY dramatic vertical sky-pillar & shock halo
    if (slam > 0.05f) {
        val pillarW = u * (1.15f + (1f - slam) * 0.65f)
        val pillarH = u * 7.2f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, abilityColor.copy(alpha = 0.46f * slam), Color.White.copy(alpha = 0.68f * slam)),
                startY = groundY - pillarH,
                endY = groundY,
            ),
            topLeft = Offset(drawX - pillarW / 2f, groundY - pillarH),
            size = Size(pillarW, pillarH),
        )
        drawCircle(
            color = abilityColor.copy(alpha = slam * 0.72f),
            radius = u * (1.28f + (1f - slam) * 1.25f),
            center = Offset(drawX, drawY - u * 0.16f),
            style = Stroke(width = 4.6f),
        )
    }
}

/** Small, animated chest crest keeps the 26 hero rigs identifiable in motion. */
internal fun DrawScope.drawHeroIdentitySigil(hero: HeroType, cx: Float, cy: Float, u: Float, worldTime: Float) {
    val accent = Color(hero.accentColor)
    val secondary = Color(hero.abilityColorHex)
    val pulse = 0.76f + (sin(worldTime * (3.2f + hero.ordinal % 4)) + 1f) * 0.12f
    val r = u * 0.13f
    drawCircle(accent.copy(alpha = 0.24f * pulse), r * 1.8f, Offset(cx, cy))
    when (hero.ordinal % 8) {
        0 -> {
            val bolt = Path().apply { moveTo(cx + r * 0.2f, cy - r); lineTo(cx - r * 0.45f, cy + r * 0.05f); lineTo(cx - r * 0.02f, cy + r * 0.05f); lineTo(cx - r * 0.18f, cy + r); lineTo(cx + r * 0.48f, cy - r * 0.12f); lineTo(cx + r * 0.08f, cy - r * 0.12f); close() }
            drawPath(bolt, accent.copy(alpha = pulse))
        }
        1 -> drawOval(accent.copy(alpha = pulse), Offset(cx - r, cy - r * 0.62f), Size(r * 2f, r * 1.24f), style = Stroke(u * 0.045f))
        2 -> {
            val shield = Path().apply { moveTo(cx, cy - r); lineTo(cx + r * 0.82f, cy - r * 0.48f); lineTo(cx + r * 0.54f, cy + r * 0.58f); lineTo(cx, cy + r); lineTo(cx - r * 0.54f, cy + r * 0.58f); lineTo(cx - r * 0.82f, cy - r * 0.48f); close() }
            drawPath(shield, accent.copy(alpha = pulse))
            drawLine(secondary, Offset(cx, cy - r * 0.55f), Offset(cx, cy + r * 0.55f), u * 0.035f)
        }
        3 -> {
            for (i in 0 until 4) {
                val a = worldTime * 1.8f + i * (PI.toFloat() / 2f)
                drawCircle(if (i % 2 == 0) accent else secondary, r * 0.24f, Offset(cx + cos(a) * r * 0.68f, cy + sin(a) * r * 0.68f))
            }
            drawCircle(Color.White.copy(alpha = pulse), r * 0.18f, Offset(cx, cy))
        }
        4 -> drawArc(accent.copy(alpha = pulse), worldTime * 32f, 260f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(u * 0.05f, cap = StrokeCap.Round))
        5 -> {
            drawLine(accent.copy(alpha = pulse), Offset(cx - r, cy), Offset(cx + r, cy), u * 0.05f, StrokeCap.Round)
            drawLine(secondary.copy(alpha = pulse), Offset(cx, cy - r), Offset(cx, cy + r), u * 0.05f, StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = pulse), r * 0.18f, Offset(cx, cy))
        }
        6 -> {
            val diamond = Path().apply { moveTo(cx, cy - r); lineTo(cx + r * 0.68f, cy); lineTo(cx, cy + r); lineTo(cx - r * 0.68f, cy); close() }
            drawPath(diamond, accent.copy(alpha = pulse))
            drawPath(diamond, Color.White.copy(alpha = pulse * 0.8f), style = Stroke(u * 0.025f))
        }
        else -> {
            for (i in 0 until 3) {
                val y = cy - r * 0.56f + i * r * 0.56f
                drawLine(if (i == 1) secondary else accent, Offset(cx - r * 0.74f, y), Offset(cx + r * 0.74f, y), u * 0.045f, StrokeCap.Round)
            }
        }
    }
    val moteCount = 1 + hero.ordinal % 3
    repeat(moteCount) { i ->
        val angle = worldTime * (1.15f + hero.ordinal % 5 * 0.12f) + i * (2f * PI.toFloat() / moteCount) + hero.ordinal * 0.37f
        val rx = r * (1.20f + (i % 2) * 0.30f)
        val ry = r * (0.82f + (hero.ordinal % 2) * 0.18f)
        val px = cx + cos(angle) * rx
        val py = cy + sin(angle) * ry
        drawCircle(secondary.copy(alpha = 0.22f * pulse), r * 0.22f, Offset(px, py))
        drawCircle(if (i % 2 == 0) Color.White.copy(alpha = 0.82f * pulse) else accent.copy(alpha = pulse), r * 0.095f, Offset(px, py))
    }
}
