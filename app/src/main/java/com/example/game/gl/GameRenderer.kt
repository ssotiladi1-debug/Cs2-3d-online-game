package com.example.game.gl

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.data.MapId
import com.example.game.data.WeaponId
import com.example.game.engine.GameEngine
import com.example.game.world.BlockMaterial
import com.example.game.world.TacticalMap
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GameRenderer(private val engine: GameEngine) : GLSurfaceView.Renderer {
    private lateinit var worldShader: ShaderProgram
    private lateinit var objectShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var particleShader: ShaderProgram

    private val textures = ProceduralTextures()
    private val weapons = WeaponModels()
    private val operators = OperatorModel()

    private lateinit var skyVB: FloatBuffer
    private lateinit var skyIB: ShortBuffer
    private var skyIndexCount = 0

    private lateinit var quadVB: FloatBuffer
    private lateinit var quadIB: ShortBuffer
    private lateinit var tracerVB: FloatBuffer

    private var builtMapId: MapId? = null
    private val mapBatches = mutableMapOf<BlockMaterial, WorldMesh>()
    private var floorMesh: WorldMesh? = null
    private var palmBarkMesh: WorldMesh? = null
    private var palmLeafMesh: WorldMesh? = null
    private var siteAMesh: WorldMesh? = null
    private var siteBMesh: WorldMesh? = null

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    private var lastTimeNs = System.nanoTime()
    private var aspect = 16f / 9f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.76f, 0.78f, 0.80f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        worldShader = ShaderProgram(Shaders.WORLD_VERTEX, Shaders.WORLD_FRAGMENT)
        objectShader = ShaderProgram(Shaders.OBJECT_VERTEX, Shaders.OBJECT_FRAGMENT)
        skyShader = ShaderProgram(Shaders.SKY_VERTEX, Shaders.SKY_FRAGMENT)
        particleShader = ShaderProgram(Shaders.PARTICLE_VERTEX, Shaders.PARTICLE_FRAGMENT)

        textures.initAll()
        weapons.initAll()
        operators.initAll()

        val sky = SkyGeometry.buildSkyDome()
        skyVB = sky.first
        skyIB = sky.second
        skyIndexCount = sky.second.capacity()

        val q = SkyGeometry.buildUnitQuad()
        quadVB = q.first
        quadIB = q.second

        tracerVB = ByteBuffer.allocateDirect(6 * 4 * 2).order(ByteOrder.nativeOrder()).asFloatBuffer()
        builtMapId = null
        lastTimeNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height.coerceAtLeast(1))
        aspect = width.toFloat() / height.coerceAtLeast(1)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastTimeNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastTimeNs = now

        engine.update(dt)

        val currentMap = engine.map
        if (builtMapId != currentMap.id) {
            rebuildMapMeshes(currentMap)
            builtMapId = currentMap.id
        }

        // Dynamic camera FOV (snappy zoom for AWP & tactical rifle ADS!)
        val targetFov = when {
            engine.activeWeapon.isSniper && engine.scopeLevel == 2 -> 14f
            engine.activeWeapon.isSniper && engine.scopeLevel == 1 -> 30f
            engine.scopeLevel == 1 -> 52f
            else -> 72f
        }
        Matrix.perspectiveM(projMatrix, 0, targetFov, aspect, 0.1f, 380f)

        val shake = engine.screenShake
        val shakeX = if (shake > 0.01f) (sin(engine.worldTime * 57f) * shake * 0.04f) else 0f
        val shakeY = if (shake > 0.01f) (cos(engine.worldTime * 63f) * shake * 0.04f) else 0f

        val eyeY = engine.py + if (engine.input.crouching) 1.15f else 1.62f
        val totalPitch = (engine.pitch + engine.recoilPitch * 0.85f).coerceIn(-1.4f, 1.4f)
        val totalYaw = engine.yaw + engine.recoilYaw * 0.6f
        val cp = cos(totalPitch)
        val lookX = sin(totalYaw) * cp
        val lookY = sin(totalPitch)
        val lookZ = -cos(totalYaw) * cp

        Matrix.setLookAtM(
            viewMatrix, 0,
            engine.px + shakeX, eyeY + shakeY, engine.pz,
            engine.px + lookX + shakeX, eyeY + lookY + shakeY, engine.pz + lookZ,
            0f, 1f, 0f
        )

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Sky Dome
        drawSky(currentMap.id, lookX, lookY, lookZ)

        // 2. World normal-mapped architecture, crates, containers, floor, palms, bombsite decals
        drawWorld(currentMap, eyeY)

        // 3. Soft ground contact shadows under operators
        drawShadows()

        // 4. Articulated 3D CT & T operators + planted C4 bomb
        drawOperators(currentMap.id, eyeY)
        if (engine.bombPlanted) drawBomb(currentMap.id, eyeY)

        // 5. Tracers, smoke clouds, muzzle flashes, sparks
        drawEffects(lookX, lookY, lookZ)

        // 6. Depth-cleared First-Person Viewmodel Weapon
        if (engine.pAlive && !(engine.activeWeapon.isSniper && engine.scopeLevel > 0)) {
            drawViewmodel(currentMap.id)
        }
    }

    private fun drawSky(mapId: MapId, lookX: Float, lookY: Float, lookZ: Float) {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        skyShader.use()
        val skyView = FloatArray(16)
        Matrix.setLookAtM(skyView, 0, 0f, 0f, 0f, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, skyView, 0)
        GLES20.glUniformMatrix4fv(skyShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
        val sun = SkyGeometry.normalizeVec(mapId.sunDir)
        GLES20.glUniform3fv(skyShader.uniform("uSunDir"), 1, sun, 0)
        GLES20.glUniform1f(skyShader.uniform("uTime"), engine.worldTime)
        if (mapId == MapId.INFERNO) {
            GLES20.glUniform3f(skyShader.uniform("uHorizonColor"), 0.90f, 0.78f, 0.62f)
            GLES20.glUniform3f(skyShader.uniform("uZenithColor"), 0.24f, 0.44f, 0.78f)
        } else {
            GLES20.glUniform3f(skyShader.uniform("uHorizonColor"), 0.88f, 0.83f, 0.74f)
            GLES20.glUniform3f(skyShader.uniform("uZenithColor"), 0.22f, 0.48f, 0.86f)
        }

        val aPos = skyShader.attr("aPosition")
        skyVB.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, skyVB)
        GLES20.glEnableVertexAttribArray(aPos)
        skyIB.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, skyIndexCount, GLES20.GL_UNSIGNED_SHORT, skyIB)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun drawWorld(map: TacticalMap, eyeY: Float) {
        worldShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uniform("uModel"), 1, false, identityMatrix, 0)
        GLES20.glUniform3f(worldShader.uniform("uCamPos"), engine.px, eyeY, engine.pz)

        val sun = SkyGeometry.normalizeVec(map.id.sunDir)
        GLES20.glUniform3fv(worldShader.uniform("uSunDir"), 1, sun, 0)
        GLES20.glUniform3fv(worldShader.uniform("uSunColor"), 1, map.id.sunColor, 0)
        GLES20.glUniform3fv(worldShader.uniform("uSkyColor"), 1, map.id.skyColor, 0)
        GLES20.glUniform3fv(worldShader.uniform("uGroundColor"), 1, map.id.groundBounce, 0)
        GLES20.glUniform3fv(worldShader.uniform("uFogColor"), 1, map.id.fogColor, 0)
        GLES20.glUniform1f(worldShader.uniform("uFogDensity"), map.id.fogDensity)
        GLES20.glUniform3fv(worldShader.uniform("uFlashPos"), 1, engine.playerMuzzleWorld, 0)
        GLES20.glUniform1f(worldShader.uniform("uFlashIntensity"), engine.playerMuzzleFlash)

        val aPos = worldShader.attr("aPosition")
        val aNorm = worldShader.attr("aNormal")
        val aUv = worldShader.attr("aTexCoord")
        val aTan = worldShader.attr("aTangent")

        fun bindTex(pair: TexturePair, spec: Float, shininess: Float, bump: Float, ao: Float) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, pair.diffuseId)
            GLES20.glUniform1i(worldShader.uniform("uDiffuse"), 0)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, pair.normalId)
            GLES20.glUniform1i(worldShader.uniform("uNormalMap"), 1)

            GLES20.glUniform1f(worldShader.uniform("uSpecStrength"), spec)
            GLES20.glUniform1f(worldShader.uniform("uShininess"), shininess)
            GLES20.glUniform1f(worldShader.uniform("uBumpStrength"), bump)
            GLES20.glUniform1f(worldShader.uniform("uEnableAO"), ao)
            GLES20.glUniform3f(worldShader.uniform("uTint"), 1f, 1f, 1f)
        }

        // Cobblestone floor
        floorMesh?.let {
            bindTex(textures.sandstoneFloor, spec = 0.22f, shininess = 24f, bump = 1.2f, ao = 0f)
            it.draw(aPos, aNorm, aUv, aTan)
        }

        // Bombsite A & B painted decals
        siteAMesh?.let {
            bindTex(textures.bombSiteA, spec = 0.15f, shininess = 18f, bump = 0.6f, ao = 0f)
            it.draw(aPos, aNorm, aUv, aTan)
        }
        siteBMesh?.let {
            bindTex(textures.bombSiteB, spec = 0.15f, shininess = 18f, bump = 0.6f, ao = 0f)
            it.draw(aPos, aNorm, aUv, aTan)
        }

        // Architecture & props
        mapBatches[BlockMaterial.WALL]?.let {
            bindTex(textures.sandstoneWall, spec = 0.14f, shininess = 18f, bump = 1.15f, ao = 1f)
            it.draw(aPos, aNorm, aUv, aTan)
        }
        mapBatches[BlockMaterial.TERRACOTTA]?.let {
            bindTex(textures.terracottaWall, spec = 0.18f, shininess = 20f, bump = 1.15f, ao = 1f)
            it.draw(aPos, aNorm, aUv, aTan)
        }
        mapBatches[BlockMaterial.WOOD_CRATE]?.let {
            bindTex(textures.woodCrate, spec = 0.20f, shininess = 26f, bump = 1.25f, ao = 1f)
            it.draw(aPos, aNorm, aUv, aTan)
        }
        mapBatches[BlockMaterial.STEEL_CONTAINER]?.let {
            bindTex(textures.steelContainer, spec = 0.62f, shininess = 54f, bump = 1.45f, ao = 1f)
            it.draw(aPos, aNorm, aUv, aTan)
        }
        mapBatches[BlockMaterial.CONCRETE]?.let {
            bindTex(textures.concrete, spec = 0.16f, shininess = 20f, bump = 0.9f, ao = 1f)
            it.draw(aPos, aNorm, aUv, aTan)
        }
        mapBatches[BlockMaterial.DOUBLE_DOOR]?.let {
            bindTex(textures.doubleDoor, spec = 0.30f, shininess = 32f, bump = 1.25f, ao = 1f)
            it.draw(aPos, aNorm, aUv, aTan)
        }

        // Palms
        palmBarkMesh?.let {
            bindTex(textures.palmBark, spec = 0.10f, shininess = 10f, bump = 0.4f, ao = 1f)
            it.draw(aPos, aNorm, aUv, aTan)
        }
        palmLeafMesh?.let {
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            bindTex(textures.palmLeaf, spec = 0.22f, shininess = 18f, bump = 0.3f, ao = 0f)
            it.draw(aPos, aNorm, aUv, aTan)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        }
    }

    private fun drawShadows() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        particleShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.shadowTex)
        GLES20.glUniform1i(particleShader.uniform("uTexture"), 0)
        GLES20.glUniform4f(particleShader.uniform("uColor"), 0f, 0f, 0f, 0.58f)
        val aPos = particleShader.attr("aPosition")
        val aUv = particleShader.attr("aTexCoord")
        bindQuadAttribs(aPos, aUv)

        for (b in engine.bots) {
            if (!b.alive) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, b.x, b.y + 0.04f, b.z)
            Matrix.rotateM(modelMatrix, 0, -90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.35f, 1.35f, 1f)
            Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(particleShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
            quadIB.position(0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, 6, GLES20.GL_UNSIGNED_SHORT, quadIB)
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawOperators(mapId: MapId, eyeY: Float) {
        objectShader.use()
        GLES20.glUniform3f(objectShader.uniform("uCamPos"), engine.px, eyeY, engine.pz)
        GLES20.glUniform3fv(objectShader.uniform("uSunDir"), 1, SkyGeometry.normalizeVec(mapId.sunDir), 0)
        GLES20.glUniform3fv(objectShader.uniform("uSunColor"), 1, mapId.sunColor, 0)
        GLES20.glUniform3fv(objectShader.uniform("uSkyColor"), 1, mapId.skyColor, 0)
        GLES20.glUniform3fv(objectShader.uniform("uGroundColor"), 1, mapId.groundBounce, 0)
        GLES20.glUniform1f(objectShader.uniform("uSpecStrength"), 0.34f)
        GLES20.glUniform1f(objectShader.uniform("uShininess"), 28f)
        GLES20.glUniform1f(objectShader.uniform("uMetallic"), 0.25f)
        GLES20.glUniform1f(objectShader.uniform("uRimStrength"), 0.45f)

        val aPos = objectShader.attr("aPosition")
        val aNorm = objectShader.attr("aNormal")
        val aCol = objectShader.attr("aColor")

        for (b in engine.bots) {
            if (!b.alive) continue
            val yawDeg = Math.toDegrees(b.yaw.toDouble()).toFloat()
            val flashTint = b.hitFlash * 0.8f
            GLES20.glUniform3f(objectShader.uniform("uTint"), 1f + flashTint, 1f - flashTint * 0.4f, 1f - flashTint * 0.4f)
            GLES20.glUniform1f(objectShader.uniform("uFlashIntensity"), b.muzzleFlash * 0.9f)
            GLES20.glUniform3f(objectShader.uniform("uFlashColor"), 1.0f, 0.72f, 0.28f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, b.x, b.y, b.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(objectShader.uniform("uModel"), 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(objectShader.uniform("uMVP"), 1, false, mvpMatrix, 0)

            operators.torso(b.team).draw(aPos, aNorm, aCol)
            operators.head(b.team).draw(aPos, aNorm, aCol)
            operators.arms(b.team).draw(aPos, aNorm, aCol)

            // Animated walking legs swinging at hips
            val swing = sin(b.stridePhase) * 26f
            val legMesh = operators.leg(b.team)
            for (side in listOf(-1f, 1f)) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, b.x, b.y, b.z)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.translateM(modelMatrix, 0, side * 0.14f, 0.78f, 0f)
                Matrix.rotateM(modelMatrix, 0, swing * side, 1f, 0f, 0f)
                Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
                Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)
                GLES20.glUniformMatrix4fv(objectShader.uniform("uModel"), 1, false, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(objectShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
                legMesh.draw(aPos, aNorm, aCol)
            }
        }
    }

    private fun drawBomb(mapId: MapId, eyeY: Float) {
        objectShader.use()
        val pulse = if (sin(engine.worldTime * 18f) > 0.2f) 1.0f else 0.1f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, engine.bombX, engine.bombY, engine.bombZ)
        Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)
        GLES20.glUniformMatrix4fv(objectShader.uniform("uModel"), 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(objectShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(objectShader.uniform("uTint"), 1f + pulse * 0.5f, 1f, 1f)
        GLES20.glUniform1f(objectShader.uniform("uFlashIntensity"), pulse)
        GLES20.glUniform3f(objectShader.uniform("uFlashColor"), 1f, 0.1f, 0.1f)
        GLES20.glUniform3f(objectShader.uniform("uCamPos"), engine.px, eyeY, engine.pz)
        GLES20.glUniform3fv(objectShader.uniform("uSunDir"), 1, SkyGeometry.normalizeVec(mapId.sunDir), 0)
        weapons.c4Mesh.draw(objectShader.attr("aPosition"), objectShader.attr("aNormal"), objectShader.attr("aColor"))
    }

    private fun drawEffects(lookX: Float, lookY: Float, lookZ: Float) {
        particleShader.use()
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // Bullet tracers (additive bright beams)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.whiteTex)
        GLES20.glUniform1i(particleShader.uniform("uTexture"), 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES20.glUniformMatrix4fv(particleShader.uniform("uMVP"), 1, false, mvpMatrix, 0)

        val aPos = particleShader.attr("aPosition")
        val aUv = particleShader.attr("aTexCoord")
        GLES20.glLineWidth(3.5f)
        for (t in engine.tracers) {
            val alpha = (t.life / t.maxLife).coerceIn(0f, 1f)
            if (t.isGold) GLES20.glUniform4f(particleShader.uniform("uColor"), 1.0f, 0.88f, 0.42f, alpha)
            else GLES20.glUniform4f(particleShader.uniform("uColor"), 1.0f, 0.72f, 0.32f, alpha * 0.85f)
            tracerVB.position(0)
            tracerVB.put(t.x0); tracerVB.put(t.y0); tracerVB.put(t.z0)
            tracerVB.put(t.x1); tracerVB.put(t.y1); tracerVB.put(t.z1)
            tracerVB.position(0)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, tracerVB)
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glDisableVertexAttribArray(aUv)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
        }

        // Billboard particles (smoke clouds, impact blood/dust sparks)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        bindQuadAttribs(aPos, aUv)
        val billboardYaw = Math.toDegrees(kotlin.math.atan2(-lookX, -lookZ).toDouble()).toFloat()

        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f) * (if (p.isSmoke) 0.72f else 0.92f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (p.isSmoke) textures.smokeTex else textures.flashTex)
            GLES20.glUniform4f(particleShader.uniform("uColor"), p.r, p.g, p.b, alpha)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.rotateM(modelMatrix, 0, billboardYaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, p.size, p.size, 1f)
            Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(particleShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
            quadIB.position(0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, 6, GLES20.GL_UNSIGNED_SHORT, quadIB)
        }

        // Enemy muzzle flash billboards
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.flashTex)
        for (b in engine.bots) {
            if (!b.alive || b.muzzleFlash <= 0.05f) continue
            val fx = b.x + sin(b.yaw) * 0.95f
            val fz = b.z + cos(b.yaw) * 0.95f
            GLES20.glUniform4f(particleShader.uniform("uColor"), 1f, 0.85f, 0.45f, b.muzzleFlash)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, fx, b.y + 1.28f, fz)
            Matrix.rotateM(modelMatrix, 0, billboardYaw, 0f, 1f, 0f)
            val s = 0.55f + b.muzzleFlash * 0.45f
            Matrix.scaleM(modelMatrix, 0, s, s, 1f)
            Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(particleShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
            quadIB.position(0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, 6, GLES20.GL_UNSIGNED_SHORT, quadIB)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawViewmodel(mapId: MapId) {
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        val vmProj = FloatArray(16)
        Matrix.perspectiveM(vmProj, 0, 62f, aspect, 0.04f, 12f)

        val bobX = sin(engine.weaponBobPhase) * 0.014f
        val bobY = kotlin.math.abs(cos(engine.weaponBobPhase)) * 0.016f
        val recoilZ = engine.weaponRecoilKick * 0.068f
        val recoilUp = engine.weaponRecoilKick * 3.8f
        val swapDip = engine.weaponSwapAnim * 0.16f
        val reloadTilt = if (engine.reloading) sin(engine.worldTime * 8f) * 8f + 26f else 0f
        val reloadDrop = if (engine.reloading) 0.09f else 0f

        val adsLerp = if (engine.scopeLevel == 1 && !engine.activeWeapon.isSniper) 1f else 0f
        val baseX = 0.22f * (1f - adsLerp) + bobX * (1f - adsLerp * 0.7f)
        val baseY = -0.20f + 0.06f * adsLerp - bobY - swapDip - reloadDrop
        val baseZ = -0.34f + recoilZ

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, baseX, baseY, baseZ)
        Matrix.rotateM(modelMatrix, 0, recoilUp, 1f, 0f, 0f)
        if (engine.activeWeapon == WeaponId.KNIFE) {
            Matrix.rotateM(modelMatrix, 0, -24f + engine.weaponRecoilKick * 35f, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, -18f, 0f, 0f, 1f)
        } else {
            Matrix.rotateM(modelMatrix, 0, reloadTilt, 0f, 0f, 1f)
        }
        Matrix.multiplyMM(mvpMatrix, 0, vmProj, 0, modelMatrix, 0)

        objectShader.use()
        GLES20.glUniformMatrix4fv(objectShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(objectShader.uniform("uModel"), 1, false, modelMatrix, 0)
        GLES20.glUniform3f(objectShader.uniform("uCamPos"), 0f, 0f, 0f)
        GLES20.glUniform3f(objectShader.uniform("uSunDir"), 0.45f, 0.78f, 0.42f)
        GLES20.glUniform3fv(objectShader.uniform("uSunColor"), 1, mapId.sunColor, 0)
        GLES20.glUniform3fv(objectShader.uniform("uSkyColor"), 1, mapId.skyColor, 0)
        GLES20.glUniform3fv(objectShader.uniform("uGroundColor"), 1, mapId.groundBounce, 0)
        GLES20.glUniform3f(objectShader.uniform("uTint"), 1f, 1f, 1f)
        GLES20.glUniform1f(objectShader.uniform("uSpecStrength"), if (engine.activeWeapon == WeaponId.DEAGLE) 0.85f else 0.48f)
        GLES20.glUniform1f(objectShader.uniform("uShininess"), if (engine.activeWeapon == WeaponId.DEAGLE) 64f else 36f)
        GLES20.glUniform1f(objectShader.uniform("uMetallic"), if (engine.activeWeapon == WeaponId.DEAGLE) 0.75f else 0.42f)
        GLES20.glUniform1f(objectShader.uniform("uRimStrength"), 0.55f)
        GLES20.glUniform1f(objectShader.uniform("uFlashIntensity"), engine.playerMuzzleFlash * 1.1f)
        GLES20.glUniform3f(objectShader.uniform("uFlashColor"), 1.0f, 0.78f, 0.36f)

        weapons.get(engine.activeWeapon).draw(
            objectShader.attr("aPosition"),
            objectShader.attr("aNormal"),
            objectShader.attr("aColor")
        )

        // First-person additive muzzle flash star burst right at barrel tip!
        if (engine.playerMuzzleFlash > 0.08f && engine.activeWeapon != WeaponId.KNIFE) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            GLES20.glDepthMask(false)
            particleShader.use()
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.flashTex)
            GLES20.glUniform1i(particleShader.uniform("uTexture"), 0)
            val s = (if (engine.activeWeapon.isSuppressed) 0.14f else 0.34f) * (0.6f + engine.playerMuzzleFlash * 0.5f)
            GLES20.glUniform4f(particleShader.uniform("uColor"), 1f, 0.88f, 0.45f, engine.playerMuzzleFlash)
            val mz = when (engine.activeWeapon) {
                WeaponId.AWP -> -0.96f
                WeaponId.M4A1S -> -0.74f
                WeaponId.AK47 -> -0.62f
                else -> -0.34f
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, baseX, baseY + 0.01f, baseZ + mz)
            Matrix.rotateM(modelMatrix, 0, engine.worldTime * 360f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, s, s, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vmProj, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(particleShader.uniform("uMVP"), 1, false, mvpMatrix, 0)
            bindQuadAttribs(particleShader.attr("aPosition"), particleShader.attr("aTexCoord"))
            quadIB.position(0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, 6, GLES20.GL_UNSIGNED_SHORT, quadIB)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
    }

    private fun bindQuadAttribs(aPos: Int, aUv: Int) {
        quadVB.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 20, quadVB)
        GLES20.glEnableVertexAttribArray(aPos)
        quadVB.position(3)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 20, quadVB)
        GLES20.glEnableVertexAttribArray(aUv)
    }

    private fun rebuildMapMeshes(map: TacticalMap) {
        mapBatches.clear()
        val builders = BlockMaterial.entries.associateWith { WorldMeshBuilder() }

        for (b in map.blocks + map.propsNoCollide) {
            val uvScale = when (b.material) {
                BlockMaterial.WOOD_CRATE, BlockMaterial.STEEL_CONTAINER, BlockMaterial.DOUBLE_DOOR -> 0f
                else -> 0.22f
            }
            val builder = builders[b.material]!!
            if (uvScale == 0f) builder.addBoxFitUV(b.cx, b.cy, b.cz, b.sx, b.sy, b.sz)
            else builder.addBox(b.cx, b.cy, b.cz, b.sx, b.sy, b.sz, uvScale)
        }
        for ((mat, b) in builders) {
            if (!b.isEmpty()) mapBatches[mat] = b.build()
        }

        floorMesh = WorldMeshBuilder().apply {
            addFloorPlane(0f, 0f, 0f, map.halfSize * 2f + 16f, map.halfSize * 2f + 16f, 0.26f)
        }.build()

        siteAMesh = WorldMeshBuilder().apply {
            addQuad(
                floatArrayOf(map.siteA.x - 3f, 0.03f, map.siteA.z + 3f),
                floatArrayOf(map.siteA.x + 3f, 0.03f, map.siteA.z + 3f),
                floatArrayOf(map.siteA.x + 3f, 0.03f, map.siteA.z - 3f),
                floatArrayOf(map.siteA.x - 3f, 0.03f, map.siteA.z - 3f),
                0f, 1f, 0f, 0f, 0f, 1f, 1f, 1f, 0f, 0f
            )
        }.build()
        // Raise Site A decal slightly if on elevated platform (Chang II)
        if (map.id == MapId.DUST2) {
            siteAMesh = WorldMeshBuilder().apply {
                addQuad(
                    floatArrayOf(map.siteA.x - 3f, 0.93f, map.siteA.z + 3f),
                    floatArrayOf(map.siteA.x + 3f, 0.93f, map.siteA.z + 3f),
                    floatArrayOf(map.siteA.x + 3f, 0.93f, map.siteA.z - 3f),
                    floatArrayOf(map.siteA.x - 3f, 0.93f, map.siteA.z - 3f),
                    0f, 1f, 0f, 0f, 0f, 1f, 1f, 1f, 0f, 0f
                )
            }.build()
        }
        siteBMesh = WorldMeshBuilder().apply {
            addQuad(
                floatArrayOf(map.siteB.x - 3f, 0.03f, map.siteB.z + 3f),
                floatArrayOf(map.siteB.x + 3f, 0.03f, map.siteB.z + 3f),
                floatArrayOf(map.siteB.x + 3f, 0.03f, map.siteB.z - 3f),
                floatArrayOf(map.siteB.x - 3f, 0.03f, map.siteB.z - 3f),
                0f, 1f, 0f, 0f, 0f, 1f, 1f, 1f, 0f, 0f
            )
        }.build()

        val barkB = WorldMeshBuilder()
        val leafB = WorldMeshBuilder()
        for (p in map.palms) {
            barkB.addCylinder(p.x, 0f, p.z, 0.42f, 0.24f, p.height, 8)
            leafB.addPalmFronds(p.x, p.height - 0.1f, p.z, 3.6f, 8)
        }
        palmBarkMesh = if (barkB.isEmpty()) null else barkB.build()
        palmLeafMesh = if (leafB.isEmpty()) null else leafB.build()
    }
}
