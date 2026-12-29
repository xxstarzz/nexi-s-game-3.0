package com.example.audio

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Platform-agnostic PCM16 mono audio output sink.
 */
interface PcmAudioSink {
    fun write(samples: ShortArray): Int
    fun release()
    fun setVolume(volume: Float) {}
    fun play() {}
    fun pause() {}
    fun flush() {}
}

/**
 * Creates streaming music and one-shot SFX sinks for the active platform.
 */
interface PcmAudioSinkFactory {
    fun createMusicSink(sampleRate: Int): PcmAudioSink?
    fun createSfxSink(sampleRate: Int, sampleCount: Int): PcmAudioSink?
}

/**
 * Silent fallback sink used on headless hosts and pure JVM unit tests.
 */
object NoOpPcmAudioSinkFactory : PcmAudioSinkFactory {
    override fun createMusicSink(sampleRate: Int): PcmAudioSink? = null
    override fun createSfxSink(sampleRate: Int, sampleCount: Int): PcmAudioSink? = null
}

/**
 * Pure-Kotlin procedural retro-arcade SFX & multi-track chiptune music engine.
 * Platform audio backends (Android AudioTrack / Desktop SourceDataLine) plug in via [PcmAudioSinkFactory].
 */
class SoundEngine(
    private val sinkFactory: PcmAudioSinkFactory? = null,
) {
    companion object {
        @Volatile
        var defaultSinkFactory: PcmAudioSinkFactory = NoOpPcmAudioSinkFactory
    }

    enum class Sfx {
        BONK,
        MEGABONK,
        SHOOT,
        SHOTGUN,
        FIRE,
        ZAP,
        DASH,
        BOING,
        SHRINE,
        PICKUP,
        HEAL,
        HURT,
        CRATE,
        LEVEL_UP,
        WAVE_CLEAR,
        GAME_OVER,
        BUY,
        CLICK,
    }

    @Volatile var enabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var isPlayingMusic: Boolean = false
    @Volatile var isBossWave: Boolean = false
    @Volatile var isShopMode: Boolean = false
    @Volatile var currentTrackName: String = MusicTracks.battleTracks.first().name
        private set

    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(3) { r ->
        Thread(r, "nexi-sfx-worker").apply { isDaemon = true }
    }
    private val released = AtomicBoolean(false)

    // Music rotation state
    @Volatile private var battleTrackIdx = 0
    @Volatile private var activeTrack: MusicTracks.Track = MusicTracks.battleTracks.first()
    @Volatile private var stepIdx = 0
    @Volatile private var loopsPlayed = 0
    @Volatile private var forceOverrideTrack = false
    private val loopsBeforeRotate = 7 // ~26-30s per song before smoothly rotating

    private val stepCache = ConcurrentHashMap<String, List<ShortArray>>()

    private val lastPlayedMs = HashMap<Sfx, Long>()
    private val minCooldownMs = mapOf(
        Sfx.SHOOT to 75L,
        Sfx.BONK to 70L,
        Sfx.SHOTGUN to 110L,
        Sfx.FIRE to 120L,
        Sfx.ZAP to 90L,
        Sfx.PICKUP to 45L,
        Sfx.HURT to 180L,
        Sfx.CRATE to 100L,
    )

    private val cache: Map<Sfx, ShortArray> by lazy {
        Sfx.entries.associateWith { synthesize(it) }
    }

    private val musicThread = Thread({
        runMusicLoop()
    }, "nexi-music-stream").apply {
        isDaemon = true
        start()
    }

    private fun resolveFactory(): PcmAudioSinkFactory = sinkFactory ?: defaultSinkFactory

    fun onWaveStarted(waveNum: Int) {
        isShopMode = false
        isBossWave = waveNum % 5 == 0
        forceOverrideTrack = false
        loopsPlayed = 0
        stepIdx = 0
        if (isBossWave) {
            activeTrack = MusicTracks.bossTrack
        } else {
            val tracks = MusicTracks.battleTracks
            // Advance to a different track on every new wave
            battleTrackIdx = (battleTrackIdx + 1) % tracks.size
            activeTrack = tracks[battleTrackIdx]
        }
        currentTrackName = activeTrack.name
    }

    fun skipToNextTrack(): String {
        val playlist = MusicTracks.battleTracks + MusicTracks.bossTrack
        val curIdx = playlist.indexOfFirst { it.id == activeTrack.id }
        val nextIdx = (curIdx + 1) % playlist.size
        activeTrack = playlist[nextIdx]
        if (nextIdx < MusicTracks.battleTracks.size) {
            battleTrackIdx = nextIdx
        }
        forceOverrideTrack = true
        stepIdx = 0
        loopsPlayed = 0
        currentTrackName = activeTrack.name
        return currentTrackName
    }

    private fun desiredTrack(): MusicTracks.Track {
        return when {
            isShopMode -> MusicTracks.shopTrack
            forceOverrideTrack -> activeTrack
            isBossWave -> MusicTracks.bossTrack
            else -> activeTrack
        }
    }

    private fun getRenderedSteps(track: MusicTracks.Track): List<ShortArray> {
        return stepCache.getOrPut(track.id) {
            List(32) { step ->
                MusicTracks.renderStep(track, step, sampleRate, noiseSeed = track.id.hashCode())
            }
        }
    }

    private fun runMusicLoop() {
        var sink: PcmAudioSink? = null
        var sinkFactoryUsed: PcmAudioSinkFactory? = null
        var lastPlayingTrackId = ""
        var wasPlaying = false

        try {
            while (!released.get()) {
                val shouldPlay = enabled && musicEnabled && isPlayingMusic
                if (!shouldPlay) {
                    if (wasPlaying) {
                        runCatching {
                            sink?.pause()
                            sink?.flush()
                        }
                        wasPlaying = false
                    }
                    try {
                        Thread.sleep(90L)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                val factory = resolveFactory()
                if (sink == null || sinkFactoryUsed !== factory) {
                    runCatching { sink?.release() }
                    sink = runCatching { factory.createMusicSink(sampleRate) }.getOrNull()
                    sinkFactoryUsed = factory
                    wasPlaying = false
                    if (sink == null) {
                        try {
                            Thread.sleep(250L)
                        } catch (_: InterruptedException) {
                            break
                        }
                        continue
                    }
                }

                val target = desiredTrack()
                if (target.id != lastPlayingTrackId) {
                    lastPlayingTrackId = target.id
                    currentTrackName = target.name
                    stepIdx = 0
                    loopsPlayed = 0
                }

                val vol = if (target.isShop) 0.25f else if (target.isBoss) 0.36f else 0.34f
                runCatching { sink.setVolume(vol) }

                if (!wasPlaying) {
                    runCatching { sink.play() }
                    wasPlaying = true
                }

                val steps = getRenderedSteps(target)
                val pcm = steps[stepIdx % steps.size]
                val written = runCatching { sink.write(pcm) }.getOrDefault(-1)
                if (written < 0) {
                    try {
                        Thread.sleep(100L)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                stepIdx++
                if (stepIdx >= steps.size) {
                    stepIdx = 0
                    loopsPlayed++
                    // Auto-rotate battle music so the player hears fresh tracks throughout long waves
                    if (!isShopMode && !isBossWave && loopsPlayed >= loopsBeforeRotate) {
                        loopsPlayed = 0
                        forceOverrideTrack = false
                        val list = MusicTracks.battleTracks
                        battleTrackIdx = (battleTrackIdx + 1) % list.size
                        activeTrack = list[battleTrackIdx]
                        currentTrackName = activeTrack.name
                    }
                }
            }
        } finally {
            runCatching {
                sink?.release()
            }
        }
    }

    fun play(sfx: Sfx, volume: Float = 0.55f) {
        if (!enabled || released.get()) return
        val now = System.currentTimeMillis()
        val cooldown = minCooldownMs[sfx] ?: 35L
        synchronized(lastPlayedMs) {
            val prev = lastPlayedMs[sfx] ?: 0L
            if (now - prev < cooldown) return
            lastPlayedMs[sfx] = now
        }
        runCatching {
            executor.execute {
                val pcm = cache[sfx] ?: return@execute
                playRaw(pcm, volume)
            }
        }
    }

    private fun playRaw(pcm: ShortArray, volume: Float) {
        val factory = resolveFactory()
        val sink = runCatching { factory.createSfxSink(sampleRate, pcm.size) }.getOrNull() ?: return
        try {
            runCatching {
                sink.setVolume(volume.coerceIn(0f, 1f))
                val written = sink.write(pcm)
                if (written > 0) {
                    sink.play()
                    Thread.sleep((pcm.size * 1000L / sampleRate) + 35L)
                }
            }
        } finally {
            runCatching { sink.release() }
        }
    }

    fun release() {
        released.set(true)
        musicThread.interrupt()
        executor.shutdownNow()
    }

    private fun synthesize(sfx: Sfx): ShortArray {
        val duration = when (sfx) {
            Sfx.BONK -> 0.14f
            Sfx.MEGABONK -> 0.28f
            Sfx.SHOOT -> 0.08f
            Sfx.SHOTGUN -> 0.16f
            Sfx.FIRE -> 0.17f
            Sfx.ZAP -> 0.12f
            Sfx.DASH -> 0.13f
            Sfx.BOING -> 0.24f
            Sfx.SHRINE -> 0.38f
            Sfx.PICKUP -> 0.075f
            Sfx.HEAL -> 0.22f
            Sfx.HURT -> 0.18f
            Sfx.CRATE -> 0.13f
            Sfx.LEVEL_UP -> 0.42f
            Sfx.WAVE_CLEAR -> 0.48f
            Sfx.GAME_OVER -> 0.55f
            Sfx.BUY -> 0.16f
            Sfx.CLICK -> 0.045f
        }
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var seed = 1337
        fun noise(): Double {
            seed = seed * 1103515245 + 12345
            return ((seed ushr 16) and 0x7FFF) / 16383.5 - 1.0
        }

        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val p = i.toFloat() / count
            val sample: Double = when (sfx) {
                Sfx.BONK -> {
                    val freq = 230.0 * exp(-p * 3.0) + 75.0
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase) * 0.75 + noise() * 0.25 * exp(-p * 14.0)) * exp(-p * 6.5)
                }
                Sfx.MEGABONK -> {
                    val freq = 180.0 * exp(-p * 2.4) + 48.0
                    phase += 2.0 * PI * freq / sampleRate
                    val ring = sin(2.0 * PI * 420.0 * t) * exp(-p * 10.0) * 0.3
                    (sin(phase) * 0.72 + noise() * 0.4 * exp(-p * 8.0) + ring) * exp(-p * 4.0)
                }
                Sfx.SHOOT -> {
                    val freq = 640.0 * (1.0 - p * 0.65)
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 7.5) * 0.55
                }
                Sfx.SHOTGUN -> {
                    val freq = 160.0 * (1.0 - p * 0.6)
                    phase += 2.0 * PI * freq / sampleRate
                    (noise() * 0.62 + sin(phase) * 0.45) * exp(-p * 6.5)
                }
                Sfx.FIRE -> {
                    val freq = 260.0 * (1.0 - p * 0.68)
                    phase += 2.0 * PI * freq / sampleRate
                    (noise() * 0.48 + sin(phase) * 0.55) * exp(-p * 5.2)
                }
                Sfx.ZAP -> {
                    val freq = 980.0 - 650.0 * p + sin(t * 280.0) * 140.0
                    phase += 2.0 * PI * freq / sampleRate
                    (if (sin(phase) > 0) 0.55 else -0.55) * exp(-p * 5.0)
                }
                Sfx.DASH -> {
                    val freq = 300.0 + 420.0 * p
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase) * 0.6 + noise() * 0.28) * exp(-p * 4.5)
                }
                Sfx.BOING -> {
                    val freq = 210.0 + 470.0 * p + sin(p * 18.0) * 35.0
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 3.0) * 0.62
                }
                Sfx.SHRINE -> {
                    val freq = when {
                        p < 0.35f -> 440.0
                        p < 0.7f -> 660.0
                        else -> 990.0
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.35) * 0.55
                }
                Sfx.PICKUP -> {
                    val freq = if (p < 0.45f) 660.0 else 990.0
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 5.5) * 0.42
                }
                Sfx.HEAL -> {
                    val freq = when {
                        p < 0.33f -> 523.25
                        p < 0.66f -> 659.25
                        else -> 783.99
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.5) * 0.5
                }
                Sfx.HURT -> {
                    val freq = 165.0 - 95.0 * p
                    phase += 2.0 * PI * freq / sampleRate
                    val saw = (phase / PI) % 2.0 - 1.0
                    (saw * 0.5 + noise() * 0.35) * exp(-p * 4.5)
                }
                Sfx.CRATE -> {
                    (noise() * 0.75 + sin(2.0 * PI * 190.0 * t) * 0.4) * exp(-p * 7.5)
                }
                Sfx.LEVEL_UP -> {
                    val freq = when {
                        p < 0.22f -> 523.25
                        p < 0.44f -> 659.25
                        p < 0.66f -> 783.99
                        else -> 1046.5
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.35) * 0.55
                }
                Sfx.WAVE_CLEAR -> {
                    val freq = when {
                        p < 0.25f -> 440.0
                        p < 0.50f -> 554.37
                        p < 0.75f -> 659.25
                        else -> 880.0
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase) * 0.7 + sin(phase * 1.5) * 0.2) * (1.0 - p * 0.45) * 0.52
                }
                Sfx.GAME_OVER -> {
                    val freq = when {
                        p < 0.28f -> 330.0
                        p < 0.56f -> 261.63
                        else -> 196.0
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * (1.0 - p * 0.65) * 0.55
                }
                Sfx.BUY -> {
                    val freq = if (p < 0.4f) 740.0 else 1108.73
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 4.5) * 0.48
                }
                Sfx.CLICK -> {
                    val freq = 520.0 * (1.0 - p * 0.3)
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * exp(-p * 12.0) * 0.4
                }
            }
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.85).toInt().toShort()
        }
        return out
    }
}
