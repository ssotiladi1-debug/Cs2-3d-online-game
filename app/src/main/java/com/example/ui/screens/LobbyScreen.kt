package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.BotDifficulty
import com.example.game.data.CareerStats
import com.example.game.data.GameMode
import com.example.game.data.GameSettings
import com.example.game.data.MapId
import com.example.game.data.Team
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.CrosshairGreen
import com.example.ui.theme.CtBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HudGlass
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TAmber
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    settings: GameSettings,
    career: CareerStats,
    onUpdateSettings: (GameSettings) -> Unit,
    onPlay: (MapId, GameMode, Team) -> Unit
) {
    var selectedMap by remember { mutableStateOf(MapId.DUST2) }
    var selectedMode by remember { mutableStateOf(GameMode.DEFUSE) }
    var selectedTeam by remember { mutableStateOf(Team.CT) }
    var showSettings by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // Dramatic generated CS2-inspired hero background
        Image(
            painter = painterResource(id = R.drawable.img_lobby_hero),
            contentDescription = stringResource(R.string.cd_hero_banner),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Atmospheric left-to-right tactical gradient overlay for razor-sharp UI readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF0080C12),
                        0.45f to Color(0xC80A0F17),
                        0.72f to Color(0x700A0F17),
                        1.0f to Color(0xB8080C12)
                    )
                )
        )
        // Subtle bottom vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x66080C12),
                        0.6f to Color.Transparent,
                        1.0f to Color(0xD8080C12)
                    )
                )
        )

        // Main adaptive landscape lobby layout
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // LEFT COLUMN: Title, Modes, Team, Difficulty, Play Button
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header / Brand
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, TacticalGold, RoundedCornerShape(8.dp))
                                .background(Color(0xCC0D1117)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_icon_fg),
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Column {
                            Text(
                                text = "DUSTSTRIKE 3D",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.5.sp
                                ),
                                color = TextPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 18.dp, height = 2.dp)
                                        .background(TacticalGold)
                                )
                                Text(
                                    text = stringResource(R.string.app_subtitle),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                                    color = TacticalGoldBright
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Mode Selector
                    Text(
                        text = "O'YIN REJIMI",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameMode.entries.forEach { m ->
                            val active = selectedMode == m
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_${m.name.lowercase()}")
                                    .clickable { selectedMode = m },
                                color = if (active) TacticalGold.copy(alpha = 0.22f) else HudGlass,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) TacticalGold else Color(0x30FFFFFF))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                                    Text(
                                        text = m.labelUz,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) TacticalGoldBright else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = m.descUz,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Team & Bot Difficulty row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "JAMOA",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Team.entries.forEach { t ->
                                    val active = selectedTeam == t
                                    val accent = if (t == Team.CT) CtBlue else TAmber
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("team_${t.name.lowercase()}")
                                            .clickable { selectedTeam = t },
                                        color = if (active) accent.copy(alpha = 0.26f) else HudGlass,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) accent else Color(0x28FFFFFF))
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = if (t == Team.CT) Icons.Filled.Shield else Icons.Filled.Whatshot,
                                                contentDescription = null,
                                                tint = if (active) accent else TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = t.labelUz,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) TextPrimary else TextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BOT QIYINLIGI",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                BotDifficulty.entries.forEach { d ->
                                    val active = settings.difficulty == d
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable { onUpdateSettings(settings.copy(difficulty = d)) },
                                        color = if (active) TacticalGold.copy(alpha = 0.22f) else HudGlass,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) TacticalGold else Color(0x28FFFFFF))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = d.labelUz,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = if (active) TacticalGoldBright else TextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Row: Play CTA + Settings button
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onPlay(selectedMap, selectedMode, selectedTeam) },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("play_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalGold,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_play),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("settings_button")
                                .clickable { showSettings = true },
                            color = HudGlass,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0x45FFFFFF))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Settings,
                                    contentDescription = stringResource(R.string.action_settings),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // RIGHT COLUMN: Career Stats + Map Selection Cards
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Career Stats Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    val hsPct = if (career.totalKills > 0) (career.totalHeadshots * 100 / career.totalKills) else 0
                    StatPill("KILL", career.totalKills.toString(), TacticalGoldBright)
                    StatPill("HEADSHOT", "$hsPct%", DangerRed)
                    StatPill("G'ALABA", career.totalWins.toString(), CtBlue)
                }

                // Map Selection Cards
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "XARITANI TANLANG",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                        color = TacticalGoldBright
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MapId.entries.forEach { map ->
                            val active = selectedMap == map
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(150.dp)
                                    .testTag("map_card_${map.name.lowercase()}")
                                    .clickable { selectedMap = map },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    if (active) 2.5.dp else 1.dp,
                                    if (active) TacticalGold else Color(0x38FFFFFF)
                                ),
                                color = SurfaceCard
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = map.previewRes),
                                        contentDescription = map.titleUz,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0.0f to Color(0x22000000),
                                                    0.55f to Color(0x44000000),
                                                    1.0f to Color(0xE60A0E14)
                                                )
                                            )
                                    )
                                    if (active) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(TacticalGold),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = map.titleUz.uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) TacticalGoldBright else TextPrimary
                                        )
                                        Text(
                                            text = map.subtitleUz,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Tiny feature tags strip emphasizing 3D quality
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FeatureBadge("3D Normal-Map")
                        FeatureBadge("AK-47 • M4A1-S • AWP")
                        FeatureBadge("C4 Bomba • 5v5 AI")
                    }
                }
            }
        }

        // Settings Modal
        AnimatedVisibility(visible = showSettings, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB05080C))
                    .clickable { showSettings = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .width(440.dp)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF5121821),
                    border = BorderStroke(1.dp, TacticalGold.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SOZLAMALAR",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TacticalGoldBright
                            )
                            IconButton(onClick = { showSettings = false }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close), tint = TextPrimary)
                            }
                        }

                        // Sensitivity
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Sezgirlik (Kamera)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(String.format("%.2fx", settings.sensitivity), style = MaterialTheme.typography.labelLarge, color = TacticalGoldBright)
                            }
                            Slider(
                                value = settings.sensitivity,
                                onValueChange = { onUpdateSettings(settings.copy(sensitivity = it)) },
                                valueRange = 0.35f..2.2f,
                                colors = SliderDefaults.colors(thumbColor = TacticalGold, activeTrackColor = TacticalGold)
                            )
                        }

                        // Auto-fire toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Avto-otish", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Nishon raqibga tushganda avtomatik otadi", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(
                                checked = settings.autoFire,
                                onCheckedChange = { onUpdateSettings(settings.copy(autoFire = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = TacticalGold)
                            )
                        }

                        // Sound toggle & volume
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = null, tint = TacticalGoldBright
                                )
                                Text("Ovoz effektlari", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Switch(
                                checked = settings.soundEnabled,
                                onCheckedChange = { onUpdateSettings(settings.copy(soundEnabled = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = TacticalGold)
                            )
                        }

                        // Crosshair color picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = TextSecondary)
                                Text("Nishon rangi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            val colors = listOf(CrosshairGreen, TacticalGoldBright, ArmorCyan, DangerRed, Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                colors.forEachIndexed { idx, col ->
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onUpdateSettings(settings.copy(crosshairColorIndex = idx)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(
                                                    if (settings.crosshairColorIndex == idx) 2.5.dp else 1.dp,
                                                    if (settings.crosshairColorIndex == idx) Color.White else Color(0x55FFFFFF),
                                                    CircleShape
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, accent: Color) {
    Surface(
        color = HudGlass,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color(0x30FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
        }
    }
}

@Composable
private fun FeatureBadge(text: String) {
    Surface(
        color = Color(0x990D131B),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, Color(0x28FFFFFF))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
