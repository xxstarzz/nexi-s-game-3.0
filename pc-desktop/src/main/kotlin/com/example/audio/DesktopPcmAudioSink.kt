package com.example.audio

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import kotlin.math.roundToInt

/**
 * Desktop PCM16 mono audio sink backed by javax.sound.sampled.SourceDataLine.
 * Uses software sample scaling so volume works identically across Windows, Linux, and macOS drivers.
 */
class DesktopPcmAudioSink(
    private val sampleRate: Int,
    private val bufferBytes: Int,
    private val drainBeforeRelease: Boolean,
) : PcmAudioSink {
    @Volatile
    private var volume: Float = 0.5f

    @Volatile
    private var closed: Boolean = false

    private val line: SourceDataLine? = openLine()

    private fun openLine(): SourceDataLine? = runCatching {
        val format = AudioFormat(
            sampleRate.toFloat(),
            16,
            1,
            true,
            false,
        )
        val info = DataLine.Info(SourceDataLine::class.java, format)
        if (!AudioSystem.isLineSupported(info)) return null
        (AudioSystem.getLine(info) as SourceDataLine).apply {
            open(format, bufferBytes.coerceAtLeast(2048))
        }
    }.getOrNull()

    override fun setVolume(volume: Float) {
        this.volume = volume.coerceIn(0f, 1f)
    }

    override fun play() {
        if (closed) return
        runCatching {
            val l = line ?: return
            if (!l.isRunning) l.start()
        }
    }

    override fun pause() {
        if (closed) return
        runCatching {
            val l = line ?: return
            if (l.isRunning) l.stop()
        }
    }

    override fun flush() {
        if (closed) return
        runCatching { line?.flush() }
    }

    override fun write(samples: ShortArray): Int {
        if (closed) return -1
        val l = line ?: return -1
        val vol = volume
        val bytes = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val scaled = (samples[i] * vol).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            bytes[i * 2] = (scaled and 0xFF).toByte()
            bytes[i * 2 + 1] = ((scaled shr 8) and 0xFF).toByte()
        }
        return runCatching {
            if (!l.isRunning) l.start()
            val writtenBytes = l.write(bytes, 0, bytes.size)
            if (writtenBytes < 0) -1 else writtenBytes / 2
        }.getOrDefault(-1)
    }

    override fun release() {
        if (closed) return
        closed = true
        runCatching {
            val l = line ?: return
            if (drainBeforeRelease && l.isOpen) {
                l.drain()
            }
            l.stop()
            l.flush()
            l.close()
        }
    }
}

class DesktopPcmAudioSinkFactory : PcmAudioSinkFactory {
    override fun createMusicSink(sampleRate: Int): PcmAudioSink? {
        val sink = DesktopPcmAudioSink(
            sampleRate = sampleRate,
            bufferBytes = 16384,
            drainBeforeRelease = false,
        )
        return sink
    }

    override fun createSfxSink(sampleRate: Int, sampleCount: Int): PcmAudioSink? {
        return DesktopPcmAudioSink(
            sampleRate = sampleRate,
            bufferBytes = (sampleCount * 2).coerceAtLeast(2048),
            drainBeforeRelease = true,
        )
    }
}
