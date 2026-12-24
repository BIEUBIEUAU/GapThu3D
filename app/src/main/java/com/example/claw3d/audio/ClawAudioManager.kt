package com.example.claw3d.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.claw3d.data.Rarity
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure offline procedural arcade audio synthesizer using Android AudioTrack PCM.
 * Provides cheerful looping arcade music, gantry motor hum, claw open/close clacks,
 * cable drop sound, plush bump/chute drop thuds, and rarity-scaled win fanfares.
 */
class ClawAudioManager(private val context: Context) {

    private val sampleRate = 22050
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var musicEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true

    @Volatile private var released = false
    @Volatile private var motorActive = false
    @Volatile private var motorThread: Thread? = null
    @Volatile private var bgmThread: Thread? = null

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun startMusic() {
        if (released || !musicEnabled || bgmThread?.isAlive == true) return
        bgmThread = Thread {
            val melody = doubleArrayOf(
                523.25, 659.25, 783.99, 659.25, 880.00, 783.99, 659.25, 587.33,
                523.25, 587.33, 659.25, 783.99, 1046.50, 783.99, 659.25, 0.0,
                698.46, 880.00, 1046.50, 880.00, 783.99, 659.25, 587.33, 523.25,
                587.33, 783.99, 739.99, 783.99, 659.25, 0.0, 523.25, 0.0,
            )
            val bass = doubleArrayOf(
                261.63, 261.63, 196.00, 196.00, 220.00, 220.00, 196.00, 196.00,
                174.61, 174.61, 261.63, 261.63, 196.00, 196.00, 261.63, 196.00,
            )
            val stepSamples = (sampleRate * 0.21).toInt()
            val track = createStreamTrack(stepSamples * 2) ?: return@Thread
            try {
                track.play()
                var step = 0
                val buf = ShortArray(stepSamples)
                while (!released && musicEnabled) {
                    val mFreq = melody[step % melody.size]
                    val bFreq = bass[(step / 2) % bass.size]
                    val gain = (0.09f * sfxVolume.coerceIn(0.15f, 1f))
                    for (i in 0 until stepSamples) {
                        val t = i.toDouble() / sampleRate
                        val envM = exp(-t * 9.5)
                        val envB = exp(-t * 4.5)
                        val mWave = if (mFreq > 0.0) {
                            (sin(2.0 * PI * mFreq * t) * 0.72 + sin(4.0 * PI * mFreq * t) * 0.22) * envM
                        } else 0.0
                        val bWave = sin(2.0 * PI * bFreq * t) * 0.35 * envB
                        val s = ((mWave + bWave) * gain * 32767.0).toInt().coerceIn(-32767, 32767)
                        buf[i] = s.toShort()
                    }
                    track.write(buf, 0, buf.size)
                    step++
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stopMusic() {
        bgmThread = null
    }

    fun setMotorActive(active: Boolean) {
        if (motorActive == active) return
        motorActive = active
        if (active && !released && sfxVolume > 0.01f && motorThread?.isAlive != true) {
            motorThread = Thread {
                val chunk = sampleRate / 12
                val track = createStreamTrack(chunk * 2) ?: return@Thread
                try {
                    track.play()
                    var phase = 0.0
                    var subPhase = 0.0
                    val buf = ShortArray(chunk)
                    while (motorActive && !released) {
                        val gain = 0.14f * sfxVolume
                        for (i in 0 until chunk) {
                            phase += 2.0 * PI * 142.0 / sampleRate
                            subPhase += 2.0 * PI * 36.0 / sampleRate
                            val buzz = sin(phase) * 0.65 + sin(phase * 2.0) * 0.25 + sin(subPhase) * 0.15
                            buf[i] = (buzz * gain * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
                        }
                        track.write(buf, 0, buf.size)
                    }
                } catch (_: Throwable) {
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }.apply {
                isDaemon = true
                start()
            }
        }
    }

    fun playCoinInsert() {
        playNotes(
            doubleArrayOf(987.77, 1318.51),
            doubleArrayOf(0.08, 0.22),
            0.34f,
            waveBright = true
        )
        vibrateLight(18)
    }

    fun playButtonTap() {
        playNotes(doubleArrayOf(660.0), doubleArrayOf(0.055), 0.18f, waveBright = false)
    }

    fun playClawDrop() {
        playSweep(520.0, 220.0, 0.30, 0.24f)
        vibrateLight(25)
    }

    fun playClawClose() {
        playNotes(doubleArrayOf(340.0, 210.0), doubleArrayOf(0.05, 0.09), 0.36f, waveBright = true)
        vibrateLight(35)
    }

    fun playClawOpen() {
        playNotes(doubleArrayOf(250.0, 420.0), doubleArrayOf(0.05, 0.08), 0.28f, waveBright = false)
    }

    fun playChuteDrop() {
        playNotes(doubleArrayOf(190.0, 125.0, 310.0), doubleArrayOf(0.09, 0.10, 0.12), 0.38f, waveBright = false)
        vibrateLight(45)
    }

    fun playSlip() {
        playSweep(440.0, 175.0, 0.28, 0.28f)
        vibrateLight(25)
    }

    fun playMiss() {
        playNotes(doubleArrayOf(349.23, 311.13, 261.63), doubleArrayOf(0.11, 0.11, 0.24), 0.26f, waveBright = false)
    }

    fun playWin(rarity: Rarity) {
        when (rarity) {
            Rarity.COMMON -> playNotes(
                doubleArrayOf(523.25, 659.25, 783.99, 1046.50),
                doubleArrayOf(0.09, 0.09, 0.09, 0.32),
                0.36f,
                waveBright = true
            )
            Rarity.RARE -> playNotes(
                doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1318.51),
                doubleArrayOf(0.08, 0.08, 0.08, 0.10, 0.36),
                0.40f,
                waveBright = true
            )
            Rarity.SUPER_RARE -> playNotes(
                doubleArrayOf(587.33, 739.99, 880.00, 1174.66, 1479.98, 1760.00),
                doubleArrayOf(0.08, 0.08, 0.08, 0.09, 0.10, 0.42),
                0.42f,
                waveBright = true
            )
            Rarity.LEGENDARY -> playNotes(
                doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98, 2093.00),
                doubleArrayOf(0.08, 0.08, 0.08, 0.08, 0.10, 0.11, 0.55),
                0.46f,
                waveBright = true
            )
        }
        vibrateWin(rarity)
    }

    fun playLevelUp() {
        playNotes(
            doubleArrayOf(440.0, 554.37, 659.25, 880.0, 1108.73, 1318.51),
            doubleArrayOf(0.07, 0.07, 0.07, 0.08, 0.10, 0.40),
            0.40f,
            waveBright = true
        )
    }

    fun playUnlock() {
        playNotes(doubleArrayOf(587.33, 880.0, 1174.66), doubleArrayOf(0.08, 0.08, 0.28), 0.36f, waveBright = true)
        vibrateLight(35)
    }

    private fun playNotes(freqs: DoubleArray, durations: DoubleArray, volume: Float, waveBright: Boolean) {
        if (released || sfxVolume <= 0.01f) return
        Thread {
            val totalSamples = durations.sumOf { (it * sampleRate).toInt() }
            if (totalSamples <= 0) return@Thread
            val samples = ShortArray(totalSamples)
            var cursor = 0
            val gain = (volume * sfxVolume).coerceIn(0f, 0.85f)
            for (n in freqs.indices) {
                val len = (durations[n] * sampleRate).toInt()
                val f = freqs[n]
                for (i in 0 until len) {
                    val idx = cursor + i
                    if (idx >= totalSamples) break
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 6.5) * (1.0 - exp(-t * 240.0))
                    val raw = if (waveBright) {
                        sin(2.0 * PI * f * t) * 0.65 + sin(4.0 * PI * f * t) * 0.25 + sin(6.0 * PI * f * t) * 0.10
                    } else {
                        sin(2.0 * PI * f * t) * 0.85 + sin(4.0 * PI * f * t) * 0.15
                    }
                    samples[idx] = (raw * env * gain * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
                }
                cursor += len
            }
            playStatic(samples)
        }.apply { isDaemon = true; start() }
    }

    private fun playSweep(startFreq: Double, endFreq: Double, durationSec: Double, volume: Float) {
        if (released || sfxVolume <= 0.01f) return
        Thread {
            val len = (durationSec * sampleRate).toInt()
            val samples = ShortArray(len)
            val gain = (volume * sfxVolume).coerceIn(0f, 0.85f)
            var phase = 0.0
            for (i in 0 until len) {
                val p = i.toDouble() / len.coerceAtLeast(1)
                val f = startFreq + (endFreq - startFreq) * p
                phase += 2.0 * PI * f / sampleRate
                val env = (1.0 - p * 0.65) * (1.0 - exp(-p * 30.0))
                samples[i] = (sin(phase) * env * gain * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playStatic(samples)
        }.apply { isDaemon = true; start() }
    }

    private fun playStatic(samples: ShortArray) {
        val bytes = samples.size * 2
        val track = runCatching {
            AudioTrack.Builder()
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bytes.coerceAtLeast(256))
                .build()
        }.getOrNull() ?: return
        try {
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / sampleRate) + 45L
            Thread.sleep(sleepMs)
        } catch (_: Throwable) {
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun createStreamTrack(minSamples: Int): AudioTrack? = runCatching {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(minSamples * 2)
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBuf)
            .build()
    }.getOrNull()

    private fun vibrateLight(ms: Long) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }

    private fun vibrateWin(rarity: Rarity) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        val pattern = when (rarity) {
            Rarity.COMMON -> longArrayOf(0, 50, 50, 70)
            Rarity.RARE -> longArrayOf(0, 60, 40, 80, 40, 100)
            Rarity.SUPER_RARE, Rarity.LEGENDARY -> longArrayOf(0, 70, 40, 90, 40, 130, 50, 160)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, -1)
            }
        }
    }

    fun release() {
        released = true
        motorActive = false
        bgmThread = null
        motorThread = null
    }
}
