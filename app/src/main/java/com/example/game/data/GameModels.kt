package com.example.game.data

import androidx.annotation.DrawableRes
import com.example.R

enum class Team(val labelUz: String) {
    CT("MAXSUS"),
    T("HUJUM")
}

enum class GameMode(val labelUz: String, val descUz: String) {
    DEFUSE("Bomba Rejimi 5v5", "Klassik raundlar, iqtisod va C4 bomba"),
    DEATHMATCH("O'lim Jangi", "Tezkor jang, qayta tirilish va erkin qurol")
}

enum class BotDifficulty(val labelUz: String, val aimErrorRad: Float, val reactionSec: Float, val fireRateMult: Float) {
    EASY("Oson", 0.085f, 0.72f, 0.65f),
    MEDIUM("O'rta", 0.045f, 0.44f, 0.90f),
    HARD("Qiyin", 0.022f, 0.26f, 1.15f)
}

enum class MapId(
    val titleUz: String,
    val subtitleUz: String,
    @param:DrawableRes val previewRes: Int,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val skyColor: FloatArray,
    val groundBounce: FloatArray,
    val fogColor: FloatArray,
    val fogDensity: Float
) {
    DUST2(
        titleUz = "Chang II",
        subtitleUz = "Cho'l qumtosh maydoni • O'rta eshiklar",
        previewRes = R.drawable.img_map_dust,
        sunDir = floatArrayOf(0.55f, 0.72f, 0.42f),
        sunColor = floatArrayOf(1.18f, 1.06f, 0.88f),
        skyColor = floatArrayOf(0.45f, 0.62f, 0.85f),
        groundBounce = floatArrayOf(0.68f, 0.56f, 0.42f),
        fogColor = floatArrayOf(0.84f, 0.79f, 0.70f),
        fogDensity = 0.0085f
    ),
    MIRAGE(
        titleUz = "Miraj",
        subtitleUz = "Saroy hovlisi • Keng arkalar",
        previewRes = R.drawable.img_map_mirage,
        sunDir = floatArrayOf(-0.48f, 0.76f, 0.44f),
        sunColor = floatArrayOf(1.15f, 1.02f, 0.86f),
        skyColor = floatArrayOf(0.48f, 0.65f, 0.88f),
        groundBounce = floatArrayOf(0.72f, 0.55f, 0.45f),
        fogColor = floatArrayOf(0.85f, 0.76f, 0.68f),
        fogDensity = 0.008f
    ),
    INFERNO(
        titleUz = "Inferno",
        subtitleUz = "Italiya shaharchasi • Favvora va B yo'li",
        previewRes = R.drawable.img_map_inferno,
        sunDir = floatArrayOf(0.62f, 0.64f, -0.45f),
        sunColor = floatArrayOf(1.22f, 1.00f, 0.76f),
        skyColor = floatArrayOf(0.42f, 0.56f, 0.78f),
        groundBounce = floatArrayOf(0.64f, 0.50f, 0.36f),
        fogColor = floatArrayOf(0.82f, 0.74f, 0.62f),
        fogDensity = 0.0095f
    )
}

enum class WeaponSlot(val labelUz: String) {
    PRIMARY("Asosiy"),
    SECONDARY("Pistolet"),
    KNIFE("Pichoq")
}

enum class WeaponId(
    val displayName: String,
    val slot: WeaponSlot,
    val price: Int,
    val damage: Float,
    val headshotMult: Float,
    val rpm: Float,
    val magSize: Int,
    val reserveMax: Int,
    val reloadSec: Float,
    val spreadBase: Float,
    val spreadMove: Float,
    val spreadShot: Float,
    val recoilPitch: Float,
    val recoilYaw: Float,
    val auto: Boolean,
    val killReward: Int,
    val moveSpeedMult: Float,
    val isSniper: Boolean = false,
    val isSuppressed: Boolean = false,
    val range: Float = 110f
) {
    AK47(
        displayName = "AK-47",
        slot = WeaponSlot.PRIMARY,
        price = 2700,
        damage = 36f,
        headshotMult = 3.8f,
        rpm = 600f,
        magSize = 30,
        reserveMax = 90,
        reloadSec = 2.0f,
        spreadBase = 0.004f,
        spreadMove = 0.032f,
        spreadShot = 0.011f,
        recoilPitch = 0.024f,
        recoilYaw = 0.011f,
        auto = true,
        killReward = 300,
        moveSpeedMult = 0.90f
    ),
    M4A1S(
        displayName = "M4A1-S",
        slot = WeaponSlot.PRIMARY,
        price = 2900,
        damage = 33f,
        headshotMult = 3.4f,
        rpm = 620f,
        magSize = 25,
        reserveMax = 75,
        reloadSec = 1.9f,
        spreadBase = 0.003f,
        spreadMove = 0.024f,
        spreadShot = 0.007f,
        recoilPitch = 0.016f,
        recoilYaw = 0.007f,
        auto = true,
        killReward = 300,
        moveSpeedMult = 0.93f,
        isSuppressed = true
    ),
    P90(
        displayName = "P90",
        slot = WeaponSlot.PRIMARY,
        price = 2350,
        damage = 22f,
        headshotMult = 2.8f,
        rpm = 850f,
        magSize = 50,
        reserveMax = 100,
        reloadSec = 2.3f,
        spreadBase = 0.011f,
        spreadMove = 0.018f,
        spreadShot = 0.006f,
        recoilPitch = 0.011f,
        recoilYaw = 0.009f,
        auto = true,
        killReward = 300,
        moveSpeedMult = 0.98f
    ),
    AWP(
        displayName = "AWP",
        slot = WeaponSlot.PRIMARY,
        price = 4750,
        damage = 115f,
        headshotMult = 4.0f,
        rpm = 41f,
        magSize = 5,
        reserveMax = 30,
        reloadSec = 2.7f,
        spreadBase = 0.0008f,
        spreadMove = 0.06f,
        spreadShot = 0.02f,
        recoilPitch = 0.075f,
        recoilYaw = 0.012f,
        auto = false,
        killReward = 100,
        moveSpeedMult = 0.80f,
        isSniper = true,
        range = 160f
    ),
    DEAGLE(
        displayName = "Desert Eagle",
        slot = WeaponSlot.SECONDARY,
        price = 700,
        damage = 54f,
        headshotMult = 3.6f,
        rpm = 240f,
        magSize = 7,
        reserveMax = 35,
        reloadSec = 1.65f,
        spreadBase = 0.005f,
        spreadMove = 0.03f,
        spreadShot = 0.022f,
        recoilPitch = 0.052f,
        recoilYaw = 0.014f,
        auto = false,
        killReward = 300,
        moveSpeedMult = 0.96f
    ),
    USPS(
        displayName = "USP-S",
        slot = WeaponSlot.SECONDARY,
        price = 0,
        damage = 28f,
        headshotMult = 3.7f,
        rpm = 350f,
        magSize = 12,
        reserveMax = 36,
        reloadSec = 1.55f,
        spreadBase = 0.004f,
        spreadMove = 0.018f,
        spreadShot = 0.008f,
        recoilPitch = 0.018f,
        recoilYaw = 0.005f,
        auto = false,
        killReward = 300,
        moveSpeedMult = 1.0f,
        isSuppressed = true
    ),
    KNIFE(
        displayName = "Karambit",
        slot = WeaponSlot.KNIFE,
        price = 0,
        damage = 55f,
        headshotMult = 1.5f,
        rpm = 120f,
        magSize = 0,
        reserveMax = 0,
        reloadSec = 0f,
        spreadBase = 0f,
        spreadMove = 0f,
        spreadShot = 0f,
        recoilPitch = 0.01f,
        recoilYaw = 0.005f,
        auto = false,
        killReward = 1500,
        moveSpeedMult = 1.09f,
        range = 3.0f
    )
}

enum class RoundPhase {
    FREEZE,
    LIVE,
    BOMB_PLANTED,
    ROUND_END,
    MATCH_END
}

data class KillFeedEntry(
    val id: Long,
    val killerName: String,
    val killerTeam: Team,
    val victimName: String,
    val victimTeam: Team,
    val weaponName: String,
    val headshot: Boolean,
    val timestampMs: Long
)

data class CombatantScoreRow(
    val id: String,
    val name: String,
    val team: Team,
    val isPlayer: Boolean,
    val alive: Boolean,
    val kills: Int,
    val deaths: Int,
    val headshots: Int,
    val money: Int,
    val score: Int
)

data class RadarDot(
    val x: Float,
    val z: Float,
    val team: Team,
    val isPlayer: Boolean,
    val isBomb: Boolean = false
)

data class GameSettings(
    val sensitivity: Float = 1.0f,
    val autoFire: Boolean = true,
    val soundEnabled: Boolean = true,
    val volume: Float = 0.85f,
    val difficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val crosshairColorIndex: Int = 0
)

data class CareerStats(
    val totalKills: Int = 0,
    val totalHeadshots: Int = 0,
    val totalWins: Int = 0,
    val totalMatches: Int = 0
)

data class HudSnapshot(
    val mapId: MapId = MapId.DUST2,
    val mode: GameMode = GameMode.DEFUSE,
    val playerTeam: Team = Team.CT,
    val phase: RoundPhase = RoundPhase.LIVE,
    val roundNumber: Int = 1,
    val ctScore: Int = 0,
    val tScore: Int = 0,
    val timerSeconds: Float = 115f,
    val bombTimerSeconds: Float = 0f,
    val bombPlantedSite: String = "",
    val bombCarrierHasBomb: Boolean = false,
    val inPlantZoneSite: String = "",
    val canDefuseBomb: Boolean = false,
    val bombActionProgress: Float = 0f,
    val bombActionLabel: String = "",
    val bannerTitle: String = "",
    val bannerSubtitle: String = "",
    val bannerTeam: Team? = null,
    val alive: Boolean = true,
    val health: Int = 100,
    val armor: Int = 100,
    val money: Int = 800,
    val hasHelmet: Boolean = false,
    val hasDefuseKit: Boolean = false,
    val primaryWeapon: WeaponId? = null,
    val secondaryWeapon: WeaponId = WeaponId.USPS,
    val activeWeapon: WeaponId = WeaponId.USPS,
    val ammoInMag: Int = 12,
    val ammoReserve: Int = 36,
    val reloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val scopeLevel: Int = 0, // 0 none, 1 zoom 1, 2 zoom 2
    val smokeCount: Int = 1,
    val flashCount: Int = 1,
    val crouching: Boolean = false,
    val inBuyZone: Boolean = true,
    val crosshairSpread: Float = 0f,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerHeadshot: Boolean = false,
    val damageFlashAlpha: Float = 0f,
    val damageDirAngle: Float = 0f,
    val flashBlindAlpha: Float = 0f,
    val smokeOverlayAlpha: Float = 0f,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val killStreakText: String = "",
    val scoreboard: List<CombatantScoreRow> = emptyList(),
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val radarDots: List<RadarDot> = emptyList(),
    val ctAlive: Int = 5,
    val tAlive: Int = 5,
    val targetEnemyName: String = "",
    val targetEnemyHp: Int = 0,
    val respawnTimer: Float = 0f,
    val fps: Int = 60,
    val autoFireEnabled: Boolean = true,
    val crosshairColorIndex: Int = 0,
    val soundEnabled: Boolean = true
)

enum class AppScreen {
    LOBBY,
    PLAYING
}
