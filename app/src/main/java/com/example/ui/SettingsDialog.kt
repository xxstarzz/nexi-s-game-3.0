package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.Difficulty

/**
 * High-polish Settings dialog featuring dedicated PC Settings and Mobile Settings tabs.
 */
@Composable
fun SettingsDialog(
    controlMode: String, // "mobile" or "pc"
    screenShakeEnabled: Boolean,
    showKeyHints: Boolean,
    joystickFixed: Boolean,
    autoAim: Boolean,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    difficulty: Difficulty,
    onSetControlMode: (String) -> Unit,
    onSetScreenShake: (Boolean) -> Unit,
    onSetShowKeyHints: (Boolean) -> Unit,
    onSetJoystickFixed: (Boolean) -> Unit,
    onSetAutoAim: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    discordStatus: String? = null,
    discordAppId: String = "",
    onSaveDiscordAppId: ((String) -> Unit)? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    // Current active tab in settings: "mobile" or "pc"
    var selectedTab by remember(controlMode) { mutableStateOf(if (controlMode == "pc") "pc" else "mobile") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.verticalGradient(
                            listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFF00E5FF).copy(alpha = 0.3f))
                        )
                    ),
                    RoundedCornerShape(24.dp)
                )
                .testTag("settings_dialog"),
            color = Color(0xFF0C1022)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with title and close icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "GAME SETTINGS",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Customize controls and experience",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF90CAF9)
                            )
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_settings_dialog")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x33FFFFFF),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Mode Tabs: [💻 PC Settings] vs [📱 Mobile Settings]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF161C33), RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // PC Tab (Primary)
                    SettingsTabButton(
                        title = "PC Settings",
                        icon = Icons.Default.Computer,
                        selected = selectedTab == "pc",
                        isActiveMode = controlMode == "pc",
                        testTag = "settings_tab_pc",
                        modifier = Modifier.weight(1f)
                    ) {
                        selectedTab = "pc"
                    }

                    // Mobile Tab
                    SettingsTabButton(
                        title = "Mobile Settings",
                        icon = Icons.Default.PhoneAndroid,
                        selected = selectedTab == "mobile",
                        isActiveMode = controlMode == "mobile",
                        testTag = "settings_tab_mobile",
                        modifier = Modifier.weight(1f)
                    ) {
                        selectedTab = "mobile"
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Tab Content
                if (selectedTab == "mobile") {
                    MobileSettingsContent(
                        isMobileActive = controlMode == "mobile",
                        joystickFixed = joystickFixed,
                        screenShakeEnabled = screenShakeEnabled,
                        soundEnabled = soundEnabled,
                        musicEnabled = musicEnabled,
                        difficulty = difficulty,
                        onActivateMobilePreset = { onSetControlMode("mobile") },
                        onSetJoystickFixed = onSetJoystickFixed,
                        onSetScreenShake = onSetScreenShake,
                        onToggleSound = onToggleSound,
                        onToggleMusic = onToggleMusic,
                        onSelectDifficulty = onSelectDifficulty
                    )
                } else {
                    PcSettingsContent(
                        isPcActive = controlMode == "pc",
                        showKeyHints = showKeyHints,
                        autoAim = autoAim,
                        screenShakeEnabled = screenShakeEnabled,
                        soundEnabled = soundEnabled,
                        musicEnabled = musicEnabled,
                        difficulty = difficulty,
                        discordStatus = discordStatus,
                        discordAppId = discordAppId,
                        onSaveDiscordAppId = onSaveDiscordAppId,
                        isFullscreen = isFullscreen,
                        onToggleFullscreen = onToggleFullscreen,
                        onActivatePcPreset = { onSetControlMode("pc") },
                        onSetShowKeyHints = onSetShowKeyHints,
                        onSetAutoAim = onSetAutoAim,
                        onSetScreenShake = onSetScreenShake,
                        onToggleSound = onToggleSound,
                        onToggleMusic = onToggleMusic,
                        onSelectDifficulty = onSelectDifficulty
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Done Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_done_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00E5FF),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "APPLY & CLOSE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTabButton(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    isActiveMode: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color(0xFF00E5FF) else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                        color = if (selected) Color.Black else Color.White
                    )
                )
                if (isActiveMode) {
                    Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color(0xFF004D40) else Color(0xFF00E5FF)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileSettingsContent(
    isMobileActive: Boolean,
    joystickFixed: Boolean,
    screenShakeEnabled: Boolean,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    difficulty: Difficulty,
    onActivateMobilePreset: () -> Unit,
    onSetJoystickFixed: (Boolean) -> Unit,
    onSetScreenShake: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Preset Status Card
        ModePresetCard(
            title = "Mobile Touch Controls",
            description = "Optimized for touchscreens with on-screen virtual controls and responsive touch steering.",
            isActive = isMobileActive,
            activeButtonLabel = "ACTIVE TOUCH MODE",
            inactiveButtonLabel = "SET AS ACTIVE MODE",
            testTag = "activate_mobile_preset",
            onActivate = onActivateMobilePreset
        )

        // Joystick Style Setting
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Virtual Joystick Style",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = if (joystickFixed) "Fixed stick in bottom-left corner" else "Floating dynamic stick (touch anywhere)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFB0BEC5),
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (joystickFixed) "Fixed" else "Dynamic",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Switch(
                        checked = joystickFixed,
                        onCheckedChange = onSetJoystickFixed,
                        modifier = Modifier.testTag("toggle_joystick_fixed"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00E5FF),
                            checkedTrackColor = Color(0xFF004D40)
                        )
                    )
                }
            }
        }

        // Screen Shake Setting
        ShakeAndAudioSettings(
            screenShakeEnabled = screenShakeEnabled,
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
            difficulty = difficulty,
            onSetScreenShake = onSetScreenShake,
            onToggleSound = onToggleSound,
            onToggleMusic = onToggleMusic,
            onSelectDifficulty = onSelectDifficulty
        )

        // Mobile Gameplay Hint
        HintCard(
            text = "Mobile Tip: Drag anywhere on the left side of the arena to steer your hero with smooth 360-degree analog control. Tap Dash to phase through lasers and slam to clear mob swarms!"
        )
    }
}

@Composable
private fun PcSettingsContent(
    isPcActive: Boolean,
    showKeyHints: Boolean,
    autoAim: Boolean,
    screenShakeEnabled: Boolean,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    difficulty: Difficulty,
    discordStatus: String? = null,
    discordAppId: String = "",
    onSaveDiscordAppId: ((String) -> Unit)? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onActivatePcPreset: () -> Unit,
    onSetShowKeyHints: (Boolean) -> Unit,
    onSetAutoAim: (Boolean) -> Unit,
    onSetScreenShake: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Preset Status Card
        ModePresetCard(
            title = "PC Keyboard & Mouse Mode",
            description = "Full keyboard + cursor controls: WASD movement, Mouse cursor aiming (Hold LMB to lock aim), RMB ability, Space Dash, Scroll zoom, and keycap hints.",
            isActive = isPcActive,
            activeButtonLabel = "ACTIVE PC MODE",
            inactiveButtonLabel = "SET AS ACTIVE MODE",
            testTag = "activate_pc_preset",
            onActivate = onActivatePcPreset
        )

        if (onToggleFullscreen != null) {
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Display Mode [F11]",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Text(
                                text = if (isFullscreen) "Fullscreen borderless arena" else "Windowed (1280x720+ resizable)",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFFB0BEC5),
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }

                    Button(
                        onClick = onToggleFullscreen,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("toggle_fullscreen_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFullscreen) Color(0xFF1E3A8A) else Color(0xFF00E5FF),
                            contentColor = if (isFullscreen) Color.White else Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isFullscreen) "WINDOWED" else "FULLSCREEN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        if (onSaveDiscordAppId != null) {
            DiscordRichPresenceCard(
                status = discordStatus ?: "Waiting for Discord app",
                savedAppId = discordAppId,
                onSaveAppId = onSaveDiscordAppId
            )
        }

        // Keybindings Chart
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(BorderStroke(1.dp, Color(0xFF3949AB)), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141938)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = null,
                        tint = Color(0xFF80D8FF),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PC Keybindings & Mouse Reference",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                KeyBindingRow(action = "Move Hero", keys = listOf("W A S D", "Arrows"))
                KeyBindingRow(action = "Cursor Aim / Lock", keys = listOf("Mouse", "Hold LMB"))
                KeyBindingRow(action = "Hero Ability (Slam)", keys = listOf("RMB", "E", "F", "Q"))
                KeyBindingRow(action = "Dash / Evade", keys = listOf("SPACE", "Shift"))
                KeyBindingRow(action = "Toggle Auto / Mouse Aim", keys = listOf("K"))
                KeyBindingRow(action = "Camera Zoom / Reset", keys = listOf("Scroll", "=", "-", "0 / MMB"))
                KeyBindingRow(action = "Minimap / Fullscreen", keys = listOf("TAB", "F11"))
                KeyBindingRow(action = "Draft & Shop Hotkeys", keys = listOf("1-6", "R", "ENTER"))
                KeyBindingRow(action = "Pause / Resume", keys = listOf("ESC", "P"))
            }
        }

        // Show Key Badges on HUD Toggle
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = null,
                        tint = Color(0xFF80D8FF),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "HUD Key Hint Badges",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Show [SPACE], [E], [TAB], [1-6] keycap badges",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFB0BEC5),
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                Switch(
                    checked = showKeyHints,
                    onCheckedChange = onSetShowKeyHints,
                    modifier = Modifier.testTag("toggle_key_hints"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF80D8FF),
                        checkedTrackColor = Color(0xFF1565C0)
                    )
                )
            }
        }

        // Auto-Aim Targeting Toggle
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = Color(0xFF69F0AE),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Smart Auto-Aim [K]",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = if (autoAim) "Locks nearest foe automatically (Hold LMB for cursor aim)" else "Full mouse cursor aiming (weapons & abilities follow reticle)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFB0BEC5),
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                Switch(
                    checked = autoAim,
                    onCheckedChange = onSetAutoAim,
                    modifier = Modifier.testTag("toggle_auto_aim"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF69F0AE),
                        checkedTrackColor = Color(0xFF1B5E20)
                    )
                )
            }
        }

        // Screen Shake and Audio
        ShakeAndAudioSettings(
            screenShakeEnabled = screenShakeEnabled,
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
            difficulty = difficulty,
            onSetScreenShake = onSetScreenShake,
            onToggleSound = onToggleSound,
            onToggleMusic = onToggleMusic,
            onSelectDifficulty = onSelectDifficulty
        )

        // PC Gameplay Hint
        HintCard(
            text = "PC Pro Tip: Move with WASD while aiming with your mouse. Even with Smart Auto-Aim enabled, holding Left Click locks your shots onto the cursor — and pressing K switches to full cursor aiming anytime."
        )
    }
}

@Composable
private fun DiscordRichPresenceCard(
    status: String,
    savedAppId: String,
    onSaveAppId: (String) -> Unit
) {
    var appIdDraft by remember(savedAppId) { mutableStateOf(savedAppId) }
    val statusColor = when {
        status.startsWith("Connected") -> Color(0xFF4ADE80)
        status.startsWith("Needs") -> Color(0xFFFBBF24)
        status.startsWith("Invalid") || status.contains("rejected", ignoreCase = true) -> Color(0xFFF87171)
        else -> Color(0xFF80D8FF)
    }

    SettingsCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = Color(0xFF818CF8),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Discord Activity Icon",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "1. Under Rich Presence -> Art Assets -> Rich Presence Assets, click Add Image(s) and upload nexi_discord_icon.png named \"nexi_icon\".\n2. Paste your Application ID from General Information below and click SAVE ID.\n3. Remove any manual entry in Discord Settings -> Registered Games.",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = appIdDraft,
                    onValueChange = { input ->
                        appIdDraft = input.filter { it.isDigit() }.take(24)
                    },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Discord Application ID",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF78909C))
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF818CF8),
                        unfocusedBorderColor = Color(0x44FFFFFF),
                        focusedContainerColor = Color(0xFF0F1428),
                        unfocusedContainerColor = Color(0xFF0F1428),
                        cursorColor = Color(0xFF00E5FF)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discord_app_id_input")
                )

                Button(
                    onClick = { onSaveAppId(appIdDraft) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_discord_app_id"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF5865F2),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "SAVE ID",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePresetCard(
    title: String,
    description: String,
    isActive: Boolean,
    activeButtonLabel: String,
    inactiveButtonLabel: String,
    testTag: String,
    onActivate: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                BorderStroke(
                    1.5.dp,
                    if (isActive) Color(0xFF00E5FF) else Color(0x33FFFFFF)
                ),
                RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFF0F2644) else Color(0xFF161A2E)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF00E5FF),
                        contentColor = Color.Black
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFFB0BEC5),
                    fontSize = 12.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onActivate,
                enabled = !isActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isActive) Color(0xFF00E5FF).copy(alpha = 0.25f) else Color(0xFF00E5FF),
                    disabledContainerColor = Color(0xFF00E5FF).copy(alpha = 0.15f),
                    contentColor = if (isActive) Color(0xFF80D8FF) else Color.Black,
                    disabledContentColor = Color(0xFF80D8FF)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (isActive) activeButtonLabel else inactiveButtonLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun KeyBindingRow(action: String, keys: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = action,
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color(0xFFCFD8DC),
                fontWeight = FontWeight.Medium
            )
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            keys.forEach { key ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF263238),
                    border = BorderStroke(1.dp, Color(0xFF546E7A))
                ) {
                    Text(
                        text = key,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color(0xFF80D8FF)
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShakeAndAudioSettings(
    screenShakeEnabled: Boolean,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    difficulty: Difficulty,
    onSetScreenShake: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit
) {
    // Screen Shake
    SettingsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Vibration,
                    contentDescription = null,
                    tint = Color(0xFFFFB74D),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Screen Impact Shake",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = if (screenShakeEnabled) "Camera rumbles on heavy boss attacks and hits" else "Camera remains static",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFFB0BEC5),
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Switch(
                checked = screenShakeEnabled,
                onCheckedChange = onSetScreenShake,
                modifier = Modifier.testTag("toggle_screen_shake"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFFFFB74D),
                    checkedTrackColor = Color(0xFFE65100)
                )
            )
        }
    }

    // Audio Toggles
    SettingsCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Audio & Sound Effects",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onToggleSound,
                    shape = RoundedCornerShape(10.dp),
                    color = if (soundEnabled) Color(0xFF1E3A8A) else Color(0xFF263238),
                    border = BorderStroke(1.dp, if (soundEnabled) Color(0xFF60A5FA) else Color(0x33FFFFFF)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_sound")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Sound FX",
                            tint = if (soundEnabled) Color(0xFF93C5FD) else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (soundEnabled) "SFX: ON" else "SFX: OFF",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (soundEnabled) Color.White else Color.Gray
                            )
                        )
                    }
                }

                Surface(
                    onClick = onToggleMusic,
                    shape = RoundedCornerShape(10.dp),
                    color = if (musicEnabled) Color(0xFF581C87) else Color(0xFF263238),
                    border = BorderStroke(1.dp, if (musicEnabled) Color(0xFFC084FC) else Color(0x33FFFFFF)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_music")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            contentDescription = "Music",
                            tint = if (musicEnabled) Color(0xFFE9D5FF) else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (musicEnabled) "BGM: ON" else "BGM: OFF",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (musicEnabled) Color.White else Color.Gray
                            )
                        )
                    }
                }
            }
        }
    }

    // Difficulty Setting
    SettingsCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Combat Difficulty",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Difficulty.values().forEach { diff ->
                    val isSelected = difficulty == diff
                    Surface(
                        onClick = { onSelectDifficulty(diff) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Color(0xFF00E5FF) else Color(0xFF1E243D),
                        border = BorderStroke(1.dp, if (isSelected) Color(0xFF80D8FF) else Color(0x33FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("diff_option_${diff.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = diff.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                    color = if (isSelected) Color.Black else Color.White
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161A2E)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun HintCard(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.25f)), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A192F)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color(0xFF80D8FF),
                fontSize = 11.sp,
                lineHeight = 16.sp
            ),
            modifier = Modifier.padding(12.dp)
        )
    }
}
