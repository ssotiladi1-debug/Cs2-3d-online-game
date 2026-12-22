package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.data.GameMode
import com.example.game.data.HudSnapshot
import com.example.game.data.RoundPhase
import com.example.game.data.Team
import com.example.game.data.WeaponId
import com.example.game.data.WeaponSlot
import com.example.game.engine.GameEngine
import com.example.game.gl.GameSurfaceView
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CrosshairGreen
import com.example.ui.theme.CtBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.HudGlass
import com.example.ui.theme.TAmber
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameHudScreen(
    engine: GameEngine,
    onExitLobby: () -> Unit
) {
    val hud by engine.hudState.collectAsStateWithLifecycle()
    var showBuy by remember { mutableStateOf(false) }
    var showScoreboard by remember { mutableStateOf(false) }
    var showPause by remember { mutableStateOf(false) }

    LaunchedEffect(showBuy, showScoreboard, showPause) {
        engine.paused = showBuy || showPause
    }

    BackHandler {
        when {
            showBuy -> showBuy = false
            showScoreboard -> showScoreboard = false
            else -> showPause = !showPause
        }
    }

    val crosshairColor = when (hud.crosshairColorIndex) {
        1 -> TacticalGoldBright
        2 -> ArmorCyan
        3 -> DangerRed
        4 -> Color.White
        else -> CrosshairGreen
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Live 60FPS OpenGL ES 3D Viewport
        AndroidView(
            factory = { ctx -> GameSurfaceView(ctx, engine) },
            modifier = Modifier.fillMaxSize()
        )

        // Fullscreen Right-Half Look Touch Pad (smooth free-aim anywhere on right side)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.position.x > size.width * 0.36f) {
                            drag(down.id) { change ->
                                val d = change.positionChange()
                                engine.input.lookDeltaX += d.x
                                engine.input.lookDeltaY += d.y
                                change.consume()
                            }
                        }
                    }
                }
        )

        // Damage Red Vignette Flash
        if (hud.damageFlashAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.35f to Color.Transparent,
                            1.0f to DangerRed.copy(alpha = hud.damageFlashAlpha * 0.55f)
                        )
                    )
            )
        }

        // Smoke Screen Fog Overlay when inside smoke grenade
        if (hud.smokeOverlayAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFD2D8DF).copy(alpha = hud.smokeOverlayAlpha))
            )
        }

        // Flashbang White-out Overlay
        if (hud.flashBlindAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = hud.flashBlindAlpha))
            )
        }

        // AWP Tactical Sniper Scope Overlay
        if (hud.activeWeapon.isSniper && hud.scopeLevel > 0) {
            SniperScopeOverlay(hud.scopeLevel)
        } else if (hud.alive) {
            // Dynamic CS2-style Crosshair + Hitmarker + Damage Direction Arc
            CrosshairCanvas(
                color = crosshairColor,
                spreadPx = hud.crosshairSpread,
                hitAlpha = hud.hitMarkerAlpha,
                hitHeadshot = hud.hitMarkerHeadshot,
                damageAlpha = hud.damageFlashAlpha,
                damageAngle = hud.damageDirAngle,
                lockedOnEnemy = hud.targetEnemyName.isNotEmpty()
            )
        }

        // Main Safe-Area HUD Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // TOP-LEFT: Live Tactical Radar Minimap
            TacticalRadar(
                engine = engine,
                hud = hud,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(116.dp)
            )

            // TOP-CENTER: CS2 Score / Timer / Alive Counter Strip
            TopScoreStrip(
                hud = hud,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // TOP-RIGHT: Quick Icons + Killfeed Ticker
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TopIconChip(
                        label = if (hud.autoFireEnabled) "AVTO ON" else "AVTO OFF",
                        active = hud.autoFireEnabled,
                        tag = "autofire_toggle"
                    ) {
                        engine.applySettings(engine.settings.copy(autoFire = !engine.settings.autoFire))
                    }
                    HudSmallIconButton(Icons.Filled.ShoppingCart, stringResource(R.string.cd_buy_button), "buy_button", TacticalGoldBright) {
                        showBuy = true
                    }
                    HudSmallIconButton(Icons.Filled.Leaderboard, stringResource(R.string.cd_scoreboard_button), "scoreboard_button", TextPrimary) {
                        showScoreboard = true
                    }
                    HudSmallIconButton(Icons.Filled.Pause, stringResource(R.string.cd_pause_button), "pause_button", TextPrimary) {
                        showPause = true
                    }
                }

                // Killfeed Ticker
                hud.killFeed.forEach { entry ->
                    Surface(
                        color = Color(0xBA0B1016),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (entry.killerName == "SIZ") TacticalGold.copy(alpha = 0.7f) else Color(0x28FFFFFF)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                entry.killerName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (entry.killerTeam == Team.CT) CtBlue else TAmber
                            )
                            Text(
                                if (entry.headshot) "[HS]" else entry.weaponName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (entry.headshot) DangerRed else TextSecondary
                            )
                            Text(
                                entry.victimName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.victimTeam == Team.CT) CtBlue else TAmber
                            )
                        }
                    }
                }
            }

            // Target Enemy Nameplate + Killstreak Pop
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 68.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (hud.targetEnemyName.isNotEmpty()) {
                    Surface(
                        color = Color(0xAA0C1118),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "${hud.targetEnemyName}  ${hud.targetEnemyHp} HP",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DangerRed
                        )
                    }
                }
                if (hud.killStreakText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hud.killStreakText,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
                        color = TacticalGoldBright
                    )
                }
                if (!hud.alive && hud.mode == GameMode.DEATHMATCH) {
                    Text(
                        text = "Qayta tirilish: ${hud.respawnTimer.toInt() + 1}s",
                        style = MaterialTheme.typography.titleLarge,
                        color = TacticalGoldBright
                    )
                }
            }

            // Round Banner / Bomb Progress
            AnimatedVisibility(
                visible = hud.bannerTitle.isNotEmpty() && hud.phase != RoundPhase.MATCH_END,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 62.dp)
            ) {
                val accent = when (hud.bannerTeam) {
                    Team.CT -> CtBlue
                    Team.T -> TAmber
                    else -> TacticalGold
                }
                Surface(
                    color = Color(0xD80A0F17),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, accent)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(hud.bannerTitle, style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp), color = accent)
                        if (hud.bannerSubtitle.isNotEmpty()) {
                            Text(hud.bannerSubtitle, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }

            if (hud.bombActionProgress > 0.01f) {
                Surface(
                    modifier = Modifier.align(Alignment.Center).padding(bottom = 120.dp).width(220.dp),
                    color = Color(0xDD0B1016),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TacticalGold)
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(hud.bombActionLabel, style = MaterialTheme.typography.labelSmall, color = TacticalGoldBright)
                        Spacer(modifier = Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { hud.bombActionProgress },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = TacticalGold,
                            trackColor = Color(0x33FFFFFF)
                        )
                    }
                }
            }

            // LEFT-BOTTOM: Virtual Movement Joystick
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 52.dp)
                    .size(134.dp),
                onMove = { mx, my ->
                    engine.input.moveX = mx
                    engine.input.moveY = my
                }
            )

            // RIGHT-BOTTOM: Tactical Action Cluster (Fire, Scope, Reload, Jump, Crouch, Grenades, Bomb)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 48.dp, end = 6.dp)
            ) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Contextual Plant / Defuse C4 Hold Button
                    val showPlant = hud.bombCarrierHasBomb && hud.inPlantZoneSite.isNotEmpty()
                    if (showPlant || hud.canDefuseBomb) {
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown()
                                        engine.input.holdingBombAction = true
                                        do {
                                            val event = awaitPointerEvent()
                                        } while (event.changes.any { it.pressed })
                                        engine.input.holdingBombAction = false
                                    }
                                },
                            color = if (showPlant) TAmber else CtBlue,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (showPlant) "BOMBA O'RNAT (${hud.inPlantZoneSite})" else "ZARARSIZLANTIR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.Black
                                )
                            }
                        }
                    }

                    // Secondary buttons row: Smoke, Flash, Crouch, Jump
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        ActionCircleButton(
                            icon = Icons.Filled.Cloud,
                            badge = hud.smokeCount.toString(),
                            contentDesc = stringResource(R.string.cd_smoke_button),
                            active = false,
                            sizeDp = 48,
                            onClick = { engine.throwSmoke() }
                        )
                        ActionCircleButton(
                            icon = Icons.Filled.FlashOn,
                            badge = hud.flashCount.toString(),
                            contentDesc = stringResource(R.string.cd_flash_button),
                            active = false,
                            sizeDp = 48,
                            onClick = { engine.throwFlash() }
                        )
                        ActionCircleButton(
                            icon = Icons.Filled.KeyboardArrowDown,
                            badge = null,
                            contentDesc = stringResource(R.string.cd_crouch_button),
                            active = hud.crouching,
                            sizeDp = 48,
                            onClick = { engine.input.crouching = !engine.input.crouching }
                        )
                        ActionCircleButton(
                            icon = Icons.Filled.KeyboardArrowUp,
                            badge = null,
                            contentDesc = stringResource(R.string.cd_jump_button),
                            active = false,
                            sizeDp = 48,
                            onClick = { engine.input.jumpQueued = true }
                        )
                    }

                    // Primary Combat Row: Reload, ADS/Scope, Big FIRE Trigger
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ActionCircleButton(
                            icon = Icons.Filled.Refresh,
                            badge = null,
                            contentDesc = stringResource(R.string.cd_reload_button),
                            active = hud.reloading,
                            sizeDp = 50,
                            onClick = { engine.startReload() }
                        )
                        ActionCircleButton(
                            icon = Icons.Filled.GpsFixed,
                            badge = if (hud.scopeLevel > 0) "${hud.scopeLevel}X" else null,
                            contentDesc = stringResource(R.string.cd_scope_button),
                            active = hud.scopeLevel > 0,
                            sizeDp = 54,
                            onClick = { engine.toggleScope() }
                        )
                        // Huge Tactile FIRE Button (supports hold-to-spray!)
                        Surface(
                            modifier = Modifier
                                .size(78.dp)
                                .testTag("fire_button")
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown()
                                        engine.input.firing = true
                                        engine.input.firePressedOnce = true
                                        do {
                                            val event = awaitPointerEvent()
                                        } while (event.changes.any { it.pressed })
                                        engine.input.firing = false
                                    }
                                },
                            shape = CircleShape,
                            color = TacticalGold.copy(alpha = 0.88f),
                            border = BorderStroke(3.dp, Color.White.copy(alpha = 0.85f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Whatshot,
                                    contentDescription = stringResource(R.string.cd_fire_button),
                                    tint = Color(0xFF0A0E14),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }
            }

            // BOTTOM BAR: Health/Armor + Cash | Weapon Slot Switch | Ammo Counter
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Health, Armor & Money
                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0x30FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val hpColor = when {
                            hud.health <= 25 -> DangerRed
                            hud.health <= 55 -> TacticalGoldBright
                            else -> HealthGreen
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("HP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("${hud.health}", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = hpColor)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = ArmorCyan, modifier = Modifier.size(16.dp))
                            Text("${hud.armor}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = ArmorCyan)
                        }
                        Text("$${hud.money}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CashEmerald)
                    }
                }

                // Quick Weapon Slot Strip
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    hud.primaryWeapon?.let { p ->
                        SlotPill(p.displayName, hud.activeWeapon == p) { engine.selectSlot(WeaponSlot.PRIMARY) }
                    }
                    SlotPill(hud.secondaryWeapon.displayName, hud.activeWeapon == hud.secondaryWeapon) { engine.selectSlot(WeaponSlot.SECONDARY) }
                    SlotPill("Karambit", hud.activeWeapon == WeaponId.KNIFE) { engine.selectSlot(WeaponSlot.KNIFE) }
                }

                // Active Weapon + Ammo
                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0x30FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            hud.activeWeapon.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalGoldBright
                        )
                        if (hud.activeWeapon != WeaponId.KNIFE) {
                            Text(
                                text = if (hud.reloading) "O'QLANMOQDA" else "${hud.ammoInMag} / ${hud.ammoReserve}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (hud.ammoInMag <= 5 && !hud.reloading) DangerRed else TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Modals: Buy Menu, Scoreboard, Pause, Match End
        if (showBuy) {
            BuyMenuOverlay(
                hud = hud,
                onBuyWeapon = { engine.buyWeapon(it) },
                onBuyArmor = { engine.buyArmor(it) },
                onBuyUtility = { engine.buyUtility(it) },
                onClose = { showBuy = false }
            )
        }
        if (showScoreboard) {
            ScoreboardOverlay(hud = hud, onClose = { showScoreboard = false })
        }
        if (showPause && hud.phase != RoundPhase.MATCH_END) {
            PauseOrEndOverlay(
                isMatchEnd = false,
                title = "PAUZA",
                subtitle = "${hud.mapId.titleUz} • ${hud.mode.labelUz}",
                accent = TacticalGoldBright,
                onResume = { showPause = false },
                onRestart = {
                    showPause = false
                    engine.startMatch(hud.mapId, hud.mode, hud.playerTeam)
                },
                onExitLobby = onExitLobby
            )
        }
        if (hud.phase == RoundPhase.MATCH_END) {
            val wonColor = if (hud.bannerTeam == hud.playerTeam) HealthGreen else DangerRed
            PauseOrEndOverlay(
                isMatchEnd = true,
                title = hud.bannerTitle,
                subtitle = hud.bannerSubtitle,
                accent = wonColor,
                onResume = {},
                onRestart = { engine.startMatch(hud.mapId, hud.mode, hud.playerTeam) },
                onExitLobby = onExitLobby
            )
        }
    }
}

@Composable
private fun TopScoreStrip(hud: HudSnapshot, modifier: Modifier) {
    Surface(
        modifier = modifier,
        color = HudGlass,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (hud.bombPlantedSite.isNotEmpty()) DangerRed else Color(0x35FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${hud.ctScore}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = CtBlue)
                Text("${hud.ctAlive} tirik", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val secs = hud.timerSeconds.toInt().coerceAtLeast(0)
                val mm = secs / 60
                val ss = secs % 60
                Text(
                    text = if (hud.bombPlantedSite.isNotEmpty()) "C4 ${secs}s" else String.format("%d:%02d", mm, ss),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (hud.bombPlantedSite.isNotEmpty()) DangerRed else TextPrimary
                )
                Text(
                    text = if (hud.bombPlantedSite.isNotEmpty()) "MAYDON ${hud.bombPlantedSite}" else "${hud.fps} FPS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (hud.bombPlantedSite.isNotEmpty()) DangerRed else TacticalGoldBright
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${hud.tScore}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = TAmber)
                Text("${hud.tAlive} tirik", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
            }
        }
    }
}

@Composable
private fun TacticalRadar(engine: GameEngine, hud: HudSnapshot, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xC8090E15),
        border = BorderStroke(1.5.dp, Color(0x45FFFFFF))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val map = engine.map
            val hs = map.halfSize
            val w = size.width
            val h = size.height
            fun toX(wx: Float) = ((wx + hs) / (hs * 2f)) * w
            fun toY(wz: Float) = ((wz + hs) / (hs * 2f)) * h

            // Map wall blocks
            map.blocks.forEach { b ->
                val x0 = toX(b.minX); val y0 = toY(b.minZ)
                val x1 = toX(b.maxX); val y1 = toY(b.maxZ)
                drawRect(
                    color = if (b.maxY > 4f) Color(0xAA4A586B) else Color(0x88354150),
                    topLeft = Offset(x0, y0),
                    size = Size((x1 - x0).coerceAtLeast(1.5f), (y1 - y0).coerceAtLeast(1.5f))
                )
            }
            // Bombsites A & B glowing circles
            drawCircle(color = DangerRed.copy(alpha = 0.28f), radius = 10f, center = Offset(toX(map.siteA.x), toY(map.siteA.z)))
            drawCircle(color = DangerRed.copy(alpha = 0.28f), radius = 10f, center = Offset(toX(map.siteB.x), toY(map.siteB.z)))

            // Player FOV cone
            val px = toX(hud.playerX); val py = toY(hud.playerZ)
            val fx = sin(hud.playerYaw); val fz = -cos(hud.playerYaw)
            val leftA = hud.playerYaw - 0.52f
            val rightA = hud.playerYaw + 0.52f
            val cone = Path().apply {
                moveTo(px, py)
                lineTo(px + sin(leftA) * 26f, py - cos(leftA) * 26f)
                lineTo(px + sin(rightA) * 26f, py - cos(rightA) * 26f)
                close()
            }
            drawPath(cone, color = Color(0x38FFFFFF))

            // Radar dots (teammates blue/gold, spotted enemies red, bomb pulsing)
            hud.radarDots.forEach { d ->
                val dx = toX(d.x); val dy = toY(d.z)
                when {
                    d.isBomb -> drawCircle(DangerRed, radius = 5f, center = Offset(dx, dy))
                    d.isPlayer -> {
                        drawCircle(Color.White, radius = 4.2f, center = Offset(dx, dy))
                        drawLine(TacticalGoldBright, Offset(dx, dy), Offset(dx + fx * 9f, dy + fz * 9f), strokeWidth = 2f)
                    }
                    d.team == hud.playerTeam -> drawCircle(CtBlue, radius = 3.5f, center = Offset(dx, dy))
                    else -> drawCircle(DangerRed, radius = 3.8f, center = Offset(dx, dy))
                }
            }
        }
    }
}

@Composable
private fun CrosshairCanvas(
    color: Color,
    spreadPx: Float,
    hitAlpha: Float,
    hitHeadshot: Boolean,
    damageAlpha: Float,
    damageAngle: Float,
    lockedOnEnemy: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val gap = (8f + spreadPx.coerceIn(0f, 34f))
        val len = 13f
        val c = if (lockedOnEnemy) DangerRed else color

        // 4 crisp tactical lines + center dot
        drawLine(c, Offset(cx - gap - len, cy), Offset(cx - gap, cy), strokeWidth = 3f, cap = StrokeCap.Square)
        drawLine(c, Offset(cx + gap, cy), Offset(cx + gap + len, cy), strokeWidth = 3f, cap = StrokeCap.Square)
        drawLine(c, Offset(cx, cy - gap - len), Offset(cx, cy - gap), strokeWidth = 3f, cap = StrokeCap.Square)
        drawLine(c, Offset(cx, cy + gap), Offset(cx, cy + gap + len), strokeWidth = 3f, cap = StrokeCap.Square)
        drawCircle(c, radius = 2.4f, center = Offset(cx, cy))

        // Hitmarker X (crimson & ring on Headshot!)
        if (hitAlpha > 0.05f) {
            val hc = (if (hitHeadshot) DangerRed else Color.White).copy(alpha = hitAlpha)
            val d1 = 9f; val d2 = 22f
            drawLine(hc, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = if (hitHeadshot) 4f else 2.8f)
            drawLine(hc, Offset(cx + d2, cy - d2), Offset(cx + d1, cy - d1), strokeWidth = if (hitHeadshot) 4f else 2.8f)
            drawLine(hc, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = if (hitHeadshot) 4f else 2.8f)
            drawLine(hc, Offset(cx + d2, cy + d2), Offset(cx + d1, cy + d1), strokeWidth = if (hitHeadshot) 4f else 2.8f)
            if (hitHeadshot) {
                drawCircle(TacticalGoldBright.copy(alpha = hitAlpha), radius = 28f, center = Offset(cx, cy), style = Stroke(width = 3f))
            }
        }

        // Directional damage arc chevron pointing toward attacker
        if (damageAlpha > 0.05f) {
            val r = 92f
            val deg = Math.toDegrees(damageAngle.toDouble()).toFloat() - 90f
            drawArc(
                color = DangerRed.copy(alpha = damageAlpha * 0.9f),
                startAngle = deg - 24f,
                sweepAngle = 48f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun SniperScopeOverlay(level: Int) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = min(size.width, size.height) * (if (level == 2) 0.41f else 0.46f)
        // Outer dark mask using thick circle stroke outside lens
        val outerStroke = size.width
        drawCircle(color = Color.Black, radius = r + outerStroke * 0.5f, center = Offset(cx, cy), style = Stroke(width = outerStroke))
        // Lens rim + mil-dot crosshair lines
        drawCircle(color = Color(0xCC0D131B), radius = r, center = Offset(cx, cy), style = Stroke(width = 8f))
        drawLine(Color.Black, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 2.5f)
        drawLine(Color.Black, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 2.5f)
        for (i in -4..4) {
            if (i == 0) continue
            val off = i * (r * 0.16f)
            drawLine(Color.Black, Offset(cx + off, cy - 8f), Offset(cx + off, cy + 8f), strokeWidth = 2f)
            drawLine(Color.Black, Offset(cx - 8f, cy + off), Offset(cx + 8f, cy + off), strokeWidth = 2f)
        }
        drawCircle(color = DangerRed, radius = 3.5f, center = Offset(cx, cy))
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier,
    onMove: (Float, Float) -> Unit
) {
    var knob by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxR = size.width * 0.38f
                    fun applyPos(pos: Offset) {
                        val delta = pos - center
                        val dist = sqrt(delta.x * delta.x + delta.y * delta.y)
                        val clamped = if (dist > maxR) delta * (maxR / dist) else delta
                        knob = clamped
                        onMove(clamped.x / maxR, clamped.y / maxR)
                    }
                    applyPos(down.position)
                    drag(down.id) { change ->
                        applyPos(change.position)
                        change.consume()
                    }
                    knob = Offset.Zero
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.width * 0.44f
            drawCircle(Color(0x450B111A), radius = r, center = c)
            drawCircle(Color(0x55FFFFFF), radius = r, center = c, style = Stroke(width = 2.5f))
            drawCircle(Color(0xCCFFFFFF), radius = 22.dp.toPx(), center = c + knob)
            drawCircle(TacticalGold, radius = 10.dp.toPx(), center = c + knob)
        }
    }
}

@Composable
private fun ActionCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badge: String?,
    contentDesc: String,
    active: Boolean,
    sizeDp: Int,
    onClick: () -> Unit
) {
    Box(modifier = Modifier.size(sizeDp.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onClick() },
            shape = CircleShape,
            color = if (active) TacticalGold.copy(alpha = 0.85f) else Color(0x990D131C),
            border = BorderStroke(1.5.dp, if (active) Color.White else Color(0x55FFFFFF))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = if (active) Color.Black else TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(TacticalGold),
                contentAlignment = Alignment.Center
            ) {
                Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = Color.Black)
            }
        }
    }
}

@Composable
private fun HudSmallIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    tag: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = HudGlass,
        border = BorderStroke(1.dp, Color(0x38FFFFFF))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun TopIconChip(label: String, active: Boolean, tag: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (active) TacticalGold.copy(alpha = 0.24f) else HudGlass,
        border = BorderStroke(1.dp, if (active) TacticalGold else Color(0x38FFFFFF))
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) TacticalGoldBright else TextSecondary
            )
        }
    }
}

@Composable
private fun SlotPill(name: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (active) TacticalGold.copy(alpha = 0.28f) else Color(0x880B1016),
        border = BorderStroke(1.dp, if (active) TacticalGold else Color(0x30FFFFFF))
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) TacticalGoldBright else TextSecondary
            )
        }
    }
}
