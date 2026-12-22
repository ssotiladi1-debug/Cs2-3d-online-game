package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.data.WeaponId
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-asset procedural PCM tactical sound synthesizer for CS2-style gunshots,
 * crisp headshot helmet dink, reload clicks, bomb beeps, and round stingers.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(4)
    private val cache = mutableMapOf<String, ShortArray>()

    @Volatile var enabled: Boolean = true
    @Volatile var volume: Float = 0.85f

    init {
        executor.execute {
            preloadSounds()
        }
    }

    private fun preloadSounds() {
        cache["ak47"] = synthGunshot(duration = 0.24f, baseFreq = 128f, noiseDecay = 15f, punch = 0.95f, body = 0.65f)
        cache["m4a1s"] = synthGunshot(duration = 0.14f, baseFreq = 260f, noiseDecay = 32f, punch = 0.50f, body = 0.35f)
        cache["p90"] = synthGunshot(duration = 0.11f, baseFreq = 210f, noiseDecay = 35f, punch = 0.45f, body = 0.32f)
        cache["awp"] = synthAwp()
        cache["deagle"] = synthGunshot(duration = 0.28f, baseFreq = 155f, noiseDecay = 12f, punch = 1.0f, body = 0.72f)
        cache["usps"] = synthGunshot(duration = 0.12f, baseFreq = 300f, noiseDecay = 38f, punch = 0.40f, body = 0.28f)
        cache["knife"] = synthWhoosh()
        cache["headshot"] = synthHeadshotDink()
        cache["hit"] = synthClick(freq = 1200f, duration = 0.045f, decay = 70f)
        cache["reload"] = synthReload()
        cache["step"] = synthStep()
        cache["beep"] = synthClick(freq = 2600f, duration = 0.075f, decay = 22f)
        cache["explosion"] = synthExplosion()
        cache["win"] = synthStinger(true)
        cache["lose"] = synthStinger(false)
        cache["buy"] = synthBuy()
        cache["smoke"] = synthSmoke()
        cache["flash"] = synthFlash()
    }

    fun playWeapon(weaponId: WeaponId, gain: Float = 1.0f) {
        val key = when (weaponId) {
            WeaponId.AK47 -> "ak47"
            WeaponId.M4A1S -> "m4a1s"
            WeaponId.P90 -> "p90"
            WeaponId.AWP -> "awp"
            WeaponId.DEAGLE -> "deagle"
            WeaponId.USPS -> "usps"
            WeaponId.KNIFE -> "knife"
        }
        play(key, gain)
    }

    fun playHit(headshot: Boolean) {
        play(if (headshot) "headshot" else "hit", if (headshot) 1.0f else 0.7f)
    }

    fun playReload() = play("reload", 0.75f)
    fun playStep() = play("step", 0.25f)
    fun playBombBeep(urgent: Boolean = false) = play("beep", if (urgent) 0.9f else 0.55f)
    fun playExplosion() = play("explosion", 1.0f)
    fun playRoundEnd(won: Boolean) = play(if (won) "win" else "lose", 0.8f)
    fun playBuy() = play("buy", 0.6f)
    fun playSmoke() = play("smoke", 0.65f)
    fun playFlash() = play("flash", 0.8f)

    private fun play(key: String, gain: Float) {
        if (!enabled || volume <= 0.01f) return
        val pcm = cache[key] ?: return
        val scaledVol = (volume * gain).coerceIn(0f, 1f)
        executor.execute {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.setVolume(scaledVol)
                track.write(pcm, 0, pcm.size)
                track.play()
                val ms = ((pcm.size.toFloat() / sampleRate) * 1000f).toLong() + 60L
                Thread.sleep(ms)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio track failures on headless/busy audio devices
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun synthGunshot(duration: Float, baseFreq: Float, noiseDecay: Float, punch: Float, body: Float): ShortArray {
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        var prev = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val envNoise = exp(-t * noiseDecay)
            val envPunch = exp(-t * 42f)
            val freq = baseFreq * (1f + 2.2f * exp(-t * 36f))
            val thump = sin(2f * PI.toFloat() * freq * t) * envPunch * punch
            val rawNoise = Random.nextFloat() * 2f - 1f
            prev = prev * 0.45f + rawNoise * 0.55f
            val crack = (rawNoise * 0.65f + prev * 0.35f) * envNoise * body
            val sample = (thump + crack).coerceIn(-1f, 1f)
            out[i] = (sample * 28000f).toInt().toShort()
        }
        return out
    }

    private fun synthAwp(): ShortArray {
        val duration = 0.62f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        var low = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val boomEnv = exp(-t * 7.5f)
            val crackEnv = exp(-t * 28f)
            val freq = 85f * (1f + 3.0f * exp(-t * 20f))
            val sub = sin(2f * PI.toFloat() * freq * t) * exp(-t * 14f)
            val noise = Random.nextFloat() * 2f - 1f
            low = low * 0.82f + noise * 0.18f
            val tail = low * boomEnv * 0.9f
            val snap = noise * crackEnv * 0.75f
            val sample = (sub * 0.95f + tail + snap).coerceIn(-1f, 1f)
            out[i] = (sample * 31000f).toInt().toShort()
        }
        return out
    }

    private fun synthHeadshotDink(): ShortArray {
        val duration = 0.22f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 20f)
            val ring1 = sin(2f * PI.toFloat() * 2150f * t)
            val ring2 = sin(2f * PI.toFloat() * 3420f * t) * 0.6f
            val crunch = (Random.nextFloat() * 2f - 1f) * exp(-t * 60f) * 0.8f
            val s = ((ring1 + ring2) * env * 0.6f + crunch).coerceIn(-1f, 1f)
            out[i] = (s * 30000f).toInt().toShort()
        }
        return out
    }

    private fun synthClick(freq: Float, duration: Float, decay: Float): ShortArray {
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val s = sin(2f * PI.toFloat() * freq * t) * env
            out[i] = (s * 24000f).toInt().toShort()
        }
        return out
    }

    private fun synthReload(): ShortArray {
        val duration = 0.42f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val click1 = if (t < 0.08f) (Random.nextFloat() * 2f - 1f) * exp(-t * 65f) * 0.7f else 0f
            val click2 = if (t in 0.20f..0.32f) {
                val dt = t - 0.20f
                (sin(2f * PI.toFloat() * 780f * dt) * 0.5f + (Random.nextFloat() * 2f - 1f) * 0.5f) * exp(-dt * 45f)
            } else 0f
            out[i] = ((click1 + click2).coerceIn(-1f, 1f) * 24000f).toInt().toShort()
        }
        return out
    }

    private fun synthStep(): ShortArray {
        val duration = 0.08f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        var low = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            low = low * 0.85f + (Random.nextFloat() * 2f - 1f) * 0.15f
            val s = low * exp(-t * 45f) * 1.4f
            out[i] = (s.coerceIn(-1f, 1f) * 18000f).toInt().toShort()
        }
        return out
    }

    private fun synthWhoosh(): ShortArray {
        val duration = 0.18f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        var low = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI.toFloat() * t / duration)
            val noise = Random.nextFloat() * 2f - 1f
            low = low * 0.6f + noise * 0.4f
            out[i] = (low * env * 16000f).toInt().toShort()
        }
        return out
    }

    private fun synthExplosion(): ShortArray {
        val duration = 1.2f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        var low = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 2.8f)
            val n = Random.nextFloat() * 2f - 1f
            low = low * 0.90f + n * 0.10f
            val sub = sin(2f * PI.toFloat() * (52f * exp(-t * 1.4f) + 28f) * t) * exp(-t * 3.5f)
            val s = (low * 1.1f + sub * 0.8f) * env
            out[i] = (s.coerceIn(-1f, 1f) * 32000f).toInt().toShort()
        }
        return out
    }

    private fun synthSmoke(): ShortArray {
        val duration = 0.55f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = (t / 0.08f).coerceAtMost(1f) * exp(-t * 3.8f)
            val s = (Random.nextFloat() * 2f - 1f) * env * 0.7f
            out[i] = (s.coerceIn(-1f, 1f) * 20000f).toInt().toShort()
        }
        return out
    }

    private fun synthFlash(): ShortArray {
        val duration = 0.9f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val pop = (Random.nextFloat() * 2f - 1f) * exp(-t * 35f) * 0.9f
            val ring = sin(2f * PI.toFloat() * 3800f * t) * exp(-t * 2.5f) * 0.35f
            out[i] = ((pop + ring).coerceIn(-1f, 1f) * 28000f).toInt().toShort()
        }
        return out
    }

    private fun synthBuy(): ShortArray {
        val duration = 0.18f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val f = if (t < 0.08f) 880f else 1320f
            val s = sin(2f * PI.toFloat() * f * t) * exp(-(t % 0.09f) * 28f) * 0.6f
            out[i] = (s.coerceIn(-1f, 1f) * 24000f).toInt().toShort()
        }
        return out
    }

    private fun synthStinger(won: Boolean): ShortArray {
        val notes = if (won) floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f) else floatArrayOf(392f, 349.23f, 311.13f, 261.63f)
        val duration = 0.68f
        val count = (duration * sampleRate).toInt()
        val out = ShortArray(count)
        val step = count / notes.size
        for (i in 0 until count) {
            val idx = (i / step).coerceAtMost(notes.lastIndex)
            val localT = (i % step).toFloat() / sampleRate
            val env = exp(-localT * 6f)
            val f = notes[idx]
            val s = (sin(2f * PI.toFloat() * f * localT) + 0.3f * sin(4f * PI.toFloat() * f * localT)) * env * 0.45f
            out[i] = (s.coerceIn(-1f, 1f) * 26000f).toInt().toShort()
        }
        return out
    }
}
