package com.example.audio

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.sin

/**
 * Multi-voice procedural chiptune soundtrack definitions and step synthesizer.
 * Each track contains a 32-step (2-bar at 16th-note resolution) arrangement with
 * lead melody, bassline, chord/arp harmony, and kick/snare/hi-hat percussion.
 */
object MusicTracks {
    enum class Instrument { TRIANGLE, SOFT_SQUARE, BELL, CHORD_PAD }

    data class Track(
        val id: String,
        val name: String,
        val bpm: Int,
        val isBoss: Boolean = false,
        val isShop: Boolean = false,
        val leadInst: Instrument,
        val leadVol: Double,
        val bassVol: Double,
        val arpVol: Double,
        val drumVol: Double,
        // MIDI note numbers (0 = rest) across 32 sixteenth-note steps
        val lead: IntArray,
        val bass: IntArray,
        val arp: IntArray,
        val kick: BooleanArray,
        val snare: BooleanArray,
        val hat: BooleanArray,
    )

    private fun midiToFreq(midi: Int): Double =
        if (midi <= 0) 0.0 else 440.0 * Math.pow(2.0, (midi - 69) / 12.0)

    private fun pat(vararg hits: Int): BooleanArray {
        val out = BooleanArray(32)
        for (i in hits) if (i in 0..31) out[i] = true
        return out
    }

    val battleTracks: List<Track> = listOf(
        // 1. Courtyard Groove — bouncy C-major / A-minor arcade funk (124 BPM)
        Track(
            id = "courtyard",
            name = "Courtyard Groove",
            bpm = 124,
            leadInst = Instrument.TRIANGLE,
            leadVol = 0.24,
            bassVol = 0.24,
            arpVol = 0.11,
            drumVol = 0.18,
            lead = intArrayOf(
                72, 0, 76, 0, 79, 0, 76, 74,  72, 0, 69, 0, 67, 0, 0, 0,
                69, 0, 72, 0, 76, 0, 74, 0,   72, 0, 74, 76, 79, 0, 0, 0,
            ),
            bass = intArrayOf(
                48, 0, 48, 0, 55, 0, 52, 0,   45, 0, 45, 0, 52, 0, 48, 0,
                41, 0, 41, 0, 48, 0, 45, 0,   43, 0, 47, 0, 50, 0, 55, 0,
            ),
            arp = intArrayOf(
                60, 64, 67, 72, 60, 64, 67, 64,   57, 60, 64, 69, 57, 60, 64, 60,
                53, 57, 60, 65, 53, 57, 60, 57,   55, 59, 62, 67, 55, 59, 62, 59,
            ),
            kick = pat(0, 6, 8, 14, 16, 22, 24, 28),
            snare = pat(4, 12, 20, 28),
            hat = pat(0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30),
        ),

        // 2. Neon Pulse — driving D-minor synthwave arcade (134 BPM)
        Track(
            id = "neon",
            name = "Neon Pulse",
            bpm = 134,
            leadInst = Instrument.SOFT_SQUARE,
            leadVol = 0.16,
            bassVol = 0.25,
            arpVol = 0.12,
            drumVol = 0.20,
            lead = intArrayOf(
                74, 0, 74, 77, 81, 0, 79, 0,  77, 0, 76, 0, 74, 0, 72, 0,
                70, 0, 74, 0,  77, 0, 79, 81, 79, 0, 77, 0, 76, 0, 73, 0,
            ),
            bass = intArrayOf(
                38, 50, 38, 50, 38, 50, 38, 50,   41, 53, 41, 53, 41, 53, 41, 53,
                46, 58, 46, 58, 46, 58, 46, 58,   45, 57, 45, 57, 45, 57, 43, 55,
            ),
            arp = intArrayOf(
                62, 65, 69, 65, 62, 65, 69, 65,   65, 69, 72, 69, 65, 69, 72, 69,
                62, 65, 70, 65, 62, 65, 70, 65,   61, 64, 69, 64, 61, 64, 67, 64,
            ),
            kick = pat(0, 4, 8, 12, 16, 20, 24, 28),
            snare = pat(4, 12, 20, 28),
            hat = pat(2, 6, 10, 14, 18, 22, 26, 30, 31),
        ),

        // 3. Mossy Wander — airy G-major / E-minor forest theme (112 BPM)
        Track(
            id = "mossy",
            name = "Mossy Wander",
            bpm = 112,
            leadInst = Instrument.TRIANGLE,
            leadVol = 0.25,
            bassVol = 0.22,
            arpVol = 0.12,
            drumVol = 0.14,
            lead = intArrayOf(
                71, 0, 74, 0, 79, 0, 78, 76,  74, 0, 71, 0, 67, 0, 0, 0,
                64, 0, 67, 0, 71, 0, 74, 0,   72, 0, 71, 69, 67, 0, 66, 0,
            ),
            bass = intArrayOf(
                43, 0, 50, 0, 43, 0, 47, 0,   40, 0, 47, 0, 40, 0, 43, 0,
                48, 0, 55, 0, 48, 0, 52, 0,   50, 0, 57, 0, 50, 0, 54, 0,
            ),
            arp = intArrayOf(
                59, 62, 67, 62, 59, 62, 67, 62,   59, 64, 67, 64, 59, 64, 67, 64,
                60, 64, 67, 64, 60, 64, 67, 64,   57, 62, 66, 62, 57, 62, 66, 62,
            ),
            kick = pat(0, 10, 16, 26),
            snare = pat(8, 24),
            hat = pat(0, 4, 6, 8, 12, 14, 16, 20, 22, 24, 28, 30),
        ),

        // 4. Sandstorm Run — energetic A-Phrygian desert bounce (130 BPM)
        Track(
            id = "sandstorm",
            name = "Sandstorm Run",
            bpm = 130,
            leadInst = Instrument.SOFT_SQUARE,
            leadVol = 0.16,
            bassVol = 0.25,
            arpVol = 0.11,
            drumVol = 0.19,
            lead = intArrayOf(
                69, 70, 73, 0, 74, 0, 73, 70,   69, 0, 65, 0, 69, 0, 0, 0,
                74, 0, 76, 0,  77, 0, 76, 74,   73, 74, 73, 70, 69, 0, 64, 0,
            ),
            bass = intArrayOf(
                45, 0, 45, 0, 46, 0, 45, 0,   45, 0, 41, 0, 45, 0, 52, 0,
                50, 0, 50, 0, 46, 0, 45, 0,   45, 0, 46, 0, 45, 0, 40, 0,
            ),
            arp = intArrayOf(
                57, 61, 64, 61, 58, 62, 65, 62,   57, 61, 64, 61, 53, 57, 60, 57,
                58, 62, 65, 62, 57, 61, 64, 61,   57, 61, 64, 69, 58, 62, 65, 61,
            ),
            kick = pat(0, 3, 8, 12, 16, 19, 24, 28),
            snare = pat(4, 10, 14, 20, 26, 30),
            hat = pat(0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30),
        ),

        // 5. Frost Crystal — sparkling F-major / D-minor bell chimes (120 BPM)
        Track(
            id = "frost",
            name = "Frost Crystal",
            bpm = 120,
            leadInst = Instrument.BELL,
            leadVol = 0.22,
            bassVol = 0.23,
            arpVol = 0.13,
            drumVol = 0.15,
            lead = intArrayOf(
                77, 0, 81, 0, 84, 0, 81, 0,   79, 0, 77, 0, 74, 0, 0, 0,
                74, 0, 77, 0, 81, 0, 82, 0,   81, 0, 79, 0, 76, 0, 77, 0,
            ),
            bass = intArrayOf(
                41, 0, 0, 48, 41, 0, 48, 0,   46, 0, 0, 53, 46, 0, 53, 0,
                38, 0, 0, 45, 38, 0, 45, 0,   48, 0, 0, 55, 48, 0, 52, 0,
            ),
            arp = intArrayOf(
                65, 69, 72, 77, 72, 69, 65, 69,   65, 70, 74, 77, 74, 70, 65, 70,
                62, 65, 69, 74, 69, 65, 62, 65,   60, 64, 67, 72, 67, 64, 60, 64,
            ),
            kick = pat(0, 8, 16, 22, 24),
            snare = pat(4, 12, 20, 28),
            hat = pat(0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30),
        ),
    )

    // 6. Boss Overdrive — fast intense E-minor battle anthem (148 BPM)
    val bossTrack = Track(
        id = "boss",
        name = "Boss Overdrive",
        bpm = 148,
        isBoss = true,
        leadInst = Instrument.SOFT_SQUARE,
        leadVol = 0.17,
        bassVol = 0.27,
        arpVol = 0.12,
        drumVol = 0.22,
        lead = intArrayOf(
            76, 0, 76, 79, 83, 0, 81, 79,   76, 0, 74, 0, 76, 0, 71, 0,
            72, 0, 76, 0,  79, 0, 81, 0,    83, 81, 79, 76, 74, 0, 71, 0,
        ),
        bass = intArrayOf(
            40, 40, 52, 40, 40, 40, 52, 40,   43, 43, 55, 43, 43, 43, 55, 43,
            36, 36, 48, 36, 36, 36, 48, 36,   38, 38, 50, 38, 47, 47, 43, 42,
        ),
        arp = intArrayOf(
            64, 67, 71, 67, 64, 67, 71, 67,   67, 71, 74, 71, 67, 71, 74, 71,
            60, 64, 67, 64, 60, 64, 67, 64,   62, 66, 69, 66, 59, 63, 66, 63,
        ),
        kick = pat(0, 2, 6, 8, 10, 14, 16, 18, 22, 24, 26, 30),
        snare = pat(4, 12, 20, 28, 31),
        hat = pat(0, 1, 2, 4, 6, 8, 10, 12, 14, 16, 17, 18, 20, 22, 24, 26, 28, 30),
    )

    // 7. Cozy Shop Jam — warm F-major lo-fi/arcade shop groove (96 BPM)
    val shopTrack = Track(
        id = "shop",
        name = "Cozy Shop Jam",
        bpm = 96,
        isShop = true,
        leadInst = Instrument.CHORD_PAD,
        leadVol = 0.20,
        bassVol = 0.20,
        arpVol = 0.10,
        drumVol = 0.11,
        lead = intArrayOf(
            72, 0, 0, 74, 76, 0, 0, 0,   69, 0, 72, 0, 67, 0, 0, 0,
            65, 0, 0, 69, 72, 0, 0, 0,   74, 0, 72, 0, 69, 0, 67, 0,
        ),
        bass = intArrayOf(
            41, 0, 0, 0, 48, 0, 45, 0,   43, 0, 0, 0, 50, 0, 47, 0,
            38, 0, 0, 0, 45, 0, 41, 0,   48, 0, 0, 0, 43, 0, 40, 0,
        ),
        arp = intArrayOf(
            65, 0, 69, 0, 72, 0, 76, 0,   62, 0, 67, 0, 71, 0, 74, 0,
            60, 0, 65, 0, 69, 0, 72, 0,   60, 0, 64, 0, 67, 0, 70, 0,
        ),
        kick = pat(0, 10, 16, 26),
        snare = pat(8, 24),
        hat = pat(0, 4, 8, 12, 16, 20, 24, 28),
    )

    private fun triangle(phase: Double): Double =
        (2.0 / PI) * asin(sin(phase))

    // Warm filtered square (fundamental + gentle 3rd harmonic, zero ear-piercing harshness)
    private fun softSquare(phase: Double): Double =
        sin(phase) * 0.72 + sin(phase * 3.0) * 0.24 + sin(phase * 5.0) * 0.06

    /**
     * Synthesizes a single 16th-note step of a [Track] into PCM16 mono samples.
     */
    fun renderStep(track: Track, stepIndex: Int, sampleRate: Int, noiseSeed: Int): ShortArray {
        val idx = ((stepIndex % 32) + 32) % 32
        val stepSec = 60.0 / track.bpm / 4.0
        val count = (sampleRate * stepSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)

        val leadFreq = midiToFreq(track.lead[idx])
        val bassFreq = midiToFreq(track.bass[idx])
        val arpFreq = midiToFreq(track.arp[idx])
        val hasKick = track.kick[idx]
        val hasSnare = track.snare[idx]
        val hasHat = track.hat[idx]

        var lPhase = 0.0
        var bPhase = 0.0
        var aPhase = 0.0
        var kPhase = 0.0
        var seed = noiseSeed + idx * 7919

        fun nextNoise(): Double {
            seed = seed * 1103515245 + 12345
            return ((seed ushr 16) and 0x7FFF) / 16383.5 - 1.0
        }

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            var mix = 0.0

            // Lead voice
            if (leadFreq > 0.0) {
                val vibrato = if (track.leadInst == Instrument.BELL) 0.0 else sin(t * 28.0) * 0.003
                lPhase += 2.0 * PI * (leadFreq * (1.0 + vibrato)) / sampleRate
                val env = (p * 28.0).coerceAtMost(1.0) * exp(-p * when (track.leadInst) {
                    Instrument.BELL -> 3.6
                    Instrument.CHORD_PAD -> 2.0
                    Instrument.SOFT_SQUARE -> 2.6
                    Instrument.TRIANGLE -> 2.3
                })
                val wave = when (track.leadInst) {
                    Instrument.TRIANGLE -> triangle(lPhase)
                    Instrument.SOFT_SQUARE -> softSquare(lPhase)
                    Instrument.BELL -> sin(lPhase) * 0.72 + sin(lPhase * 2.0) * 0.22 + sin(lPhase * 3.0) * 0.08
                    Instrument.CHORD_PAD -> triangle(lPhase) * 0.65 + sin(lPhase * 0.5) * 0.35
                }
                mix += wave * env * track.leadVol
            }

            // Bass voice (punchy low triangle + subtle sine sub)
            if (bassFreq > 0.0) {
                bPhase += 2.0 * PI * bassFreq / sampleRate
                val env = (p * 40.0).coerceAtMost(1.0) * exp(-p * 3.1)
                val wave = triangle(bPhase) * 0.7 + sin(bPhase) * 0.3
                mix += wave * env * track.bassVol
            }

            // Harmony arp voice
            if (arpFreq > 0.0) {
                aPhase += 2.0 * PI * arpFreq / sampleRate
                val env = (p * 36.0).coerceAtMost(1.0) * exp(-p * 4.4)
                mix += sin(aPhase) * env * track.arpVol
            }

            // Kick drum
            if (hasKick) {
                val kFreq = 138.0 * exp(-p * 7.5) + 42.0
                kPhase += 2.0 * PI * kFreq / sampleRate
                mix += sin(kPhase) * exp(-p * 6.0) * track.drumVol * 1.15
            }

            // Snare drum
            if (hasSnare) {
                val body = sin(2.0 * PI * 185.0 * t) * exp(-p * 12.0)
                mix += (nextNoise() * 0.68 + body * 0.32) * exp(-p * 7.5) * track.drumVol * 0.75
            }

            // Crisp hi-hat tick
            if (hasHat) {
                mix += nextNoise() * exp(-p * 18.0) * track.drumVol * 0.32
            }

            // Soft master limiter so voices never clip
            val clamped = kotlin.math.tanh(mix * 1.15)
            out[i] = (clamped * Short.MAX_VALUE * 0.72).toInt().toShort()
        }
        return out
    }
}
