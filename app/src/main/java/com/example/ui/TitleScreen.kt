package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerRecords
import com.example.game.DailyAndCodex
import com.example.game.DailyModifier
import com.example.game.DailyQuestDef
import com.example.game.Difficulty
import com.example.game.GameCatalog
import com.example.game.HeroType
import com.example.game.LootBoxReward
import com.example.game.RelicDef
import com.example.game.WeaponType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.ChiliRed
import com.example.ui.theme.CreamMuted
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDeep
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.InkDark
import com.example.ui.theme.LimeXp
import com.example.ui.theme.NexiCyan
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverAccent
import com.example.ui.theme.SurfacePlum
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TitleScreen(
    selectedHero: HeroType,
    difficulty: Difficulty,
    records: PlayerRecords,
    lootBoxCost: Int,
    pendingLootReward: LootBoxReward?,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    onSelectHero: (HeroType) -> Unit,
    onOpenLootBox: () -> Unit,
    onEquipHeroFromLoot: (HeroType) -> Unit,
    onClearLootReward: () -> Unit,
    onUnlockRelic: (RelicDef) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onBuyMetaUpgrade: (String) -> Unit,
    onPlay: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onSetControlMode: (String) -> Unit = {},
    onSetScreenShake: (Boolean) -> Unit = {},
    onSetShowKeyHints: (Boolean) -> Unit = {},
    onSetJoystickFixed: (Boolean) -> Unit = {},
    onSetAutoAim: (Boolean) -> Unit = {},
    dailyChallengeEnabled: Boolean = false,
    onToggleDailyChallenge: () -> Unit = {},
    onClaimDailyQuest: (DailyQuestDef) -> Unit = {},
    discordStatus: String? = null,
    discordAppId: String = "",
    onSaveDiscordAppId: ((String) -> Unit)? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    var activeArea by remember { mutableIntStateOf(0) } // 0 = Play Area, 1 = Shop Area
    var shopTab by remember { mutableIntStateOf(0) }    // 0=Loot Box, 1=Champions, 2=Weapons, 3=Relics, 4=Upgrades, 5=Trophies
    var showChampionPicker by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showDailyQuests by remember { mutableStateOf(false) }
    var showCodex by remember { mutableStateOf(false) }
    var showFullscreenVideo by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    val dailyDayKey = DailyAndCodex.currentDayKey()
    val dailyModifier = remember(dailyDayKey) { DailyAndCodex.dailyModifierForDay(dailyDayKey) }
    val dailyQuests = remember(dailyDayKey) { DailyAndCodex.dailyQuestsForDay(dailyDayKey) }
    val hasClaimableQuest = remember(records.dailyDayKey, records.dailyProgress, records.dailyClaimedIds, dailyQuests) {
        if (records.dailyDayKey != dailyDayKey) false
        else dailyQuests.any { q ->
            q.id !in records.dailyClaimedIds && (records.dailyProgress[q.metric] ?: 0) >= q.target
        }
    }

    LaunchedEffect(Unit) {
        entered = true
    }

    val ownedHeroes = remember(records.unlockedHeroes) {
        HeroType.entries.filter { it.name in records.unlockedHeroes }.ifEmpty { listOf(HeroType.NEXI) }
    }
    val activeHero = if (selectedHero in ownedHeroes) selectedHero else ownedHeroes.first()
    val hasLootRewardsLeft = remember(records.unlockedHeroes, records.unlockedWeapons, records.heroLevels) {
        HeroType.entries.any { it.name !in records.unlockedHeroes } ||
            WeaponType.entries.any { it.name !in records.unlockedWeapons } ||
            HeroType.entries.any { records.heroUpgradeLevel(it.name) < GameCatalog.MAX_HERO_STAT_LEVEL }
    }
    val canAffordLootBox = hasLootRewardsLeft && records.silver >= lootBoxCost

    // Pressing back inside Shop or Fullscreen video returns to the Play Area
    BackHandler(enabled = showFullscreenVideo || (activeArea == 1 && !showChampionPicker && !showDailyQuests && !showCodex)) {
        if (showFullscreenVideo) {
            showFullscreenVideo = false
        } else {
            activeArea = 0
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val isLandscape = maxWidth > maxHeight
        val isNarrow = maxWidth < 380.dp
        val isShort = maxHeight < 700.dp

        // Epic Looping Battle Video of Nexi Fighting Mobs
        if (activeArea == 0) {
            EpicBattleVideoLoop(
                selectedHero = activeHero,
                isFullScreen = showFullscreenVideo,
                onToggleFullScreen = { showFullscreenVideo = !showFullscreenVideo },
                showControlsOverlay = showFullscreenVideo,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AsyncImage(
                model = R.drawable.img_nexi_banner,
                contentDescription = "Nexi's Playground arena key art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.36f,
            )
        }

        if (!showFullscreenVideo) {
            // Atmospheric scrim keeps UI razor-sharp while letting the live Nexi battle shine through
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = if (activeArea == 0) {
                                arrayOf(
                                    0.0f to ObsidianVoid.copy(alpha = 0.56f),
                                    0.28f to NightPlum.copy(alpha = 0.16f),
                                    0.64f to ObsidianVoid.copy(alpha = 0.50f),
                                    1.0f to ObsidianVoid.copy(alpha = 0.88f),
                                )
                            } else {
                                arrayOf(
                                    0.0f to ObsidianVoid.copy(alpha = 0.72f),
                                    0.30f to NightPlum.copy(alpha = 0.36f),
                                    0.68f to ObsidianVoid.copy(alpha = 0.80f),
                                    1.0f to ObsidianVoid.copy(alpha = 0.96f),
                                )
                            },
                        ),
                    ),
            )

            // Soft floating nexus dust overlay
            MenuAmbientOverlay(modifier = Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top bar with Silver / Best pills & crisp glass audio/settings buttons
                AnimatedVisibility(
                    visible = entered,
                    enter = fadeIn(tween(350)) + slideInVertically(tween(380)) { -it / 2 },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 960.dp else 560.dp)
                            .padding(horizontal = if (isNarrow) 12.dp else 16.dp, vertical = 6.dp),
                    ) {
                        TopStatusAndAudioRow(
                            records = records,
                            soundEnabled = soundEnabled,
                            musicEnabled = musicEnabled,
                            isFullscreen = isFullscreen,
                            onToggleFullscreen = onToggleFullscreen,
                            onToggleSound = onToggleSound,
                            onToggleMusic = onToggleMusic,
                            onOpenSettings = { showSettingsDialog = true },
                        )
                    }
                }

                // Main area content with smooth Play <-> Shop transitions
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = if (isLandscape) 960.dp else 560.dp)
                        .padding(horizontal = if (isNarrow) 12.dp else 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = activeArea,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith
                                (fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180)))
                        },
                        label = "area_switch",
                    ) { area ->
                        if (area == 0) {
                            PlayAreaContent(
                                entered = entered,
                                selectedHero = activeHero,
                                heroUpgradeLevel = records.heroUpgradeLevel(activeHero.name),
                                ownedCount = ownedHeroes.size,
                                difficulty = difficulty,
                                isLandscape = isLandscape,
                                isNarrow = isNarrow,
                                isShort = isShort,
                                isPcMode = records.controlMode == "pc",
                                onSelectDifficulty = onSelectDifficulty,
                                onOpenPicker = { showChampionPicker = true },
                                onWatchBattleVideo = { showFullscreenVideo = true },
                                dailyModifier = dailyModifier,
                                dailyChallengeEnabled = dailyChallengeEnabled,
                                hasClaimableQuest = hasClaimableQuest,
                                onToggleDailyChallenge = onToggleDailyChallenge,
                                onOpenDailyQuests = { showDailyQuests = true },
                                onOpenCodex = { showCodex = true },
                            )
                        } else {
                            TitleShopArea(
                                activeTab = shopTab,
                                onSelectTab = { shopTab = it },
                                selectedHero = selectedHero,
                                records = records,
                                lootBoxCost = lootBoxCost,
                                onSelectHero = onSelectHero,
                                onOpenLootBox = onOpenLootBox,
                                onUnlockRelic = onUnlockRelic,
                                onBuyMetaUpgrade = onBuyMetaUpgrade,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                // Bottom area switcher: PLAY | SHOP
                AnimatedVisibility(
                    visible = entered,
                    enter = fadeIn(tween(420, delayMillis = 120)) + slideInVertically(tween(420, delayMillis = 120)) { it / 2 },
                ) {
                    HomeAreaBottomBar(
                        activeArea = activeArea,
                        showShopDot = canAffordLootBox,
                        onSelectArea = { activeArea = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 600.dp else 560.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // Owned Champion Picker Modal
        AnimatedVisibility(
            visible = showChampionPicker,
            enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.8f)),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            ChampionPickerOverlay(
                ownedHeroes = ownedHeroes,
                selectedHero = selectedHero,
                totalHeroes = HeroType.entries.size,
                heroLevels = records.heroLevels,
                onSelectHero = onSelectHero,
                onConfirmPlay = {
                    showChampionPicker = false
                    onPlay()
                },
                onOpenShop = {
                    showChampionPicker = false
                    shopTab = 0
                    activeArea = 1
                },
                onDismiss = { showChampionPicker = false },
                difficulty = difficulty,
                onSelectDifficulty = onSelectDifficulty,
            )
        }

        if (pendingLootReward != null) {
            LootBoxOverlay(
                reward = pendingLootReward,
                canOpenAgain = canAffordLootBox,
                openAgainCost = lootBoxCost,
                onEquipHero = onEquipHeroFromLoot,
                onOpenAgain = onOpenLootBox,
                onDismiss = onClearLootReward,
            )
        }

        if (showSettingsDialog) {
            SettingsDialog(
                controlMode = records.controlMode,
                screenShakeEnabled = records.screenShakeEnabled,
                showKeyHints = records.showKeyHints,
                joystickFixed = records.joystickFixed,
                autoAim = records.autoAim,
                soundEnabled = soundEnabled,
                musicEnabled = musicEnabled,
                difficulty = difficulty,
                onSetControlMode = onSetControlMode,
                onSetScreenShake = onSetScreenShake,
                onSetShowKeyHints = onSetShowKeyHints,
                onSetJoystickFixed = onSetJoystickFixed,
                onSetAutoAim = onSetAutoAim,
                onToggleSound = onToggleSound,
                onToggleMusic = onToggleMusic,
                onSelectDifficulty = onSelectDifficulty,
                discordStatus = discordStatus,
                discordAppId = discordAppId,
                onSaveDiscordAppId = onSaveDiscordAppId,
                isFullscreen = isFullscreen,
                onToggleFullscreen = onToggleFullscreen,
                onDismiss = { showSettingsDialog = false },
            )
        }

        if (showDailyQuests) {
            DailyQuestsDialog(
                records = records,
                dailyChallengeEnabled = dailyChallengeEnabled,
                modifier = dailyModifier,
                quests = dailyQuests,
                onToggleDailyChallenge = onToggleDailyChallenge,
                onClaimQuest = onClaimDailyQuest,
                onDismiss = { showDailyQuests = false },
            )
        }

        if (showCodex) {
            CodexOverlay(
                records = records,
                onDismiss = { showCodex = false },
            )
        }
    }
}

@Composable
private fun MenuAmbientOverlay(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "menu_ambient")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient_drift",
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        for (i in 0 until 14) {
            val bx = ((i * 89 + 17) % 100) / 100f * w
            val by = ((i * 53 + 29) % 100) / 100f * h
            val x = bx + sin(drift + i * 1.1f) * 20f
            val y = by + cos(drift * 0.8f + i * 0.9f) * 18f
            val a = 0.08f + 0.14f * (0.5f + 0.5f * sin(drift * 1.5f + i))
            val col = if (i % 2 == 0) NexiCyan else AmberGold
            drawCircle(
                color = col.copy(alpha = a),
                radius = 2f + (i % 3) * 1.4f,
                center = Offset(x, y),
            )
        }
    }
}

@Composable
private fun PlayAreaContent(
    entered: Boolean,
    selectedHero: HeroType,
    heroUpgradeLevel: Int,
    ownedCount: Int,
    difficulty: Difficulty,
    isLandscape: Boolean,
    isNarrow: Boolean,
    isShort: Boolean,
    isPcMode: Boolean = false,
    onSelectDifficulty: (Difficulty) -> Unit,
    onOpenPicker: () -> Unit,
    onWatchBattleVideo: () -> Unit = {},
    dailyModifier: DailyModifier = DailyAndCodex.dailyModifierForDay(),
    dailyChallengeEnabled: Boolean = false,
    hasClaimableQuest: Boolean = false,
    onToggleDailyChallenge: () -> Unit = {},
    onOpenDailyQuests: () -> Unit = {},
    onOpenCodex: () -> Unit = {},
) {
    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AnimatedVisibility(
                    visible = entered,
                    enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = 0.78f)),
                ) {
                    BrandHeader(isNarrow = false, isShort = true)
                }
                Text(
                    text = "ROGUELITE ARENA  •  ${ownedCount} CHAMPION${if (ownedCount == 1) "" else "S"}",
                    color = Color(selectedHero.accentColor).copy(alpha = 0.92f),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
                )
                AnimatedVisibility(
                    visible = entered,
                    enter = fadeIn(tween(460, delayMillis = 90)) + slideInVertically(tween(420, delayMillis = 90)) { it / 4 },
                ) {
                    SelectedChampionStageCard(
                        hero = selectedHero,
                        upgradeLevel = heroUpgradeLevel,
                        ownedCount = ownedCount,
                        isCompact = true,
                        isPcMode = isPcMode,
                        onClick = onOpenPicker,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                QuickMetaActionsRow(
                    dailyModifier = dailyModifier,
                    dailyChallengeEnabled = dailyChallengeEnabled,
                    hasClaimableQuest = hasClaimableQuest,
                    onToggleDailyChallenge = onToggleDailyChallenge,
                    onOpenDailyQuests = onOpenDailyQuests,
                    onOpenCodex = onOpenCodex,
                )
                Spacer(Modifier.height(16.dp))
                PlayHeroButton(
                    text = if (isPcMode) "${stringResource(R.string.action_play)} [ENTER]" else stringResource(R.string.action_play),
                    onClick = onOpenPicker,
                    height = 58.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(if (isShort) 2.dp else 8.dp))
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.75f)),
            ) {
                BrandHeader(isNarrow = isNarrow, isShort = isShort)
            }
            Text(
                text = "ROGUELITE ARENA  •  ${ownedCount} CHAMPION${if (ownedCount == 1) "" else "S"}",
                color = Color(selectedHero.accentColor).copy(alpha = 0.92f),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {

                QuickMetaActionsRow(
                    dailyModifier = dailyModifier,
                    dailyChallengeEnabled = dailyChallengeEnabled,
                    hasClaimableQuest = hasClaimableQuest,
                    onToggleDailyChallenge = onToggleDailyChallenge,
                    onOpenDailyQuests = onOpenDailyQuests,
                    onOpenCodex = onOpenCodex,
                )
            }
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(460, delayMillis = 100)) + slideInVertically(tween(420, delayMillis = 100)) { it / 5 },
            ) {
                SelectedChampionStageCard(
                    hero = selectedHero,
                    upgradeLevel = heroUpgradeLevel,
                    ownedCount = ownedCount,
                    isCompact = isShort,
                    isPcMode = isPcMode,
                    onClick = onOpenPicker,
                )
            }
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn(tween(460, delayMillis = 180)) + slideInVertically(tween(420, delayMillis = 180)) { it / 4 },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (isShort) 8.dp else 12.dp),
                ) {
                    PlayHeroButton(
                        text = if (isPcMode) "${stringResource(R.string.action_play)} [ENTER]" else stringResource(R.string.action_play),
                        onClick = onOpenPicker,
                        height = if (isShort) 54.dp else 62.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
private fun BattleVideoPillButton(onClick: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "live_pill")
    val pulse by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "live_dot_pulse",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(stiffness = 700f), label = "video_pill_scale")

    Box(
        modifier = Modifier
            .height(48.dp)
            .scale(scale)
            .testTag("watch_battle_video_button")
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = 48.dp, color = NexiCyan.copy(alpha = 0.3f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF0A1D33).copy(alpha = 0.86f), Color(0xFF15294A).copy(alpha = 0.86f)),
                    ),
                )
                .border(1.2.dp, NexiCyan.copy(alpha = 0.48f + pulse * 0.36f), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = pulse }
                    .background(Color(0xFFFF3B6B), CircleShape),
            )
            Spacer(Modifier.width(7.dp))
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = NexiCyan,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "WATCH LIVE BATTLE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = CreamParchment,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.1.sp,
                ),
            )
        }
    }
}

@Composable
private fun QuickMetaActionsRow(
    dailyModifier: DailyModifier,
    dailyChallengeEnabled: Boolean,
    hasClaimableQuest: Boolean,
    onToggleDailyChallenge: () -> Unit,
    onOpenDailyQuests: () -> Unit,
    onOpenCodex: () -> Unit,
) {
    val modColor = Color(dailyModifier.accentHex)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .height(48.dp)
                .testTag("open_daily_quests_button")
                .clickable(onClick = onOpenDailyQuests),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianVoid.copy(alpha = 0.78f))
                    .border(
                        1.4.dp,
                        if (hasClaimableQuest) AmberGold else NexiCyan.copy(alpha = 0.55f),
                        RoundedCornerShape(18.dp),
                    )
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.TaskAlt, "Daily Quests", tint = if (hasClaimableQuest) AmberGold else NexiCyan, modifier = Modifier.size(15.dp))
                Text(
                    text = "QUESTS",
                    color = CreamParchment,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                )
                if (hasClaimableQuest) {
                    Box(modifier = Modifier.size(7.dp).background(AmberGold, CircleShape))
                }
            }
        }

        Box(
            modifier = Modifier
                .height(48.dp)
                .testTag("toggle_daily_challenge_pill")
                .clickable(onClick = onToggleDailyChallenge),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (dailyChallengeEnabled) modColor.copy(alpha = 0.28f) else ObsidianVoid.copy(alpha = 0.78f))
                    .border(
                        if (dailyChallengeEnabled) 2.dp else 1.2.dp,
                        if (dailyChallengeEnabled) modColor else modColor.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp),
                    )
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.Bolt, "Daily Challenge", tint = modColor, modifier = Modifier.size(14.dp))
                Text(
                    text = if (dailyChallengeEnabled) "DAILY ON" else "DAILY",
                    color = if (dailyChallengeEnabled) CreamParchment else modColor,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                )
            }
        }

        Box(
            modifier = Modifier
                .height(48.dp)
                .testTag("open_codex_button")
                .clickable(onClick = onOpenCodex),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianVoid.copy(alpha = 0.78f))
                    .border(1.4.dp, AmberGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.MenuBook, "Codex", tint = AmberGold, modifier = Modifier.size(15.dp))
                Text(
                    text = "CODEX",
                    color = CreamParchment,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                )
            }
        }
    }
}

@Composable
private fun BrandHeader(isNarrow: Boolean, isShort: Boolean) {
    val inf = rememberInfiniteTransition(label = "brand_header")
    val shimmerX by inf.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "title_shimmer",
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "title_glow",
    )
    val floatY by inf.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "title_float",
    )

    val titleBrush = Brush.linearGradient(
        colorStops = arrayOf(
            (shimmerX - 0.35f).coerceIn(0f, 1f) to Color(0xFFFFB224),
            shimmerX.coerceIn(0f, 1f) to Color(0xFFFFF6D6),
            (shimmerX + 0.35f).coerceIn(0f, 1f) to Color(0xFFFF9E1B),
        ),
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.offset(y = floatY.dp),
    ) {
        // Flanking cyber energy accent lines + Nexi emblem subtitle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(if (isNarrow) 26.dp else 40.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(listOf(Color.Transparent, NexiCyan.copy(alpha = glowPulse))),
                        CircleShape,
                    ),
            )
            Text(
                text = "NEXI'S",
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = NexiCyan,
                    letterSpacing = if (isNarrow) 5.5.sp else 7.5.sp,
                    fontSize = if (isShort) 15.sp else 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(
                        color = NexiCyan.copy(alpha = 0.72f * glowPulse),
                        offset = Offset.Zero,
                        blurRadius = 18f,
                    ),
                ),
            )
            Box(
                modifier = Modifier
                    .width(if (isNarrow) 26.dp else 40.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(listOf(NexiCyan.copy(alpha = glowPulse), Color.Transparent)),
                        CircleShape,
                    ),
            )
        }

        Spacer(Modifier.height(2.dp))

        // Shimmering metallic-gold title with crisp depth shadow
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "PLAYGROUND",
                style = MaterialTheme.typography.displaySmall.copy(
                    color = ObsidianVoid.copy(alpha = 0.82f),
                    letterSpacing = if (isNarrow) 1.6.sp else 3.2.sp,
                    fontSize = when {
                        isShort -> 31.sp
                        isNarrow -> 34.sp
                        else -> 42.sp
                    },
                    fontWeight = FontWeight.Black,
                ),
                modifier = Modifier.offset(x = 0.dp, y = 3.dp),
                maxLines = 1,
            )
            Text(
                text = "PLAYGROUND",
                style = MaterialTheme.typography.displaySmall.copy(
                    brush = titleBrush,
                    letterSpacing = if (isNarrow) 1.6.sp else 3.2.sp,
                    fontSize = when {
                        isShort -> 31.sp
                        isNarrow -> 34.sp
                        else -> 42.sp
                    },
                    fontWeight = FontWeight.Black,
                    shadow = Shadow(
                        color = AmberGold.copy(alpha = 0.55f * glowPulse),
                        offset = Offset.Zero,
                        blurRadius = 22f,
                    ),
                ),
                maxLines = 1,
            )
        }

        Spacer(Modifier.height(5.dp))

        // Frosted tagline pill
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(ObsidianVoid.copy(alpha = 0.58f))
                .border(1.dp, GlassBorder, CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Bolt, null, tint = AmberGold, modifier = Modifier.size(12.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = CreamParchment.copy(alpha = 0.90f),
                    letterSpacing = 0.9.sp,
                    fontSize = if (isNarrow) 9.5.sp else 11.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SelectedChampionStageCard(
    hero: HeroType,
    upgradeLevel: Int,
    ownedCount: Int,
    isCompact: Boolean,
    isPcMode: Boolean = false,
    onClick: () -> Unit,
) {
    val upgStats = GameCatalog.heroUpgradedStats(hero, upgradeLevel)
    val accent by animateColorAsState(Color(hero.accentColor), tween(300), label = "hero_accent")
    val abilityCol by animateColorAsState(Color(hero.abilityColorHex), tween(300), label = "hero_ability_col")
    val inf = rememberInfiniteTransition(label = "champion_stage")
    val ringRot by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_rot",
    )
    val bobY by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hero_bob",
    )
    val glowBreath by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hero_glow",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 750f),
        label = "card_scale",
    )

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(cardScale)
            .testTag("selected_champion_card")
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        GlassPanelElevated.copy(alpha = 0.76f),
                        GlassDeep.copy(alpha = 0.84f),
                    ),
                ),
            )
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.85f * glowBreath),
                        GlassBorder,
                        NexiCyan.copy(alpha = 0.55f),
                        accent.copy(alpha = 0.65f),
                    ),
                ),
                shape = shape,
            )
            .drawWithContent {
                drawContent()
                // Crisp luminous top edge highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.65f * glowBreath), Color.White.copy(alpha = 0.55f), accent.copy(alpha = 0.65f * glowBreath), Color.Transparent),
                    ),
                    start = Offset(0f, 1.5f),
                    end = Offset(size.width, 1.5f),
                    strokeWidth = 2.4f,
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = accent.copy(alpha = 0.25f)),
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = if (isCompact) 12.dp else 18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Animated Hero Pedestal Stage
            val stageSize = if (isCompact) 104.dp else 128.dp
            Box(
                modifier = Modifier.size(stageSize),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.44f

                    // Breathing radial aura behind champion
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.34f * glowBreath),
                                abilityCol.copy(alpha = 0.14f * glowBreath),
                                Color.Transparent,
                            ),
                            center = c,
                            radius = r * 1.18f,
                        ),
                        center = c,
                        radius = r * 1.18f,
                    )

                    // Ground pedestal ellipse underneath floating champion
                    val pedY = size.height * 0.86f
                    val shadowScale = (1f - (bobY + 5f) / 10f * 0.16f)
                    drawOval(
                        color = ObsidianVoid.copy(alpha = 0.58f * shadowScale),
                        topLeft = Offset(c.x - r * 0.62f * shadowScale, pedY - 7f),
                        size = Size(r * 1.24f * shadowScale, 14f),
                    )
                    drawOval(
                        color = accent.copy(alpha = 0.45f * glowBreath),
                        topLeft = Offset(c.x - r * 0.72f, pedY - 9f),
                        size = Size(r * 1.44f, 18f),
                        style = Stroke(width = 2.0f),
                    )

                    // Outer rotating cyber ring arcs
                    withTransform({ rotate(ringRot, pivot = c) }) {
                        for (k in 0 until 3) {
                            drawArc(
                                color = accent.copy(alpha = 0.68f),
                                startAngle = k * 120f + 12f,
                                sweepAngle = 68f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = 3.0f, cap = StrokeCap.Round),
                            )
                        }
                    }

                    // Inner counter-rotating ring arcs
                    withTransform({ rotate(-ringRot * 1.35f, pivot = c) }) {
                        val ir = r * 0.82f
                        for (k in 0 until 2) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.36f * glowBreath),
                                startAngle = k * 180f + 22f,
                                sweepAngle = 52f,
                                useCenter = false,
                                topLeft = Offset(c.x - ir, c.y - ir),
                                size = Size(ir * 2f, ir * 2f),
                                style = Stroke(width = 1.8f, cap = StrokeCap.Round),
                            )
                        }
                    }

                    // Orbiting energy sparks around pedestal
                    for (s in 0 until 4) {
                        val a = (ringRot * PI.toFloat() / 180f) * (if (s % 2 == 0) 1.2f else -1.0f) + s * (PI.toFloat() / 2f)
                        val ox = c.x + cos(a) * r * (if (s % 2 == 0) 1.02f else 0.85f)
                        val oy = c.y + sin(a) * r * (if (s % 2 == 0) 1.02f else 0.85f)
                        drawCircle(
                            color = if (s % 2 == 0) accent else Color.White,
                            radius = if (s % 2 == 0) 4.2f else 2.6f,
                            center = Offset(ox, oy),
                        )
                    }
                }

                // Floating champion portrait with smooth switch transition
                AnimatedContent(
                    targetState = hero,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = 0.72f))) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.88f))
                    },
                    label = "hero_avatar_swap",
                ) { currentHero ->
                    HeroAvatarCanvas(
                        hero = currentHero,
                        modifier = Modifier
                            .size(if (isCompact) 76.dp else 94.dp)
                            .offset(y = bobY.dp),
                        showPedestalGlow = false,
                    )
                }
            }

            Spacer(Modifier.height(if (isCompact) 6.dp else 8.dp))

            // Name + Role pill + Shield badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = hero.displayName,
                    color = CreamParchment,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isCompact) 20.sp else 23.sp,
                        letterSpacing = 0.5.sp,
                    ),
                )
                RarityPill(hero.title, accent)
                if (upgradeLevel > 0) {
                    RarityPill("+$upgradeLevel", LimeXp)
                }
                if (hero.bonusStats.maxShield > 0) {
                    Icon(Icons.Rounded.Shield, "Starts with shield", tint = NexiCyan, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(4.dp))

            // Compact stat chips row (HP, SPD, Starter Weapon)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HeroMiniStat(
                    icon = Icons.Rounded.Favorite,
                    label = "${upgStats.maxHp.roundToInt()}",
                    tint = Color(0xFFFF6B8B),
                )
                HeroMiniStat(
                    icon = Icons.Rounded.Speed,
                    label = "${(upgStats.speed * 10f).roundToInt() / 10f}",
                    tint = LimeXp,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianVoid.copy(alpha = 0.62f))
                        .border(1.dp, Color(hero.startingWeapon.accentHex).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WeaponIconCanvas(
                        type = hero.startingWeapon,
                        modifier = Modifier.size(16.dp),
                        animate = true,
                    )
                    Text(
                        text = hero.startingWeapon.displayName,
                        color = CreamParchment.copy(alpha = 0.90f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.height(if (isCompact) 6.dp else 8.dp))

            // Signature ability pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.72f))
                    .border(1.dp, abilityCol.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = upgradeIcon(hero.abilityIconKey),
                    contentDescription = hero.abilityName,
                    tint = abilityCol,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "${hero.abilityName}: ${hero.abilityDesc}",
                    color = lighten(abilityCol, 0.22f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(if (isCompact) 6.dp else 8.dp))

            // Interactive switch cue
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.SwapHoriz, null, tint = NexiCyan.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                Text(
                    text = if (isPcMode) "CLICK TO SWITCH • $ownedCount OWNED" else "TAP TO SWITCH • $ownedCount OWNED",
                    color = NexiCyan.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    icon: ImageVector,
    label: String,
    tint: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianVoid.copy(alpha = 0.62f))
            .border(1.dp, tint.copy(alpha = 0.40f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            color = CreamParchment.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun PlayHeroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 60.dp,
) {
    val inf = rememberInfiniteTransition(label = "play_hero_btn")
    val sheen by inf.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "play_sheen",
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "play_glow",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 700f),
        label = "play_press_scale",
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .testTag("play_button")
            .drawWithContent {
                // Soft breathing amber glow halo radiating beneath the button
                drawRoundRect(
                    color = AmberGold.copy(alpha = 0.28f * glowPulse),
                    topLeft = Offset(-5f, -3f),
                    size = Size(size.width + 10f, size.height + 8f),
                    cornerRadius = CornerRadius(19.dp.toPx()),
                )
                drawContent()
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFDC7A), AmberGold, AmberGoldDark),
                ),
            )
            .border(1.6.dp, Color(0xFFFFF3C4).copy(alpha = 0.85f), shape)
            .drawWithContent {
                drawContent()
                // Sweeping diagonal light sheen across the button face
                val sx = sheen * size.width
                val band = size.width * 0.22f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.36f),
                            Color.Transparent,
                        ),
                        start = Offset(sx - band, 0f),
                        end = Offset(sx + band, size.height),
                    ),
                )
                // Top specular hairline
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.72f), Color.Transparent),
                    ),
                    start = Offset(0f, 1.5f),
                    end = Offset(size.width, 1.5f),
                    strokeWidth = 2f,
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = ObsidianVoid,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                color = ObsidianVoid,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.0.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HomeAreaBottomBar(
    activeArea: Int,
    showShopDot: Boolean = false,
    onSelectArea: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .clip(RoundedCornerShape(18.dp))
            .background(GlassPanel.copy(alpha = 0.92f))
            .border(1.2.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HomeAreaNavItem(
            label = "PLAY",
            icon = if (activeArea == 0) Icons.Rounded.SportsEsports else Icons.Outlined.SportsEsports,
            selected = activeArea == 0,
            accent = AmberGold,
            tag = "nav_play_area",
            onClick = { onSelectArea(0) },
            modifier = Modifier.weight(1f),
        )
        HomeAreaNavItem(
            label = "SHOP",
            icon = if (activeArea == 1) Icons.Rounded.Storefront else Icons.Outlined.Storefront,
            selected = activeArea == 1,
            accent = NexiCyan,
            showBadge = showShopDot && activeArea != 1,
            tag = "nav_shop_area",
            onClick = { onSelectArea(1) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeAreaNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBadge: Boolean = false,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(220),
        label = "nav_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) ObsidianVoid else CreamMuted,
        animationSpec = tween(220),
        label = "nav_fg",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(220),
        label = "nav_border",
    )

    Row(
        modifier = modifier
            .height(50.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = accent.copy(alpha = 0.28f)),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
            ),
        )
        if (showBadge) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(AmberGold, CircleShape),
            )
        }
    }
}

@Composable
private fun TopStatusAndAudioRow(
    records: PlayerRecords,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TopPill(
                icon = Icons.Rounded.Diamond,
                label = "SILVER",
                value = "${records.silver}",
                accent = SilverAccent,
            )
            if (records.bestWave > 0) {
                TopPill(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "BEST",
                    value = "F${records.bestWave}",
                    accent = AmberGold,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (onToggleFullscreen != null) {
                TopGlassActionIcon(
                    icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = if (isFullscreen) "Exit Fullscreen (F11)" else "Fullscreen (F11)",
                    tint = if (isFullscreen) AmberGold else NexiCyan,
                    active = isFullscreen,
                    tag = "title_fullscreen_toggle",
                    onClick = onToggleFullscreen,
                )
            }
            TopGlassActionIcon(
                icon = Icons.Rounded.Settings,
                contentDescription = "Game Settings",
                tint = NexiCyan,
                active = true,
                tag = "title_settings_button",
                onClick = onOpenSettings,
            )
            TopGlassActionIcon(
                icon = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                contentDescription = stringResource(R.string.label_music),
                tint = if (musicEnabled) NexiCyan else CreamMuted,
                active = musicEnabled,
                tag = "title_music_toggle",
                onClick = onToggleMusic,
            )
            TopGlassActionIcon(
                icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.label_sound),
                tint = if (soundEnabled) AmberGold else CreamMuted,
                active = soundEnabled,
                tag = "title_sound_toggle",
                onClick = onToggleSound,
            )
        }
    }
}

@Composable
private fun TopGlassActionIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(GlassDeep.copy(alpha = 0.86f))
                .border(1.dp, if (active) tint.copy(alpha = 0.45f) else GlassBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun DifficultyBar(
    difficulty: Difficulty,
    onSelectDifficulty: (Difficulty) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassDeep.copy(alpha = 0.88f))
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Difficulty.entries.forEach { diff ->
            val selected = diff == difficulty
            val accent = when (diff) {
                Difficulty.CHILL -> NexiCyan
                Difficulty.NORMAL -> AmberGold
                Difficulty.CHAOS -> ChiliRed
            }
            val bg by animateColorAsState(
                targetValue = if (selected) accent else Color.Transparent,
                animationSpec = tween(200),
                label = "diff_bg_${diff.id}",
            )
            val fg by animateColorAsState(
                targetValue = if (selected) ObsidianVoid else CreamMuted,
                animationSpec = tween(200),
                label = "diff_fg_${diff.id}",
            )
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.0f else 0.96f,
                animationSpec = spring(stiffness = 600f),
                label = "diff_scale_${diff.id}",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .scale(scale)
                    .testTag("diff_${diff.id}")
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) Color.White.copy(alpha = 0.4f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = accent.copy(alpha = 0.25f)),
                    ) { onSelectDifficulty(diff) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = diff.label,
                    color = fg,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TopPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GlassDeep.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            color = CreamMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.7.sp),
        )
        Text(
            text = value,
            color = accent,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}
