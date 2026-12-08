package com.example.ui.haptics

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

enum class VeeryaSoundCue {
    TAP,
    SELECT,
    SLIDER_STEP,
    SUCCESS,
    MILESTONE,
    COUNTDOWN_TICK,
    REST_COMPLETE,
    WARNING
}

/**
 * Low-latency, zero-permission synthesized modern UI sound engine backed by [SoundPool].
 * Generates crisp 44.1 kHz 16-bit PCM micro-sounds once per app process off the UI thread
 * and automatically respects device Silent / Vibrate ringer modes.
 */
object VeeryaSoundBank {
    private const val SAMPLE_RATE = 44100
    private val initialized = AtomicBoolean(false)
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var soundPool: SoundPool? = null

    private val soundIds = HashMap<VeeryaSoundCue, Int>()
    private val loadedIds = HashSet<Int>()

    fun ensureInitialized(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val appCtx = context.applicationContext
        executor.execute {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val pool = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build()

                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        synchronized(loadedIds) { loadedIds.add(sampleId) }
                    }
                }

                val dir = File(appCtx.cacheDir, "veerya_ui_sfx_v1").apply { mkdirs() }
                val cues = mapOf(
                    VeeryaSoundCue.TAP to synthesizeTap(),
                    VeeryaSoundCue.SELECT to synthesizeSelect(),
                    VeeryaSoundCue.SLIDER_STEP to synthesizeSliderStep(),
                    VeeryaSoundCue.SUCCESS to synthesizeSuccess(),
                    VeeryaSoundCue.MILESTONE to synthesizeMilestone(),
                    VeeryaSoundCue.COUNTDOWN_TICK to synthesizeCountdownTick(),
                    VeeryaSoundCue.REST_COMPLETE to synthesizeRestComplete(),
                    VeeryaSoundCue.WARNING to synthesizeWarning()
                )

                cues.forEach { (cue, pcm) ->
                    val wavFile = File(dir, "${cue.name.lowercase()}.wav")
                    writeWavFile(wavFile, pcm)
                    val id = pool.load(wavFile.absolutePath, 1)
                    synchronized(soundIds) { soundIds[cue] = id }
                }

                soundPool = pool
            } catch (_: Exception) {
                // Allow graceful no-op on environments without audio hardware
                initialized.set(false)
            }
        }
    }

    fun play(
        context: Context?,
        cue: VeeryaSoundCue,
        volume: Float,
        rate: Float = 1.0f,
        bypassRingerCheck: Boolean = false
    ) {
        val ctx = context ?: return
        if (!bypassRingerCheck && !isRingerNormal(ctx)) return
        val pool = soundPool ?: return
        val id = synchronized(soundIds) { soundIds[cue] } ?: return
        val ready = synchronized(loadedIds) { id in loadedIds }
        if (!ready) return
        val safeVol = volume.coerceIn(0.05f, 1.0f)
        val safeRate = rate.coerceIn(0.6f, 1.6f)
        try {
            pool.play(id, safeVol, safeVol, 1, 0, safeRate)
        } catch (_: Exception) {
            // Gracefully ignore playback exceptions
        }
    }

    private fun isRingerNormal(context: Context): Boolean {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager == null || audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
        } catch (_: Exception) {
            true
        }
    }

    // --- Synthesized Crisp Modern UI Acoustic Waveforms (44.1 kHz, 16-bit PCM) ---

    private fun synthesizeTap(): ShortArray {
        val durationSec = 0.022
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 1680.0 - 760.0 * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = min(1.0, t / 0.0012)
            val decay = exp(-t * 240.0)
            val signal = (sin(phase) + 0.25 * sin(phase * 2.0)) * attack * decay * 0.52
            samples[i] = toPcm16(signal)
        }
        return samples
    }

    private fun synthesizeSelect(): ShortArray {
        val durationSec = 0.032
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 760.0 + 480.0 * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = min(1.0, t / 0.0018)
            val decay = exp(-t * 145.0)
            val signal = (sin(phase) + 0.22 * sin(phase * 2.0)) * attack * decay * 0.56
            samples[i] = toPcm16(signal)
        }
        return samples
    }

    private fun synthesizeSliderStep(): ShortArray {
        val durationSec = 0.015
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            phase += 2.0 * PI * 1340.0 / SAMPLE_RATE
            val attack = min(1.0, t / 0.0009)
            val decay = exp(-t * 320.0)
            val signal = sin(phase) * attack * decay * 0.42
            samples[i] = toPcm16(signal)
        }
        return samples
    }

    private fun synthesizeSuccess(): ShortArray {
        val durationSec = 0.26
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            // Note 1: C6 (1046.5 Hz)
            val env1 = min(1.0, t / 0.004) * exp(-t * 18.0)
            mix += (sin(2.0 * PI * 1046.5 * t) + 0.18 * sin(2.0 * PI * 2093.0 * t)) * env1 * 0.42
            // Note 2: G6 (1568.0 Hz) entering cleanly at 62ms
            val t2 = t - 0.062
            if (t2 > 0.0) {
                val env2 = min(1.0, t2 / 0.004) * exp(-t2 * 14.5)
                mix += (sin(2.0 * PI * 1568.0 * t2) + 0.14 * sin(2.0 * PI * 3136.0 * t2)) * env2 * 0.46
            }
            samples[i] = toPcm16(mix)
        }
        return samples
    }

    private fun synthesizeMilestone(): ShortArray {
        val durationSec = 0.39
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        val notes = listOf(
            Triple(0.0, 1046.5, 0.36),    // C6
            Triple(0.065, 1318.5, 0.38),  // E6
            Triple(0.132, 1568.0, 0.44)   // G6
        )
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((start, freq, gain) in notes) {
                val dt = t - start
                if (dt > 0.0) {
                    val env = min(1.0, dt / 0.004) * exp(-dt * 12.5)
                    mix += (sin(2.0 * PI * freq * dt) + 0.16 * sin(2.0 * PI * freq * 2.0 * dt)) * env * gain
                }
            }
            samples[i] = toPcm16(mix)
        }
        return samples
    }

    private fun synthesizeCountdownTick(): ShortArray {
        val durationSec = 0.078
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = min(1.0, t / 0.0025) * exp(-t * 48.0)
            val sig = (sin(2.0 * PI * 880.0 * t) + 0.20 * sin(2.0 * PI * 1760.0 * t)) * env * 0.62
            samples[i] = toPcm16(sig)
        }
        return samples
    }

    private fun synthesizeRestComplete(): ShortArray {
        val durationSec = 0.44
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        val notes = listOf(
            Triple(0.0, 880.0, 0.36),      // A5
            Triple(0.072, 1108.73, 0.38),  // C#6
            Triple(0.144, 1318.51, 0.46)   // E6
        )
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((start, freq, gain) in notes) {
                val dt = t - start
                if (dt > 0.0) {
                    val env = min(1.0, dt / 0.0035) * exp(-dt * 11.0)
                    mix += (sin(2.0 * PI * freq * dt) + 0.22 * sin(2.0 * PI * freq * 2.0 * dt)) * env * gain
                }
            }
            samples[i] = toPcm16(mix)
        }
        return samples
    }

    private fun synthesizeWarning(): ShortArray {
        val durationSec = 0.105
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 265.0 - 80.0 * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = min(1.0, t / 0.004)
            val decay = exp(-t * 36.0)
            val sig = (sin(phase) + 0.18 * sin(phase * 1.5)) * attack * decay * 0.58
            samples[i] = toPcm16(sig)
        }
        return samples
    }

    private fun toPcm16(sample: Double): Short {
        val clamped = sample.coerceIn(-0.98, 0.98)
        return (clamped * Short.MAX_VALUE).toInt().toShort()
    }

    private fun writeWavFile(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteArrayOutputStream(44)
        val bb = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(36 + dataSize)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16) // PCM chunk size
        bb.putShort(1) // PCM format
        bb.putShort(1) // Mono
        bb.putInt(SAMPLE_RATE)
        bb.putInt(SAMPLE_RATE * 2) // Byte rate
        bb.putShort(2) // Block align
        bb.putShort(16) // Bits per sample
        bb.put("data".toByteArray(Charsets.US_ASCII))
        bb.putInt(dataSize)
        header.write(bb.array())

        val dataBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm) dataBuf.putShort(s)

        FileOutputStream(file).use { out ->
            out.write(header.toByteArray())
            out.write(dataBuf.array())
        }
    }
}
