package com.example.audio

import com.example.domain.model.AudioCategory
import com.example.domain.model.AudioPresetId
import com.example.domain.model.AudioSlot
import kotlin.math.*

object ProceduralSynth {
    const val SAMPLE_RATE = 22050

    fun synthesizeSlotPcm(
        slot: AudioSlot,
        preset: AudioPresetId,
        pitchMultiplier: Float = 1.0f,
        speedMultiplier: Float = 1.0f,
        fadeInSec: Float = 0f,
        fadeOutSec: Float = 0f,
        trimStart: Float = 0f,
        trimEnd: Float = 1f
    ): ShortArray {
        val raw = when (slot.category) {
            AudioCategory.MUSIC -> generateMusicLoop(slot, preset)
            AudioCategory.ENVIRONMENT -> generateEnvironmentLoop(slot, preset)
            else -> generateSfx(slot, preset, pitchMultiplier)
        }

        val startIdx = (raw.size * trimStart.coerceIn(0f, 0.9f)).toInt()
        val endIdx = (raw.size * trimEnd.coerceIn(trimStart + 0.05f, 1f)).toInt().coerceAtLeast(startIdx + 1)
        val trimmed = raw.copyOfRange(startIdx, endIdx)

        val resampled = if (abs(speedMultiplier - 1.0f) > 0.03f) {
            resample(trimmed, speedMultiplier.coerceIn(0.5f, 2.0f))
        } else trimmed

        applyFades(resampled, fadeInSec, fadeOutSec)
        return resampled
    }

    fun extractWaveformPeaks(pcm: ShortArray, bars: Int = 48): List<Float> {
        if (pcm.isEmpty()) return List(bars) { 0.1f }
        val step = (pcm.size / bars).coerceAtLeast(1)
        return List(bars) { b ->
            val from = (b * step).coerceAtMost(pcm.lastIndex)
            val to = ((b + 1) * step).coerceAtMost(pcm.size)
            var peak = 0
            for (i in from until to) {
                val v = abs(pcm[i].toInt())
                if (v > peak) peak = v
            }
            (peak / 32767f).coerceIn(0.06f, 1f)
        }
    }

    private fun generateSfx(slot: AudioSlot, preset: AudioPresetId, pitchMul: Float): ShortArray {
        val presetScale = when (preset) {
            AudioPresetId.FUNNY -> 1.32f
            AudioPresetId.CUTE -> 1.45f
            AudioPresetId.HORROR -> 0.58f
            AudioPresetId.CINEMATIC -> 0.85f
            AudioPresetId.FUTURISTIC -> 1.18f
            AudioPresetId.MINIMAL -> 0.95f
            else -> 1.0f
        } * pitchMul

        val durationSec = when (slot) {
            AudioSlot.BIRD_TAP, AudioSlot.BIRD_FLAP, AudioSlot.SECOND_TAP -> 0.14f
            AudioSlot.UI_BUTTON_CLICK, AudioSlot.UI_TOGGLE, AudioSlot.UI_TAB_SWITCH -> 0.07f
            AudioSlot.UI_BUTTON_HOVER -> 0.05f
            AudioSlot.SCORE_INCREASE, AudioSlot.COIN_COLLECTION -> 0.22f
            AudioSlot.PERFECT_PASS, AudioSlot.COMBO, AudioSlot.CHECKPOINT -> 0.34f
            AudioSlot.NEW_HIGH_SCORE, AudioSlot.ACHIEVEMENT_UNLOCK, AudioSlot.VICTORY, AudioSlot.LEVEL_COMPLETE -> 0.65f
            AudioSlot.GAME_OVER, AudioSlot.DEFEAT, AudioSlot.BOSS_ENCOUNTER -> 0.60f
            AudioSlot.COLLISION, AudioSlot.OBSTACLE_TOUCH -> 0.32f
            else -> 0.25f
        }
        val n = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(512)
        val out = ShortArray(n)
        var phase = 0.0
        var seed = slot.ordinal * 997 + 13

        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val progress = i.toFloat() / n
            val env = sin(progress * PI).toFloat().pow(0.45f) * (1f - progress * 0.35f)

            val sample: Float = when (slot) {
                AudioSlot.BIRD_TAP, AudioSlot.BIRD_FLAP, AudioSlot.SECOND_TAP -> {
                    val f = (340f + 420f * progress) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    val wave = if (preset == AudioPresetId.ORIGINAL_ARCADE) sign(sin(phase)) * 0.6 else sin(phase)
                    (wave * 0.45 * env).toFloat()
                }
                AudioSlot.BOOST, AudioSlot.SPECIAL_ABILITY, AudioSlot.SHIELD -> {
                    val f = (280f + 680f * progress * progress) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    val sub = sin(phase * 0.5)
                    ((sin(phase) * 0.5 + sub * 0.3) * 0.55 * env).toFloat()
                }
                AudioSlot.COLLISION, AudioSlot.OBSTACLE_TOUCH, AudioSlot.GAME_OVER, AudioSlot.DEFEAT -> {
                    seed = (seed * 1103515245 + 12345) and 0x7fffffff
                    val noise = ((seed % 2000) / 1000f - 1f)
                    val f = (220f * (1f - progress * 0.72f)) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    ((sin(phase).toFloat() * 0.55f + noise * 0.35f) * env * 0.65f)
                }
                AudioSlot.SCORE_INCREASE, AudioSlot.COIN_COLLECTION -> {
                    val f = (if (progress < 0.45f) 660f else 990f) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    (sin(phase) * 0.48 * env).toFloat()
                }
                AudioSlot.PERFECT_PASS, AudioSlot.COMBO, AudioSlot.BONUS_REWARD, AudioSlot.CHECKPOINT -> {
                    val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
                    val f = notes[(progress * notes.size).toInt().coerceIn(0, 3)] * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    (sin(phase) * 0.52 * env).toFloat()
                }
                AudioSlot.NEW_HIGH_SCORE, AudioSlot.ACHIEVEMENT_UNLOCK, AudioSlot.VICTORY, AudioSlot.LEVEL_COMPLETE, AudioSlot.MISSION_COMPLETE -> {
                    val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f)
                    val f = notes[(progress * notes.size).toInt().coerceIn(0, 4)] * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    ((sin(phase) * 0.6 + sin(phase * 2) * 0.25) * 0.48 * env).toFloat()
                }
                AudioSlot.BOSS_ENCOUNTER -> {
                    val f = (110f + 55f * sin(progress * 12f)) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    (tanh(sin(phase) * 2.2) * 0.6 * env).toFloat()
                }
                AudioSlot.PORTAL_TRANSITION -> {
                    val f = (220f + 980f * sin(progress * PI.toFloat())) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    val sub = sin(phase * 0.5) * 0.35
                    ((sin(phase) * 0.55 + sub) * env).toFloat()
                }
                AudioSlot.UI_ERROR -> {
                    val f = (if (progress < 0.5f) 240f else 180f) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    (sign(sin(phase)) * 0.32 * env).toFloat()
                }
                else -> {
                    val f = (480f + 160f * (1f - progress)) * presetScale
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    (sin(phase) * 0.30 * env).toFloat()
                }
            }
            out[i] = (sample.coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateEnvironmentLoop(slot: AudioSlot, preset: AudioPresetId): ShortArray {
        val durationSec = 2.0f
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        var seed = slot.ordinal * 313 + 7
        var lp = 0f
        var phase = 0.0
        for (i in 0 until n) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val white = (seed % 2000) / 1000f - 1f
            val alpha = when (slot) {
                AudioSlot.ENV_WIND -> 0.03f
                AudioSlot.ENV_RAIN -> 0.14f
                AudioSlot.ENV_WATER -> 0.05f
                AudioSlot.ENV_SPACE -> 0.015f
                else -> 0.04f
            }
            lp += alpha * (white - lp)
            val lfo = 0.65f + 0.35f * sin(2.0 * PI * (i.toFloat() / n) * 2.0).toFloat()
            val droneFreq = if (slot == AudioSlot.ENV_SPACE) 96.0 else 130.0
            phase += 2.0 * PI * droneFreq / SAMPLE_RATE
            val drone = if (slot == AudioSlot.ENV_SPACE || slot == AudioSlot.ENV_AMBIENT) sin(phase).toFloat() * 0.14f else 0f
            val sample = (lp * lfo * 0.55f + drone).coerceIn(-0.85f, 0.85f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateMusicLoop(slot: AudioSlot, preset: AudioPresetId): ShortArray {
        val durationSec = 3.2f
        val n = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(n)
        val scale = when (preset) {
            AudioPresetId.HORROR -> floatArrayOf(130.81f, 138.59f, 164.81f, 196.00f, 207.65f, 261.63f)
            AudioPresetId.CUTE -> floatArrayOf(392.00f, 440.00f, 523.25f, 587.33f, 659.25f, 783.99f)
            AudioPresetId.FUTURISTIC -> floatArrayOf(220.00f, 261.63f, 329.63f, 392.00f, 440.00f, 523.25f)
            else -> floatArrayOf(261.63f, 311.13f, 392.00f, 466.16f, 523.25f, 622.25f)
        }
        val stepCount = 16
        val stepSamples = n / stepCount
        var leadPhase = 0.0
        var bassPhase = 0.0
        for (i in 0 until n) {
            val step = (i / stepSamples).coerceAtMost(stepCount - 1)
            val stepPos = (i % stepSamples).toFloat() / stepSamples
            val stepEnv = (1f - stepPos).pow(1.4f)
            val noteIdx = when (slot) {
                AudioSlot.MUSIC_BOSS -> (step * 3) % scale.size
                AudioSlot.MUSIC_GAME_OVER -> (scale.size - 1 - (step % scale.size))
                else -> intArrayOf(0, 2, 4, 3, 1, 2, 5, 4)[step % 8] % scale.size
            }
            val leadFreq = scale[noteIdx]
            val bassFreq = scale[0] * 0.5f
            leadPhase += 2.0 * PI * leadFreq / SAMPLE_RATE
            bassPhase += 2.0 * PI * bassFreq / SAMPLE_RATE

            val lead = sin(leadPhase).toFloat() * 0.22f * stepEnv
            val bass = sin(bassPhase).toFloat() * 0.16f
            val mix = (lead + bass).coerceIn(-0.85f, 0.85f)
            out[i] = (mix * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun resample(src: ShortArray, speed: Float): ShortArray {
        val outLen = (src.size / speed).toInt().coerceAtLeast(256)
        return ShortArray(outLen) { i ->
            val srcIdx = (i * speed).toInt().coerceIn(0, src.lastIndex)
            src[srcIdx]
        }
    }

    private fun applyFades(pcm: ShortArray, fadeInSec: Float, fadeOutSec: Float) {
        val fadeInSamples = (fadeInSec * SAMPLE_RATE).toInt().coerceIn(0, pcm.size / 2)
        val fadeOutSamples = (fadeOutSec * SAMPLE_RATE).toInt().coerceIn(0, pcm.size / 2)
        for (i in 0 until fadeInSamples) {
            val gain = i.toFloat() / fadeInSamples.coerceAtLeast(1)
            pcm[i] = (pcm[i] * gain).toInt().toShort()
        }
        for (i in 0 until fadeOutSamples) {
            val idx = pcm.lastIndex - i
            val gain = i.toFloat() / fadeOutSamples.coerceAtLeast(1)
            pcm[idx] = (pcm[idx] * gain).toInt().toShort()
        }
    }
}
