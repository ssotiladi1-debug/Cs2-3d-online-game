package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.GameMode
import com.example.game.data.HudSnapshot
import com.example.game.data.Team
import com.example.game.data.WeaponId
import com.example.game.data.WeaponSlot
import com.example.ui.theme.ArmorCyan
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CtBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TAmber
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BuyMenuOverlay(
    hud: HudSnapshot,
    onBuyWeapon: (WeaponId) -> Unit,
    onBuyArmor: (Boolean) -> Unit,
    onBuyUtility: (String) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD2060A0F))
            .clickable { onClose() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF5111720),
            border = BorderStroke(1.5.dp, TacticalGold.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "QUROL DO'KONI",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TacticalGoldBright
                        )
                        Surface(
                            color = CashEmerald.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CashEmerald.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AttachMoney, contentDescription = null, tint = CashEmerald, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (hud.mode == GameMode.DEATHMATCH) "BEPUL" else "${hud.money}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CashEmerald
                                )
                            }
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close), tint = TextPrimary)
                    }
                }

                if (hud.mode == GameMode.DEFUSE && !hud.inBuyZone) {
                    Text(
                        text = "Xarid qilish uchun baza hududida bo'lishingiz kerak.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRed,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Column 1: Primary Rifles & Sniper
                    Column(modifier = Modifier.weight(1.35f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ASOSIY QUROLLAR", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp), color = TextSecondary)
                        listOf(WeaponId.AK47, WeaponId.M4A1S, WeaponId.P90, WeaponId.AWP).forEach { w ->
                            val affordable = hud.mode == GameMode.DEATHMATCH || (hud.money >= w.price && hud.inBuyZone)
                            val owned = hud.primaryWeapon == w
                            WeaponBuyCard(w, affordable, owned) { onBuyWeapon(w) }
                        }
                    }

                    // Column 2: Pistols & Tactical Gear
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("PISTOLETLAR", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp), color = TextSecondary)
                        listOf(WeaponId.USPS, WeaponId.DEAGLE).forEach { w ->
                            val affordable = hud.mode == GameMode.DEATHMATCH || (hud.money >= w.price && hud.inBuyZone)
                            val owned = hud.secondaryWeapon == w
                            WeaponBuyCard(w, affordable, owned) { onBuyWeapon(w) }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("HIMOYA VA GRANATA", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp), color = TextSecondary)
                        GearBuyCard("Bron + Dubulg'a", "$1000", hud.money >= 1000 || hud.mode == GameMode.DEATHMATCH) { onBuyArmor(true) }
                        GearBuyCard("Tutun granatasi (${hud.smokeCount}/2)", "$300", hud.smokeCount < 2 && (hud.money >= 300 || hud.mode == GameMode.DEATHMATCH)) { onBuyUtility("smoke") }
                        GearBuyCard("Yorug'lik granatasi (${hud.flashCount}/2)", "$200", hud.flashCount < 2 && (hud.money >= 200 || hud.mode == GameMode.DEATHMATCH)) { onBuyUtility("flash") }
                        if (hud.playerTeam == Team.CT && hud.mode == GameMode.DEFUSE) {
                            GearBuyCard("Zararsizlantirish to'plami", if (hud.hasDefuseKit) "OLINGAN" else "$400", !hud.hasDefuseKit && hud.money >= 400) { onBuyUtility("kit") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponBuyCard(w: WeaponId, enabled: Boolean, owned: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (owned) TacticalGold.copy(alpha = 0.16f) else SurfaceCard,
        border = BorderStroke(1.dp, if (owned) TacticalGold else if (enabled) Color(0x38FFFFFF) else Color(0x18FFFFFF))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = w.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (owned) TacticalGoldBright else if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.5f)
                )
                Text(
                    text = if (owned) "BOR" else if (w.price == 0) "BEPUL" else "$${w.price}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (owned) TacticalGoldBright else if (enabled) CashEmerald else DangerRed.copy(alpha = 0.65f)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Zarar: ${w.damage.toInt()}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LinearProgressIndicator(
                    progress = { (w.damage / 115f).coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f).height(4.dp),
                    color = if (w.slot == WeaponSlot.PRIMARY) TacticalGold else ArmorCyan,
                    trackColor = Color(0x28FFFFFF)
                )
                Text("${w.magSize}/${w.reserveMax}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun GearBuyCard(title: String, price: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(9.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (enabled) Color(0x32FFFFFF) else Color(0x14FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = if (enabled) ArmorCyan else TextSecondary.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.5f))
            }
            Text(price, style = MaterialTheme.typography.labelMedium, color = if (enabled) CashEmerald else TextSecondary.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun ScoreboardOverlay(hud: HudSnapshot, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC805080D))
            .clickable { onClose() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().clickable(enabled = false) {},
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF5111720),
            border = BorderStroke(1.dp, Color(0x45FFFFFF))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${hud.mapId.titleUz.uppercase()} • ${hud.mode.labelUz.uppercase()}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close), tint = TextPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TeamTable("MAXSUS KUCHLAR", hud.ctScore, CtBlue, hud.scoreboard.filter { it.team == Team.CT }, Modifier.weight(1f))
                    TeamTable("HUJUMCHILAR", hud.tScore, TAmber, hud.scoreboard.filter { it.team == Team.T }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TeamTable(title: String, score: Int, accent: Color, rows: List<com.example.game.data.CombatantScoreRow>, modifier: Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().background(accent.copy(alpha = 0.22f), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = accent)
            Text("$score", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
        }
        rows.forEach { r ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (r.isPlayer) TacticalGold.copy(alpha = 0.16f) else Color(0x55182230))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = r.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (r.isPlayer) FontWeight.Bold else FontWeight.Normal),
                    color = if (!r.alive) TextSecondary.copy(alpha = 0.5f) else if (r.isPlayer) TacticalGoldBright else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text("${r.kills}", style = MaterialTheme.typography.labelMedium, color = TextPrimary, modifier = Modifier.width(30.dp))
                Text("${r.deaths}", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.width(30.dp))
                Text("${r.headshots}HS", style = MaterialTheme.typography.labelSmall, color = DangerRed, modifier = Modifier.width(38.dp))
            }
            HorizontalDivider(color = Color(0x18FFFFFF))
        }
    }
}

@Composable
fun PauseOrEndOverlay(
    isMatchEnd: Boolean,
    title: String,
    subtitle: String,
    accent: Color,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitLobby: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD4060A0F))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.width(360.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF5111720),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.sp),
                    color = accent
                )
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (!isMatchEnd) {
                    Button(
                        onClick = onResume,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("QAYTA BOSHLASH", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onExitLobby,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.action_exit_lobby), style = MaterialTheme.typography.labelLarge, color = DangerRed)
                }
            }
        }
    }
}
