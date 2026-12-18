package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-permission procedural PCM audio synthesizer + haptic feedback manager.
 */
class GameAudioHaptics(context: Context) {
    private val scope = CoroutineScope(Dispatchers.Default)
    private val sampleRate = 22050
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    private var thrusterTrack: AudioTrack? = null
    @Volatile
    private var thrusterPlaying = false

    private val pickupPcm: ShortArray by lazy { synthChime(listOf(660.0, 990.0), 0.14) }
    private val fuelPcm: ShortArray by lazy { synthChime(listOf(523.25, 783.99, 1046.5), 0.18) }
    private val touchdownPcm: ShortArray by lazy { synthChord(listOf(261.63, 329.63, 392.0, 523.25), 0.55) }
    private val crashPcm: ShortArray by lazy { synthExplosion(0.45) }
    private val clickPcm: ShortArray by lazy { synthTone(880.0, 0.045, 0.18f) }
    private val upgradePcm: ShortArray by lazy { synthChime(listOf(440.0, 554.37, 659.25), 0.22) }
    private val scrapePcm: ShortArray by lazy { synthExplosion(0.12, 0.35f) }

    fun setThrusterActive(active: Boolean) {
        if (!soundEnabled || !active) {
            stopThruster()
            return
        }
        if (thrusterPlaying) return
        runCatching {
            val track = thrusterTrack ?: createThrusterTrack().also { thrusterTrack = it }
            track?.play()
            thrusterPlaying = track != null
        }
    }

    fun stopThruster() {
        if (!thrusterPlaying) return
        runCatching {
            thrusterTrack?.pause()
            thrusterTrack?.flush()
            thrusterPlaying = false
        }
    }

    fun release() {
        stopThruster()
        runCatching {
            thrusterTrack?.release()
            thrusterTrack = null
        }
    }

    fun playPickup(isFuel: Boolean) {
        if (soundEnabled) playOneShot(if (isFuel) fuelPcm else pickupPcm)
        vibrateTick(if (isFuel) 25 else 18, 120)
    }

    fun playTouchdown() {
        stopThruster()
        if (soundEnabled) playOneShot(touchdownPcm)
        vibrateTick(65, 190)
    }

    fun playCrash() {
        stopThruster()
        if (soundEnabled) playOneShot(crashPcm)
        vibrateTick(160, 255)
    }

    fun playScrape() {
        if (soundEnabled) playOneShot(scrapePcm)
        vibrateTick(45, 200)
    }

    fun playClick() {
        if (soundEnabled) playOneShot(clickPcm)
        vibrateTick(10, 70)
    }

    fun playUpgrade() {
        if (soundEnabled) playOneShot(upgradePcm)
        vibrateTick(32, 160)
    }

    private fun vibrateTick(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun createThrusterTrack(): AudioTrack? {
        return runCatching {
            val len = sampleRate / 2
            val pcm = ShortArray(len)
            val rnd = Random(42)
            var lp = 0f
            for (i in 0 until len) {
                val white = rnd.nextFloat() * 2f - 1f
                lp = lp * 0.84f + white * 0.16f
                val sub = sin(2.0 * PI * 68.0 * i / sampleRate).toFloat() * 0.25f
                val sample = ((lp * 0.9f + sub) * 0.26f).coerceIn(-1f, 1f)
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.setLoopPoints(0, pcm.size, -1)
            track
        }.getOrNull()
    }

    private fun playOneShot(pcm: ShortArray) {
        scope.launch {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (pcm.size * 1000L / sampleRate) + 40L
                kotlinx.coroutines.delay(sleepMs)
                track.release()
            }
        }
    }

    private fun synthTone(freq: Double, durationSec: Double, volume: Float = 0.25f): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 28.0).toFloat()
            val v = sin(2.0 * PI * freq * t).toFloat() * env * volume
            (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthChime(notes: List<Double>, noteDur: Double): ShortArray {
        val perNote = (sampleRate * noteDur).toInt()
        val out = ShortArray(perNote * notes.size)
        notes.forEachIndexed { idx, freq ->
            for (i in 0 until perNote) {
                val t = i.toDouble() / sampleRate
                val env = (1f - (i.toFloat() / perNote)).let { it * it }
                val sample = sin(2.0 * PI * freq * t).toFloat() * env * 0.24f
                out[idx * perNote + i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun synthChord(notes: List<Double>, durationSec: Double): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.02f)).coerceIn(0f, 1f)
            val decay = exp(-t * 4.2).toFloat()
            var sum = 0f
            notes.forEach { freq ->
                sum += sin(2.0 * PI * freq * t).toFloat()
            }
            val sample = (sum / notes.size) * attack * decay * 0.34f
            (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthExplosion(durationSec: Double, volume: Float = 0.45f): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val rnd = Random(7)
        var lp = 0f
        return ShortArray(len) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 7.0).toFloat()
            val white = rnd.nextFloat() * 2f - 1f
            lp = lp * 0.72f + white * 0.28f
            val rumble = sin(2.0 * PI * (55.0 - t * 40.0).coerceAtLeast(25.0) * t).toFloat() * 0.4f
            val sample = (lp + rumble) * env * volume
            (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
