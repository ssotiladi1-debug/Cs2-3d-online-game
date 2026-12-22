package com.example.game.engine

import com.example.game.audio.SoundEngine
import com.example.game.data.BotDifficulty
import com.example.game.data.CombatantScoreRow
import com.example.game.data.GameMode
import com.example.game.data.GameSettings
import com.example.game.data.HudSnapshot
import com.example.game.data.KillFeedEntry
import com.example.game.data.MapId
import com.example.game.data.RadarDot
import com.example.game.data.RoundPhase
import com.example.game.data.SettingsStore
import com.example.game.data.Team
import com.example.game.data.WeaponId
import com.example.game.data.WeaponSlot
import com.example.game.world.MapLibrary
import com.example.game.world.TacticalMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class BotEntity(
    val id: String,
    val name: String,
    val team: Team,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var yaw: Float = 0f,
    var alive: Boolean = true,
    var health: Float = 100f,
    var armor: Float = 50f,
    var weapon: WeaponId = WeaponId.AK47,
    var kills: Int = 0,
    var deaths: Int = 0,
    var headshots: Int = 0,
    var money: Int = 800,
    var stridePhase: Float = 0f,
    var fireCooldown: Float = 0f,
    var reactionTimer: Float = 0f,
    var muzzleFlash: Float = 0f,
    var hitFlash: Float = 0f,
    var targetWpIndex: Int = 0,
    var strafeDir: Float = 1f,
    var strafeTimer: Float = 1.5f,
    var respawnTimer: Float = 0f,
    var targetSite: String = "A",
    var spottedTimer: Float = 0f
)

data class BulletTracer(
    val x0: Float, val y0: Float, val z0: Float,
    val x1: Float, val y1: Float, val z1: Float,
    var life: Float,
    val maxLife: Float,
    val isGold: Boolean
)

data class ParticleFx(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float,
    val r: Float, val g: Float, val b: Float,
    val isSmoke: Boolean = false
)

data class SmokeCloud(
    val x: Float, val y: Float, val z: Float,
    var radius: Float,
    var life: Float
)

data class InputState(
    @Volatile var moveX: Float = 0f,
    @Volatile var moveY: Float = 0f,
    @Volatile var lookDeltaX: Float = 0f,
    @Volatile var lookDeltaY: Float = 0f,
    @Volatile var firing: Boolean = false,
    @Volatile var firePressedOnce: Boolean = false,
    @Volatile var holdingBombAction: Boolean = false,
    @Volatile var jumpQueued: Boolean = false,
    @Volatile var crouching: Boolean = false
)

class GameEngine(
    private val sound: SoundEngine,
    private val settingsStore: SettingsStore
) {
    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    val input = InputState()

    @Volatile var settings: GameSettings = settingsStore.loadSettings()
    @Volatile var paused: Boolean = false

    lateinit var map: TacticalMap
        private set
    var mapId: MapId = MapId.DUST2
        private set
    var mode: GameMode = GameMode.DEFUSE
        private set
    var playerTeam: Team = Team.CT
        private set

    // Player camera & physical state
    var px = 0f; var py = 0f; var pz = 0f
    var pvx = 0f; var pvy = 0f; var pvz = 0f
    var onGround = true
    var yaw = 0f; var pitch = 0f
    var recoilPitch = 0f; var recoilYaw = 0f
    var weaponBobPhase = 0f
    var weaponRecoilKick = 0f
    var weaponSwapAnim = 0f
    var stepTimer = 0f

    var pAlive = true
    var pHealth = 100f
    var pArmor = 100f
    var pHasHelmet = false
    var pHasDefuseKit = false
    var pMoney = 800
    var pKills = 0
    var pDeaths = 0
    var pHeadshots = 0
    var pStreak = 0
    var pStreakTimer = 0f
    var pRespawnTimer = 0f

    var primaryWeapon: WeaponId? = null
    var secondaryWeapon: WeaponId = WeaponId.USPS
    var activeWeapon: WeaponId = WeaponId.USPS
    private val ammoMagMap = mutableMapOf<WeaponId, Int>()
    private val ammoResMap = mutableMapOf<WeaponId, Int>()
    var smokeCount = 1
    var flashCount = 1
    var scopeLevel = 0 // 0, 1, 2
    var reloading = false
    var reloadTimer = 0f
    var fireCooldown = 0f
    var spreadDynamic = 0f
    var playerMuzzleFlash = 0f
    var playerMuzzleWorld = FloatArray(3)

    // Feedback VFX state
    var hitMarkerAlpha = 0f
    var hitMarkerHeadshot = false
    var damageFlashAlpha = 0f
    var damageDirAngle = 0f
    var flashBlindAlpha = 0f
    var screenShake = 0f
    var worldTime = 0f

    // Match & Round state
    var phase: RoundPhase = RoundPhase.LIVE
    var roundNumber = 1
    var ctScore = 0
    var tScore = 0
    var timerSec = 115f
    var bombTimerSec = 0f
    var bombPlanted = false
    var bombPlantedSite = ""
    var bombX = 0f; var bombY = 0f; var bombZ = 0f
    var bombBeepTimer = 0f
    var bombActionProgress = 0f
    var bombActionLabel = ""
    var bannerTitle = ""
    var bannerSubtitle = ""
    var bannerTeam: Team? = null
    var roundEndDelay = 0f
    var targetEnemyName = ""
    var targetEnemyHp = 0

    val bots = ArrayList<BotEntity>(12)
    val tracers = ArrayList<BulletTracer>(32)
    val particles = ArrayList<ParticleFx>(160)
    val smokes = ArrayList<SmokeCloud>(6)
    private val killFeed = ArrayList<KillFeedEntry>(6)
    private var nextKillId = 1L

    private var hudEmitAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var currentFps = 60

    private val ctNames = listOf("Sardor", "Bekzod", "Jasur", "Umid", "Timur")
    private val tNames = listOf("Farruh", "Alisher", "Rustam", "Aziz", "Doston")

    init {
        sound.enabled = settings.soundEnabled
        sound.volume = settings.volume
        startMatch(MapId.DUST2, GameMode.DEFUSE, Team.CT)
    }

    fun applySettings(newSettings: GameSettings) {
        settings = newSettings
        sound.enabled = newSettings.soundEnabled
        sound.volume = newSettings.volume
        settingsStore.saveSettings(newSettings)
    }

    fun startMatch(selectedMap: MapId, selectedMode: GameMode, selectedTeam: Team) {
        mapId = selectedMap
        mode = selectedMode
        playerTeam = selectedTeam
        map = MapLibrary.build(selectedMap)

        ctScore = 0
        tScore = 0
        roundNumber = 1
        pKills = 0
        pDeaths = 0
        pHeadshots = 0
        pStreak = 0
        pMoney = if (mode == GameMode.DEFUSE) 800 else 16000
        killFeed.clear()
        smokes.clear()
        tracers.clear()
        particles.clear()
        paused = false

        bots.clear()
        var ctIdx = 0
        var tIdx = 0
        val ctNeeded = if (playerTeam == Team.CT) 4 else 5
        val tNeeded = if (playerTeam == Team.T) 4 else 5
        for (i in 0 until ctNeeded) {
            bots.add(BotEntity("ct_$i", ctNames[ctIdx++ % ctNames.size], Team.CT, weapon = WeaponId.M4A1S))
        }
        for (i in 0 until tNeeded) {
            bots.add(BotEntity("t_$i", tNames[tIdx++ % tNames.size], Team.T, weapon = WeaponId.AK47))
        }

        if (mode == GameMode.DEATHMATCH) {
            primaryWeapon = if (playerTeam == Team.CT) WeaponId.M4A1S else WeaponId.AK47
            secondaryWeapon = WeaponId.DEAGLE
            activeWeapon = primaryWeapon!!
            pArmor = 100f
            pHasHelmet = true
        } else {
            primaryWeapon = null
            secondaryWeapon = WeaponId.USPS
            activeWeapon = secondaryWeapon
            pArmor = 100f
            pHasHelmet = false
            pHasDefuseKit = false
        }
        refillAllAmmo()
        setupRound(isFirstRound = true)
    }

    private fun setupRound(isFirstRound: Boolean) {
        bombPlanted = false
        bombPlantedSite = ""
        bombTimerSec = 0f
        bombActionProgress = 0f
        bombActionLabel = ""
        smokes.clear()
        tracers.clear()
        particles.clear()
        scopeLevel = 0
        reloading = false
        reloadTimer = 0f
        smokeCount = 1
        flashCount = 1
        flashBlindAlpha = 0f
        damageFlashAlpha = 0f
        hitMarkerAlpha = 0f

        val pSpawns = if (playerTeam == Team.CT) map.ctSpawns else map.tSpawns
        val ps = pSpawns[0]
        px = ps.x; py = ps.y; pz = ps.z; yaw = ps.yaw; pitch = 0f
        pvx = 0f; pvy = 0f; pvz = 0f
        pAlive = true
        pHealth = 100f
        pRespawnTimer = 0f
        recoilPitch = 0f; recoilYaw = 0f
        spreadDynamic = 0f
        refillAllAmmo()

        var ctSlot = if (playerTeam == Team.CT) 1 else 0
        var tSlot = if (playerTeam == Team.T) 1 else 0
        val sitePick = if (Random.nextBoolean()) "A" else "B"

        for (b in bots) {
            val sp = if (b.team == Team.CT) map.ctSpawns[ctSlot++ % map.ctSpawns.size] else map.tSpawns[tSlot++ % map.tSpawns.size]
            b.x = sp.x; b.y = sp.y; b.z = sp.z; b.yaw = sp.yaw
            b.alive = true
            b.health = 100f
            b.armor = if (isFirstRound && mode == GameMode.DEFUSE) 50f else 100f
            b.fireCooldown = 0.4f
            b.reactionTimer = settings.difficulty.reactionSec
            b.muzzleFlash = 0f
            b.hitFlash = 0f
            b.targetSite = sitePick
            b.targetWpIndex = Random.nextInt(map.waypoints.size)
            b.spottedTimer = 0f
            b.weapon = when {
                mode == GameMode.DEFUSE && isFirstRound -> WeaponId.USPS
                b.team == Team.CT -> if (Random.nextFloat() < 0.25f) WeaponId.AWP else WeaponId.M4A1S
                else -> if (Random.nextFloat() < 0.22f) WeaponId.AWP else WeaponId.AK47
            }
        }

        if (mode == GameMode.DEATHMATCH) {
            phase = RoundPhase.LIVE
            timerSec = 180f
            bannerTitle = ""
            bannerSubtitle = ""
            bannerTeam = null
        } else {
            phase = RoundPhase.LIVE
            timerSec = 115f
            bannerTitle = "RAUND $roundNumber"
            bannerSubtitle = if (playerTeam == Team.CT) "A / B maydonlarini himoya qiling" else "Bomba o'rnating yoki raqibni yo'q qiling"
            bannerTeam = playerTeam
            roundEndDelay = 2.0f
        }
        emitHud()
    }

    private fun refillAllAmmo() {
        for (w in WeaponId.entries) {
            ammoMagMap[w] = w.magSize
            ammoResMap[w] = w.reserveMax
        }
    }

    fun selectSlot(slot: WeaponSlot) {
        if (!pAlive) return
        val next = when (slot) {
            WeaponSlot.PRIMARY -> primaryWeapon ?: return
            WeaponSlot.SECONDARY -> secondaryWeapon
            WeaponSlot.KNIFE -> WeaponId.KNIFE
        }
        if (next != activeWeapon) {
            activeWeapon = next
            scopeLevel = 0
            reloading = false
            reloadTimer = 0f
            weaponSwapAnim = 1.0f
            sound.playBuy()
        }
    }

    fun toggleScope() {
        if (!pAlive) return
        if (activeWeapon.isSniper) {
            scopeLevel = (scopeLevel + 1) % 3
            sound.playHit(false)
        } else {
            scopeLevel = if (scopeLevel == 0) 1 else 0
        }
    }

    fun startReload() {
        if (!pAlive || reloading || activeWeapon == WeaponId.KNIFE) return
        val mag = ammoMagMap[activeWeapon] ?: 0
        val res = ammoResMap[activeWeapon] ?: 0
        if (mag >= activeWeapon.magSize || res <= 0) return
        reloading = true
        reloadTimer = activeWeapon.reloadSec
        scopeLevel = 0
        sound.playReload()
    }

    fun throwSmoke() {
        if (!pAlive || smokeCount <= 0) return
        smokeCount--
        val fwdX = sin(yaw); val fwdZ = -cos(yaw)
        val dist = min(11f, map.raycast(px, py + 1.4f, pz, fwdX, -0.05f, fwdZ, 11f) - 1.0f).coerceAtLeast(2.5f)
        val sx = px + fwdX * dist
        val sz = pz + fwdZ * dist
        smokes.add(SmokeCloud(sx, 1.4f, sz, 4.6f, 11f))
        sound.playSmoke()
        for (i in 0 until 18) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val r = Random.nextFloat() * 2.8f
            particles.add(
                ParticleFx(
                    sx + cos(a) * r, 0.8f + Random.nextFloat() * 2.0f, sz + sin(a) * r,
                    cos(a) * 0.6f, 0.35f, sin(a) * 0.6f,
                    3.2f + Random.nextFloat() * 1.4f, 10f, 10f, 0.84f, 0.87f, 0.90f, isSmoke = true
                )
            )
        }
    }

    fun throwFlash() {
        if (!pAlive || flashCount <= 0) return
        flashCount--
        val fwdX = sin(yaw); val fwdZ = -cos(yaw)
        val dist = min(14f, map.raycast(px, py + 1.4f, pz, fwdX, 0f, fwdZ, 14f) - 0.8f).coerceAtLeast(2f)
        val fx = px + fwdX * dist
        val fz = pz + fwdZ * dist
        sound.playFlash()
        // Blind bots in range & LOS
        for (b in bots) {
            if (!b.alive) continue
            val d = hypot2(b.x - fx, b.z - fz)
            if (d < 16f && map.hasLineOfSight(b.x, b.y + 1.5f, b.z, fx, 1.5f, fz)) {
                b.reactionTimer = max(b.reactionTimer, 2.6f)
            }
        }
        // Subtle flash for player if too close looking at it
        val pd = hypot2(px - fx, pz - fz)
        if (pd < 10f) {
            flashBlindAlpha = ((10f - pd) / 10f * 0.55f).coerceIn(0.15f, 0.55f)
        }
        for (i in 0 until 10) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            particles.add(
                ParticleFx(fx, 1.4f, fz, cos(a) * 4f, Random.nextFloat() * 3f, sin(a) * 4f, 1.2f, 0.35f, 0.35f, 1f, 0.98f, 0.85f)
            )
        }
    }

    fun buyWeapon(weaponId: WeaponId): Boolean {
        if (mode == GameMode.DEFUSE && !isInBuyZone()) return false
        if (mode == GameMode.DEFUSE && pMoney < weaponId.price) return false
        if (mode == GameMode.DEFUSE) pMoney -= weaponId.price
        if (weaponId.slot == WeaponSlot.PRIMARY) {
            primaryWeapon = weaponId
            activeWeapon = weaponId
        } else if (weaponId.slot == WeaponSlot.SECONDARY) {
            secondaryWeapon = weaponId
            activeWeapon = weaponId
        }
        ammoMagMap[weaponId] = weaponId.magSize
        ammoResMap[weaponId] = weaponId.reserveMax
        reloading = false
        scopeLevel = 0
        weaponSwapAnim = 1.0f
        sound.playBuy()
        emitHud()
        return true
    }

    fun buyArmor(withHelmet: Boolean): Boolean {
        val cost = if (withHelmet) 1000 else 650
        if (mode == GameMode.DEFUSE && pMoney < cost) return false
        if (mode == GameMode.DEFUSE) pMoney -= cost
        pArmor = 100f
        if (withHelmet) pHasHelmet = true
        sound.playBuy()
        emitHud()
        return true
    }

    fun buyUtility(kind: String): Boolean {
        val cost = when (kind) {
            "smoke" -> 300
            "flash" -> 200
            "kit" -> 400
            else -> return false
        }
        if (mode == GameMode.DEFUSE && pMoney < cost) return false
        if (kind == "kit" && pHasDefuseKit) return false
        if (kind == "smoke" && smokeCount >= 2) return false
        if (kind == "flash" && flashCount >= 2) return false
        if (mode == GameMode.DEFUSE) pMoney -= cost
        when (kind) {
            "smoke" -> smokeCount++
            "flash" -> flashCount++
            "kit" -> pHasDefuseKit = true
        }
        sound.playBuy()
        emitHud()
        return true
    }

    fun isInBuyZone(): Boolean {
        if (mode == GameMode.DEATHMATCH) return true
        val sp = (if (playerTeam == Team.CT) map.ctSpawns else map.tSpawns)[0]
        return hypot2(px - sp.x, pz - sp.z) < 11.5f
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTime += dt

        fpsAccum += dt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
            fpsAccum = 0f
            fpsFrames = 0
        }

        if (paused) return

        // Decay feedback effects
        hitMarkerAlpha = (hitMarkerAlpha - dt * 3.8f).coerceAtLeast(0f)
        damageFlashAlpha = (damageFlashAlpha - dt * 2.2f).coerceAtLeast(0f)
        flashBlindAlpha = (flashBlindAlpha - dt * 0.65f).coerceAtLeast(0f)
        screenShake = (screenShake - dt * 4.5f).coerceAtLeast(0f)
        weaponRecoilKick = (weaponRecoilKick - dt * 7.5f).coerceAtLeast(0f)
        weaponSwapAnim = (weaponSwapAnim - dt * 3.8f).coerceAtLeast(0f)
        playerMuzzleFlash = (playerMuzzleFlash - dt * 16f).coerceAtLeast(0f)
        if (pStreakTimer > 0f) pStreakTimer -= dt

        // Clear intro round banner
        if (phase == RoundPhase.LIVE && roundEndDelay > 0f) {
            roundEndDelay -= dt
            if (roundEndDelay <= 0f) {
                bannerTitle = ""
                bannerSubtitle = ""
                bannerTeam = null
            }
        }

        // Update particles, tracers & smoke
        updateFx(dt)

        if (phase == RoundPhase.ROUND_END || phase == RoundPhase.MATCH_END) {
            roundEndDelay -= dt
            if (phase == RoundPhase.ROUND_END && roundEndDelay <= 0f) {
                roundNumber++
                setupRound(isFirstRound = false)
            }
            hudEmitAccum += dt
            if (hudEmitAccum >= 0.05f) { hudEmitAccum = 0f; emitHud() }
            return
        }

        // Round timer
        if (bombPlanted) {
            bombTimerSec -= dt
            bombBeepTimer -= dt
            if (bombBeepTimer <= 0f) {
                val interval = (bombTimerSec / 38f).coerceIn(0.14f, 0.95f)
                bombBeepTimer = interval
                sound.playBombBeep(bombTimerSec < 10f)
            }
            if (bombTimerSec <= 0f) {
                sound.playExplosion()
                screenShake = 1.6f
                spawnExplosion(bombX, bombY + 0.5f, bombZ)
                finishRound(Team.T, "BOMBA PORTLADI!", "Hujum jamoasi g'alaba qozondi")
                return
            }
        } else {
            timerSec -= dt
            if (timerSec <= 0f) {
                if (mode == GameMode.DEATHMATCH) {
                    finishMatch()
                    return
                } else {
                    finishRound(Team.CT, "VAQT TUGADI", "Maxsus kuchlar g'alaba qozondi")
                    return
                }
            }
        }

        if (pAlive) {
            updatePlayer(dt)
        } else if (mode == GameMode.DEATHMATCH) {
            pRespawnTimer -= dt
            if (pRespawnTimer <= 0f) respawnPlayerDM()
        }

        updateBots(dt)
        checkRoundWinConditions()

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.035f) {
            hudEmitAccum = 0f
            emitHud()
        }
    }

    private fun updatePlayer(dt: Float) {
        // Apply touch look deltas
        val sensMult = (if (scopeLevel == 2) 0.28f else if (scopeLevel == 1) 0.55f else 1.0f) * settings.sensitivity
        val dx = input.lookDeltaX
        val dy = input.lookDeltaY
        input.lookDeltaX = 0f
        input.lookDeltaY = 0f

        yaw += dx * 0.0042f * sensMult
        pitch = (pitch - dy * 0.0038f * sensMult).coerceIn(-1.25f, 1.25f)

        // Smooth recoil recovery
        recoilPitch *= (1f - min(1f, dt * 8.5f))
        recoilYaw *= (1f - min(1f, dt * 8.5f))
        spreadDynamic = (spreadDynamic - dt * 0.07f).coerceAtLeast(0f)

        // Movement relative to camera yaw
        val speedBase = (if (input.crouching) 4.1f else 7.6f) * activeWeapon.moveSpeedMult
        val fwdX = sin(yaw); val fwdZ = -cos(yaw)
        val rightX = cos(yaw); val rightZ = sin(yaw)
        var moveMag = sqrt(input.moveX * input.moveX + input.moveY * input.moveY)
        val mx = if (moveMag > 1f) input.moveX / moveMag else input.moveX
        val my = if (moveMag > 1f) input.moveY / moveMag else input.moveY
        moveMag = moveMag.coerceAtMost(1f)

        pvx = (rightX * mx - fwdX * my) * speedBase
        pvz = (rightZ * mx - fwdZ * my) * speedBase

        val nx = px + pvx * dt
        if (!collides(nx, py, pz, 0.42f)) px = nx
        val nz = pz + pvz * dt
        if (!collides(px, py, nz, 0.42f)) pz = nz

        // Vertical physics & jumping
        if (input.jumpQueued && onGround) {
            pvy = 6.6f
            onGround = false
        }
        input.jumpQueued = false

        pvy -= 18.5f * dt
        py += pvy * dt
        val groundY = map.floorHeightAt(px, pz, py, 0.40f)
        if (py <= groundY) {
            py = groundY
            pvy = 0f
            onGround = true
        } else {
            onGround = false
        }

        if (moveMag > 0.15f && onGround) {
            weaponBobPhase += dt * (if (input.crouching) 6.5f else 11.5f)
            stepTimer -= dt
            if (stepTimer <= 0f) {
                stepTimer = if (input.crouching) 0.56f else 0.34f
                sound.playStep()
            }
        }

        // Handle reloading
        if (reloading) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                reloading = false
                val mag = ammoMagMap[activeWeapon] ?: 0
                val res = ammoResMap[activeWeapon] ?: 0
                val need = activeWeapon.magSize - mag
                val take = min(need, res)
                ammoMagMap[activeWeapon] = mag + take
                ammoResMap[activeWeapon] = res - take
            }
        }

        // Update crosshair target enemy & auto-fire assist!
        val aim = getAimDirection(addSpread = false)
        val eyeY = py + if (input.crouching) 1.15f else 1.62f
        val aimedBot = findCrosshairEnemy(px, eyeY, pz, aim[0], aim[1], aim[2])
        if (aimedBot != null) {
            targetEnemyName = aimedBot.name
            targetEnemyHp = aimedBot.health.toInt()
        } else {
            targetEnemyName = ""
            targetEnemyHp = 0
        }

        // Firing logic (manual fire button OR auto-fire lock on enemy!)
        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        val autoTrigger = settings.autoFire && aimedBot != null && activeWeapon != WeaponId.KNIFE
        val wantsFire = input.firing || input.firePressedOnce || autoTrigger
        input.firePressedOnce = false
        if (wantsFire && fireCooldown <= 0f && !reloading && (activeWeapon.auto || !input.firing || fireCooldown <= 0f)) {
            firePlayerWeapon()
        }

        // Bomb plant / defuse interaction
        val inSite = getPlayerSiteLabel()
        val canPlant = mode == GameMode.DEFUSE && playerTeam == Team.T && !bombPlanted && inSite.isNotEmpty()
        val canDefuse = mode == GameMode.DEFUSE && playerTeam == Team.CT && bombPlanted && hypot2(px - bombX, pz - bombZ) < 3.6f

        if (input.holdingBombAction && (canPlant || canDefuse)) {
            val dur = if (canPlant) 2.8f else if (pHasDefuseKit) 3.2f else 5.0f
            bombActionLabel = if (canPlant) "BOMBA O'RNATILMOQDA ($inSite)" else "ZARARSIZLANTIRILMOQDA..."
            bombActionProgress += dt / dur
            if (bombActionProgress >= 1f) {
                bombActionProgress = 0f
                if (canPlant) {
                    bombPlanted = true
                    bombPlantedSite = inSite
                    bombX = px; bombY = py; bombZ = pz
                    bombTimerSec = 38f
                    bombBeepTimer = 0.6f
                    pMoney += 300
                    bannerTitle = "BOMBA O'RNATILDI!"
                    bannerSubtitle = "$inSite maydoni • 38 soniya qoldi"
                    bannerTeam = Team.T
                    sound.playBombBeep(true)
                } else if (canDefuse) {
                    finishRound(Team.CT, "BOMBA ZARARSIZLANTIRILDI!", "Maxsus kuchlar g'alaba qozondi")
                }
            }
        } else {
            bombActionProgress = 0f
            bombActionLabel = ""
        }
    }

    private fun firePlayerWeapon() {
        val w = activeWeapon
        if (w != WeaponId.KNIFE) {
            val mag = ammoMagMap[w] ?: 0
            if (mag <= 0) {
                startReload()
                return
            }
            ammoMagMap[w] = mag - 1
        }
        fireCooldown = 60f / w.rpm
        weaponRecoilKick = 1.0f
        if (w != WeaponId.KNIFE) {
            playerMuzzleFlash = 1.0f
            val fwdX = sin(yaw); val fwdZ = -cos(yaw)
            val rx = cos(yaw); val rz = sin(yaw)
            val eyeY = py + if (input.crouching) 1.15f else 1.62f
            playerMuzzleWorld[0] = px + fwdX * 0.9f + rx * 0.18f
            playerMuzzleWorld[1] = eyeY - 0.18f
            playerMuzzleWorld[2] = pz + fwdZ * 0.9f + rz * 0.18f
        }
        sound.playWeapon(w, 1.0f)

        val dir = getAimDirection(addSpread = true)
        val eyeY = py + if (input.crouching) 1.15f else 1.62f
        val wallDist = map.raycast(px, eyeY, pz, dir[0], dir[1], dir[2], w.range)

        var hitBot: BotEntity? = null
        var hitDist = wallDist
        var isHeadshot = false

        for (b in bots) {
            if (!b.alive || (mode == GameMode.DEFUSE && b.team == playerTeam)) continue
            val res = raycastBot(px, eyeY, pz, dir[0], dir[1], dir[2], b, hitDist)
            if (res != null && res.first < hitDist) {
                hitDist = res.first
                hitBot = b
                isHeadshot = res.second
            }
        }

        val endX = px + dir[0] * hitDist
        val endY = eyeY + dir[1] * hitDist
        val endZ = pz + dir[2] * hitDist

        if (w != WeaponId.KNIFE) {
            val rx = cos(yaw); val rz = sin(yaw)
            tracers.add(
                BulletTracer(
                    px + dir[0] * 0.7f + rx * 0.15f, eyeY - 0.12f, pz + dir[2] * 0.7f + rz * 0.15f,
                    endX, endY, endZ, 0.09f, 0.09f, isGold = w == WeaponId.AWP || w == WeaponId.DEAGLE
                )
            )
        }

        if (hitBot != null) {
            val dmg = if (isHeadshot) w.damage * w.headshotMult else w.damage * (if (hitBot.armor > 0f) 0.78f else 1f)
            hitBot.armor = (hitBot.armor - dmg * 0.25f).coerceAtLeast(0f)
            hitBot.health -= dmg
            hitBot.hitFlash = 1.0f
            hitBot.spottedTimer = 3.0f
            hitMarkerAlpha = 1.0f
            hitMarkerHeadshot = isHeadshot
            sound.playHit(isHeadshot)
            spawnImpactParticles(endX, endY, endZ, isBlood = true, headshot = isHeadshot)

            if (hitBot.health <= 0f) {
                hitBot.alive = false
                hitBot.deaths++
                hitBot.respawnTimer = 2.6f
                pKills++
                if (isHeadshot) pHeadshots++
                pMoney = (pMoney + w.killReward).coerceAtMost(16000)
                pStreak++
                pStreakTimer = 5.5f
                settingsStore.recordKill(isHeadshot)
                addKillFeed("SIZ", playerTeam, hitBot.name, hitBot.team, w.displayName, isHeadshot)
            }
        } else if (hitDist < w.range && w != WeaponId.KNIFE) {
            spawnImpactParticles(endX, endY, endZ, isBlood = false, headshot = false)
        }

        // Apply crisp CS2 recoil kick
        recoilPitch = (recoilPitch + w.recoilPitch).coerceAtMost(0.24f)
        recoilYaw += (Random.nextFloat() * 2f - 1f) * w.recoilYaw
        spreadDynamic = (spreadDynamic + w.spreadShot).coerceAtMost(0.085f)
        screenShake = (screenShake + if (w.isSniper) 0.55f else 0.14f).coerceAtMost(0.8f)

        if (w.isSniper && scopeLevel > 0) scopeLevel = 0
        if (w != WeaponId.KNIFE && (ammoMagMap[w] ?: 0) == 0) startReload()
    }

    private fun getAimDirection(addSpread: Boolean): FloatArray {
        val totalPitch = pitch + recoilPitch
        val totalYaw = yaw + recoilYaw
        val cp = cos(totalPitch)
        var dx = sin(totalYaw) * cp
        var dy = sin(totalPitch)
        var dz = -cos(totalYaw) * cp

        if (addSpread) {
            val moveSpeed = hypot2(pvx, pvz)
            val movingFactor = (moveSpeed / 7.5f).coerceIn(0f, 1f)
            val scopeMult = if (activeWeapon.isSniper && scopeLevel > 0) 0.08f else 1f
            val spread = (activeWeapon.spreadBase + spreadDynamic + movingFactor * activeWeapon.spreadMove) * scopeMult
            dx += (Random.nextFloat() * 2f - 1f) * spread
            dy += (Random.nextFloat() * 2f - 1f) * spread
            dz += (Random.nextFloat() * 2f - 1f) * spread
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
            dx /= len; dy /= len; dz /= len
        }
        return floatArrayOf(dx, dy, dz)
    }

    private fun updateBots(dt: Float) {
        val diff = settings.difficulty
        for (b in bots) {
            b.muzzleFlash = (b.muzzleFlash - dt * 15f).coerceAtLeast(0f)
            b.hitFlash = (b.hitFlash - dt * 6f).coerceAtLeast(0f)
            b.spottedTimer = (b.spottedTimer - dt).coerceAtLeast(0f)
            if (!b.alive) {
                if (mode == GameMode.DEATHMATCH) {
                    b.respawnTimer -= dt
                    if (b.respawnTimer <= 0f) respawnBotDM(b)
                }
                continue
            }
            b.fireCooldown = (b.fireCooldown - dt).coerceAtLeast(0f)

            // Find closest visible enemy (player or opposing bot)
            var targetX = 0f; var targetY = 0f; var targetZ = 0f
            var targetDist = 52f
            var targetIsPlayer = false
            var targetBot: BotEntity? = null

            if (pAlive && (mode == GameMode.DEATHMATCH || b.team != playerTeam)) {
                val d = hypot2(px - b.x, pz - b.z)
                val eye = py + if (input.crouching) 1.15f else 1.55f
                if (d < targetDist && !isBlockedBySmoke(b.x, b.z, px, pz) && map.hasLineOfSight(b.x, b.y + 1.5f, b.z, px, eye, pz)) {
                    targetDist = d; targetX = px; targetY = eye; targetZ = pz; targetIsPlayer = true
                }
            }
            for (other in bots) {
                if (!other.alive || other.id == b.id || (mode == GameMode.DEFUSE && other.team == b.team)) continue
                val d = hypot2(other.x - b.x, other.z - b.z)
                if (d < targetDist && !isBlockedBySmoke(b.x, b.z, other.x, other.z) && map.hasLineOfSight(b.x, b.y + 1.5f, b.z, other.x, other.y + 1.45f, other.z)) {
                    targetDist = d; targetX = other.x; targetY = other.y + 1.45f; targetZ = other.z
                    targetIsPlayer = false; targetBot = other
                }
            }

            if (targetIsPlayer || targetBot != null) {
                b.spottedTimer = 2.0f
                val aimYaw = atan2(targetX - b.x, targetZ - b.z)
                b.yaw = lerpAngle(b.yaw, aimYaw, dt * 8f)

                // Strafe while peeking
                b.strafeTimer -= dt
                if (b.strafeTimer <= 0f) {
                    b.strafeTimer = 0.8f + Random.nextFloat() * 1.4f
                    b.strafeDir = -b.strafeDir
                }
                val sx = cos(b.yaw) * b.strafeDir * 2.8f
                val sz = -sin(b.yaw) * b.strafeDir * 2.8f
                if (!collides(b.x + sx * dt, b.y, b.z, 0.45f)) b.x += sx * dt
                if (!collides(b.x, b.y, b.z + sz * dt, 0.45f)) b.z += sz * dt
                b.stridePhase += dt * 7f

                b.reactionTimer -= dt
                if (b.reactionTimer <= 0f && b.fireCooldown <= 0f) {
                    fireBot(b, targetX, targetY, targetZ, targetIsPlayer, targetBot, diff)
                }
            } else {
                b.reactionTimer = diff.reactionSec * (0.7f + Random.nextFloat() * 0.5f)
                // Patrol toward objective or waypoint
                val goal = if (mode == GameMode.DEFUSE && bombPlanted) {
                    Pair(bombX, bombZ)
                } else {
                    val wp = map.waypoints[b.targetWpIndex % map.waypoints.size]
                    Pair(wp.x, wp.z)
                }
                val dx = goal.first - b.x
                val dz = goal.second - b.z
                val d = hypot2(dx, dz)
                if (d < 2.8f) {
                    b.targetWpIndex = Random.nextInt(map.waypoints.size)
                } else {
                    val spd = 4.6f
                    val mvX = dx / d * spd
                    val mvZ = dz / d * spd
                    val prevX = b.x; val prevZ = b.z
                    if (!collides(b.x + mvX * dt, b.y, b.z, 0.46f)) b.x += mvX * dt
                    if (!collides(b.x, b.y, b.z + mvZ * dt, 0.46f)) b.z += mvZ * dt
                    if (hypot2(b.x - prevX, b.z - prevZ) < 0.01f) {
                        b.targetWpIndex = Random.nextInt(map.waypoints.size)
                    }
                    b.yaw = lerpAngle(b.yaw, atan2(dx, dz), dt * 6f)
                    b.stridePhase += dt * 9.5f
                }
            }
            b.y = map.floorHeightAt(b.x, b.z, b.y, 0.42f)
        }
    }

    private fun fireBot(
        b: BotEntity, tx: Float, ty: Float, tz: Float,
        targetIsPlayer: Boolean, targetBot: BotEntity?, diff: BotDifficulty
    ) {
        val w = b.weapon
        b.fireCooldown = (60f / w.rpm) / diff.fireRateMult * (1.4f + Random.nextFloat() * 1.1f)
        b.muzzleFlash = 1.0f

        val dist = hypot2(tx - b.x, tz - b.z)
        if (dist < 28f) sound.playWeapon(w, (1f - dist / 32f).coerceIn(0.15f, 0.55f))

        val err = diff.aimErrorRad
        val endX = tx + (Random.nextFloat() * 2f - 1f) * dist * err * 2.2f
        val endY = ty + (Random.nextFloat() * 2f - 1f) * dist * err * 1.6f
        val endZ = tz + (Random.nextFloat() * 2f - 1f) * dist * err * 2.2f
        tracers.add(BulletTracer(b.x, b.y + 1.38f, b.z, endX, endY, endZ, 0.09f, 0.09f, isGold = false))

        val hitChance = ((1f - dist / 60f) * 0.62f * diff.fireRateMult).coerceIn(0.14f, 0.58f)
        if (Random.nextFloat() < hitChance) {
            val rawDmg = w.damage * 0.42f
            if (targetIsPlayer && pAlive) {
                damagePlayer(rawDmg, b)
            } else if (targetBot != null && targetBot.alive) {
                targetBot.health -= rawDmg
                targetBot.hitFlash = 1f
                if (targetBot.health <= 0f) {
                    targetBot.alive = false
                    targetBot.deaths++
                    targetBot.respawnTimer = 2.6f
                    b.kills++
                    addKillFeed(b.name, b.team, targetBot.name, targetBot.team, w.displayName, Random.nextFloat() < 0.25f)
                }
            }
        }
    }

    private fun damagePlayer(rawDmg: Float, attacker: BotEntity) {
        val dmg = if (pArmor > 0f) rawDmg * 0.70f else rawDmg
        pArmor = (pArmor - rawDmg * 0.22f).coerceAtLeast(0f)
        pHealth -= dmg
        damageFlashAlpha = 0.85f
        damageDirAngle = atan2(attacker.x - px, -(attacker.z - pz)) - yaw
        screenShake = (screenShake + 0.35f).coerceAtMost(0.9f)
        sound.playHit(false)

        if (pHealth <= 0f) {
            pHealth = 0f
            pAlive = false
            pDeaths++
            pStreak = 0
            scopeLevel = 0
            pRespawnTimer = 2.8f
            attacker.kills++
            addKillFeed(attacker.name, attacker.team, "SIZ", playerTeam, attacker.weapon.displayName, false)
        }
    }

    private fun checkRoundWinConditions() {
        if (mode == GameMode.DEATHMATCH) return
        val ctAlive = countAlive(Team.CT)
        val tAlive = countAlive(Team.T)
        if (tAlive == 0 && !bombPlanted) {
            finishRound(Team.CT, "RAUND G'ALABASI", "Barcha hujumchilar yo'q qilindi")
        } else if (ctAlive == 0) {
            finishRound(Team.T, "RAUND G'ALABASI", "Barcha himoyachilar yo'q qilindi")
        }
    }

    private fun finishRound(winner: Team, title: String, subtitle: String) {
        if (winner == Team.CT) ctScore++ else tScore++
        val playerWon = winner == playerTeam
        pMoney = (pMoney + if (playerWon) 3250 else 1900).coerceAtMost(16000)
        sound.playRoundEnd(playerWon)
        bannerTitle = title
        bannerSubtitle = subtitle
        bannerTeam = winner

        if (ctScore >= 7 || tScore >= 7) {
            finishMatch()
        } else {
            phase = RoundPhase.ROUND_END
            roundEndDelay = 3.2f
        }
        emitHud()
    }

    private fun finishMatch() {
        phase = RoundPhase.MATCH_END
        val won = if (mode == GameMode.DEATHMATCH) {
            bots.all { pKills >= it.kills }
        } else {
            (playerTeam == Team.CT && ctScore > tScore) || (playerTeam == Team.T && tScore > ctScore)
        }
        settingsStore.recordMatchEnd(won)
        bannerTitle = if (won) "G'ALABA!" else "MAG'LUBIYAT"
        bannerSubtitle = if (mode == GameMode.DEATHMATCH) "Siz $pKills ta raqibni yo'q qildingiz" else "Yakuniy hisob: $ctScore - $tScore"
        bannerTeam = if (won) playerTeam else if (playerTeam == Team.CT) Team.T else Team.CT
        roundEndDelay = 999f
        emitHud()
    }

    private fun respawnPlayerDM() {
        val sp = map.dmSpawns[Random.nextInt(map.dmSpawns.size)]
        px = sp.x; py = sp.y; pz = sp.z; yaw = sp.yaw; pitch = 0f
        pHealth = 100f; pArmor = 100f; pAlive = true
        refillAllAmmo()
    }

    private fun respawnBotDM(b: BotEntity) {
        val sp = map.dmSpawns[Random.nextInt(map.dmSpawns.size)]
        b.x = sp.x; b.y = sp.y; b.z = sp.z; b.yaw = sp.yaw
        b.health = 100f; b.armor = 100f; b.alive = true
    }

    private fun findCrosshairEnemy(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float): BotEntity? {
        val wall = map.raycast(ox, oy, oz, dx, dy, dz, activeWeapon.range)
        var best: BotEntity? = null
        var bestD = wall
        for (b in bots) {
            if (!b.alive || (mode == GameMode.DEFUSE && b.team == playerTeam)) continue
            val hit = raycastBot(ox, oy, oz, dx, dy, dz, b, bestD)
            if (hit != null && hit.first < bestD) {
                bestD = hit.first
                best = b
            }
        }
        return best
    }

    private fun raycastBot(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, b: BotEntity, maxDist: Float): Pair<Float, Boolean>? {
        val headHit = raySphere(ox, oy, oz, dx, dy, dz, b.x, b.y + 1.62f, b.z, 0.27f)
        if (headHit != null && headHit < maxDist) return headHit to true
        val bodyHit = raySphere(ox, oy, oz, dx, dy, dz, b.x, b.y + 1.15f, b.z, 0.42f)
        if (bodyHit != null && bodyHit < maxDist) return bodyHit to false
        val legHit = raySphere(ox, oy, oz, dx, dy, dz, b.x, b.y + 0.55f, b.z, 0.36f)
        if (legHit != null && legHit < maxDist) return legHit to false
        return null
    }

    private fun raySphere(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, cx: Float, cy: Float, cz: Float, r: Float): Float? {
        val ocX = ox - cx; val ocY = oy - cy; val ocZ = oz - cz
        val b = ocX * dx + ocY * dy + ocZ * dz
        val c = ocX * ocX + ocY * ocY + ocZ * ocZ - r * r
        val disc = b * b - c
        if (disc < 0f) return null
        val t = -b - sqrt(disc)
        return if (t >= 0f) t else null
    }

    private fun collides(x: Float, y: Float, z: Float, radius: Float): Boolean {
        val footTop = y + 0.62f
        val headY = y + 1.72f
        for (i in map.blocks.indices) {
            val bl = map.blocks[i]
            if (!bl.collide) continue
            if (bl.maxY > footTop && bl.minY < headY) {
                if (x + radius > bl.minX && x - radius < bl.maxX && z + radius > bl.minZ && z - radius < bl.maxZ) {
                    return true
                }
            }
        }
        return false
    }

    private fun isBlockedBySmoke(x1: Float, z1: Float, x2: Float, z2: Float): Boolean {
        for (s in smokes) {
            val dx = x2 - x1; val dz = z2 - z1
            val len2 = dx * dx + dz * dz
            if (len2 < 0.01f) continue
            val t = (((s.x - x1) * dx + (s.z - z1) * dz) / len2).coerceIn(0f, 1f)
            val cx = x1 + dx * t; val cz = z1 + dz * t
            if (hypot2(cx - s.x, cz - s.z) < s.radius * 0.85f) return true
        }
        return false
    }

    private fun playerInsideSmokeAlpha(): Float {
        var alpha = 0f
        for (s in smokes) {
            val d = hypot2(px - s.x, pz - s.z)
            if (d < s.radius) {
                alpha = max(alpha, ((s.radius - d) / s.radius * 1.15f).coerceIn(0f, 0.86f))
            }
        }
        return alpha
    }

    private fun spawnImpactParticles(x: Float, y: Float, z: Float, isBlood: Boolean, headshot: Boolean) {
        val count = if (headshot) 12 else 6
        for (i in 0 until count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = Random.nextFloat() * (if (headshot) 5.5f else 3.2f)
            particles.add(
                ParticleFx(
                    x, y, z,
                    cos(a) * spd, Random.nextFloat() * 3.5f + 0.6f, sin(a) * spd,
                    if (isBlood) 0.16f else 0.28f,
                    0.32f, 0.32f,
                    if (isBlood) 0.92f else 0.86f,
                    if (isBlood) 0.14f else 0.78f,
                    if (isBlood) 0.14f else 0.64f
                )
            )
        }
    }

    private fun spawnExplosion(x: Float, y: Float, z: Float) {
        for (i in 0 until 28) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = Random.nextFloat() * 14f + 3f
            particles.add(
                ParticleFx(
                    x, y, z, cos(a) * spd, Random.nextFloat() * 11f + 3f, sin(a) * spd,
                    2.6f, 1.1f, 1.1f, 1.0f, 0.56f, 0.14f, isSmoke = true
                )
            )
        }
    }

    private fun updateFx(dt: Float) {
        val tIt = tracers.iterator()
        while (tIt.hasNext()) {
            val t = tIt.next()
            t.life -= dt
            if (t.life <= 0f) tIt.remove()
        }
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIt.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                if (!p.isSmoke) p.vy -= 9.8f * dt
                else p.size += dt * 0.45f
            }
        }
        val sIt = smokes.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life -= dt
            if (s.life <= 0f) sIt.remove()
        }
    }

    private fun getPlayerSiteLabel(): String {
        if (hypot2(px - map.siteA.x, pz - map.siteA.z) < map.siteA.radius) return "A"
        if (hypot2(px - map.siteB.x, pz - map.siteB.z) < map.siteB.radius) return "B"
        return ""
    }

    private fun countAlive(team: Team): Int {
        var c = if (pAlive && playerTeam == team) 1 else 0
        for (b in bots) if (b.alive && b.team == team) c++
        return c
    }

    private fun addKillFeed(killer: String, kTeam: Team, victim: String, vTeam: Team, weapon: String, hs: Boolean) {
        killFeed.add(0, KillFeedEntry(nextKillId++, killer, kTeam, victim, vTeam, weapon, hs, System.currentTimeMillis()))
        if (killFeed.size > 4) killFeed.removeAt(killFeed.lastIndex)
    }

    private fun emitHud() {
        val rows = ArrayList<CombatantScoreRow>(bots.size + 1)
        rows.add(CombatantScoreRow("player", "SIZ", playerTeam, true, pAlive, pKills, pDeaths, pHeadshots, pMoney, pKills * 2))
        for (b in bots) {
            rows.add(CombatantScoreRow(b.id, b.name, b.team, false, b.alive, b.kills, b.deaths, b.headshots, b.money, b.kills * 2))
        }
        rows.sortByDescending { it.kills }

        val radar = ArrayList<RadarDot>()
        radar.add(RadarDot(px, pz, playerTeam, isPlayer = true))
        for (b in bots) {
            if (!b.alive) continue
            if (b.team == playerTeam || b.spottedTimer > 0f || mode == GameMode.DEATHMATCH) {
                radar.add(RadarDot(b.x, b.z, b.team, isPlayer = false))
            }
        }
        if (bombPlanted) {
            radar.add(RadarDot(bombX, bombZ, Team.T, isPlayer = false, isBomb = true))
        }

        val streakText = if (pStreakTimer > 0f && pStreak >= 2) {
            when (pStreak) {
                2 -> "IKKILIK!"
                3 -> "UCHTALIK!"
                4 -> "TO'RTTALIK!"
                else -> "ACE!"
            }
        } else ""

        _hudState.value = HudSnapshot(
            mapId = mapId,
            mode = mode,
            playerTeam = playerTeam,
            phase = phase,
            roundNumber = roundNumber,
            ctScore = ctScore,
            tScore = tScore,
            timerSeconds = if (bombPlanted) bombTimerSec else timerSec.coerceAtLeast(0f),
            bombTimerSeconds = bombTimerSec.coerceAtLeast(0f),
            bombPlantedSite = bombPlantedSite,
            bombCarrierHasBomb = mode == GameMode.DEFUSE && playerTeam == Team.T && !bombPlanted,
            inPlantZoneSite = getPlayerSiteLabel(),
            canDefuseBomb = mode == GameMode.DEFUSE && playerTeam == Team.CT && bombPlanted && hypot2(px - bombX, pz - bombZ) < 3.6f,
            bombActionProgress = bombActionProgress.coerceIn(0f, 1f),
            bombActionLabel = bombActionLabel,
            bannerTitle = bannerTitle,
            bannerSubtitle = bannerSubtitle,
            bannerTeam = bannerTeam,
            alive = pAlive,
            health = pHealth.toInt().coerceIn(0, 100),
            armor = pArmor.toInt().coerceIn(0, 100),
            money = pMoney,
            hasHelmet = pHasHelmet,
            hasDefuseKit = pHasDefuseKit,
            primaryWeapon = primaryWeapon,
            secondaryWeapon = secondaryWeapon,
            activeWeapon = activeWeapon,
            ammoInMag = ammoMagMap[activeWeapon] ?: 0,
            ammoReserve = ammoResMap[activeWeapon] ?: 0,
            reloading = reloading,
            reloadProgress = if (reloading && activeWeapon.reloadSec > 0f) (1f - reloadTimer / activeWeapon.reloadSec).coerceIn(0f, 1f) else 0f,
            scopeLevel = scopeLevel,
            smokeCount = smokeCount,
            flashCount = flashCount,
            crouching = input.crouching,
            inBuyZone = isInBuyZone(),
            crosshairSpread = (activeWeapon.spreadBase + spreadDynamic + (hypot2(pvx, pvz) / 7.5f) * activeWeapon.spreadMove) * 320f,
            hitMarkerAlpha = hitMarkerAlpha,
            hitMarkerHeadshot = hitMarkerHeadshot,
            damageFlashAlpha = damageFlashAlpha,
            damageDirAngle = damageDirAngle,
            flashBlindAlpha = flashBlindAlpha,
            smokeOverlayAlpha = playerInsideSmokeAlpha(),
            killFeed = killFeed.toList(),
            killStreakText = streakText,
            scoreboard = rows,
            playerX = px,
            playerZ = pz,
            playerYaw = yaw,
            radarDots = radar,
            ctAlive = countAlive(Team.CT),
            tAlive = countAlive(Team.T),
            targetEnemyName = targetEnemyName,
            targetEnemyHp = targetEnemyHp,
            respawnTimer = pRespawnTimer.coerceAtLeast(0f),
            fps = currentFps,
            autoFireEnabled = settings.autoFire,
            crosshairColorIndex = settings.crosshairColorIndex,
            soundEnabled = settings.soundEnabled
        )
    }

    private fun hypot2(x: Float, z: Float): Float = sqrt(x * x + z * z)
    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = b - a
        while (diff > PI) diff -= (2 * PI).toFloat()
        while (diff < -PI) diff += (2 * PI).toFloat()
        return a + diff * t.coerceIn(0f, 1f)
    }
}
