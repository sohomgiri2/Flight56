package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import com.example.domain.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

data class AudioVisualCue(
    val label: String,
    val category: AudioCategory,
    val timestampMs: Long = System.currentTimeMillis()
)

class FlightAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentProfile: AudioProfile = AudioProfile.builtInPresets().first()

    private val activePlayers = ConcurrentHashMap<String, MediaPlayer>()
    private val activeTracks = ConcurrentHashMap<String, AudioTrack>()
    private val lastPlayedMs = ConcurrentHashMap<String, Long>()
    private var musicPlayer: MediaPlayer? = null
    private var musicTrack: AudioTrack? = null
    private var envTrack: AudioTrack? = null
    private var duckingJob: Job? = null
    private var isDucked = false

    private val _visualCue = MutableStateFlow<AudioVisualCue?>(null)
    val visualCue: StateFlow<AudioVisualCue?> = _visualCue.asStateFlow()

    private val _currentlyPreviewingSlot = MutableStateFlow<String?>(null)
    val currentlyPreviewingSlot: StateFlow<String?> = _currentlyPreviewingSlot.asStateFlow()

    fun updateProfile(profile: AudioProfile) {
        currentProfile = profile
    }

    fun playSlot(slot: AudioSlot, emitVisualCue: Boolean = true, spatialPanOverride: Float? = null) {
        val rawCfg = currentProfile.slots[slot.id] ?: AudioSlotConfig(slot.id, loop = slot.defaultLoop)
        val cfg = if (spatialPanOverride != null) {
            rawCfg.copy(stereoPan = spatialPanOverride.coerceIn(-1f, 1f))
        } else rawCfg
        if (cfg.muted || currentProfile.masterVolume <= 0.01f) return

        val catVol = currentProfile.categoryVolumes[slot.category.id] ?: 1.0f
        val effectiveVol = (currentProfile.masterVolume * catVol * cfg.volume).coerceIn(0f, 1f)
        if (effectiveVol <= 0.01f) return

        val now = System.currentTimeMillis()
        if (currentProfile.overlapPreventionEnabled && slot.category != AudioCategory.MUSIC) {
            val prev = lastPlayedMs[slot.id] ?: 0L
            val minGap = if (slot == AudioSlot.BIRD_TAP || slot == AudioSlot.BIRD_FLAP) 45L else 70L
            if (now - prev < minGap) return
        }
        lastPlayedMs[slot.id] = now

        if (emitVisualCue && (slot.priority >= 8 || slot.category == AudioCategory.GAMEPLAY)) {
            _visualCue.value = AudioVisualCue(slot.label, slot.category, now)
        }

        if (currentProfile.duckingEnabled && slot.priority >= 9 && slot.category != AudioCategory.MUSIC) {
            triggerDucking()
        }

        val customPath = cfg.customFilePath
        if (customPath != null && File(customPath).exists()) {
            playCustomFile(slot, cfg, effectiveVol)
        } else {
            playProcedural(slot, cfg, effectiveVol)
        }
    }

    fun previewSlot(slot: AudioSlot) {
        stopPreview()
        _currentlyPreviewingSlot.value = slot.id
        playSlot(slot, emitVisualCue = false)
    }

    fun stopPreview() {
        _currentlyPreviewingSlot.value = null
        activePlayers.values.forEach { runCatching { it.stop(); it.release() } }
        activePlayers.clear()
        activeTracks.values.forEach { runCatching { it.stop(); it.release() } }
        activeTracks.clear()
    }

    fun startMusic(slot: AudioSlot) {
        stopMusic()
        val cfg = currentProfile.slots[slot.id] ?: AudioSlotConfig(slot.id, loop = true)
        if (cfg.muted) return
        val catVol = currentProfile.categoryVolumes[AudioCategory.MUSIC.id] ?: 0.7f
        val vol = (currentProfile.masterVolume * catVol * cfg.volume * 0.55f).coerceIn(0f, 1f)
        if (vol <= 0.01f) return

        val customPath = cfg.customFilePath
        if (customPath != null && File(customPath).exists()) {
            scope.launch {
                runCatching {
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(customPath)
                        isLooping = cfg.loop
                        prepare()
                        val startMs = (duration * cfg.trimStartRatio).toInt().coerceAtLeast(0)
                        if (startMs > 0) seekTo(startMs)
                        applyPanAndVolume(this, vol, cfg.stereoPan)
                        applySpeedPitch(this, cfg.speed, cfg.pitch)
                        start()
                    }
                    musicPlayer = mp
                }
            }
        } else {
            scope.launch {
                runCatching {
                    val pcm = ProceduralSynth.synthesizeSlotPcm(
                        slot = slot,
                        preset = currentProfile.basePreset,
                        pitchMultiplier = cfg.pitch,
                        speedMultiplier = cfg.speed,
                        fadeInSec = cfg.fadeInSec,
                        fadeOutSec = cfg.fadeOutSec,
                        trimStart = cfg.trimStartRatio,
                        trimEnd = cfg.trimEndRatio
                    )
                    val track = createStaticTrack(pcm, loop = cfg.loop, vol = vol, pan = cfg.stereoPan)
                    musicTrack = track
                    track?.play()
                }
            }
        }
    }

    fun stopMusic() {
        runCatching { musicPlayer?.stop(); musicPlayer?.release() }
        musicPlayer = null
        runCatching { musicTrack?.stop(); musicTrack?.release() }
        musicTrack = null
    }

    fun startEnvironment(slot: AudioSlot?) {
        stopEnvironment()
        if (slot == null) return
        val cfg = currentProfile.slots[slot.id] ?: AudioSlotConfig(slot.id, loop = true)
        if (cfg.muted) return
        val catVol = currentProfile.categoryVolumes[AudioCategory.ENVIRONMENT.id] ?: 0.6f
        val vol = (currentProfile.masterVolume * catVol * cfg.volume * 0.4f).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        scope.launch {
            runCatching {
                val pcm = ProceduralSynth.synthesizeSlotPcm(slot, currentProfile.basePreset, cfg.pitch, cfg.speed)
                val track = createStaticTrack(pcm, loop = true, vol = vol, pan = cfg.stereoPan)
                envTrack = track
                track?.play()
            }
        }
    }

    fun stopEnvironment() {
        runCatching { envTrack?.stop(); envTrack?.release() }
        envTrack = null
    }

    private fun playCustomFile(slot: AudioSlot, cfg: AudioSlotConfig, vol: Float) {
        scope.launch {
            runCatching {
                activePlayers.remove(slot.id)?.let { runCatching { it.stop(); it.release() } }
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(cfg.customFilePath)
                    isLooping = cfg.loop
                    prepare()
                    val dur = duration.coerceAtLeast(1)
                    val startMs = (dur * cfg.trimStartRatio).toInt().coerceIn(0, dur - 10)
                    val endMs = (dur * cfg.trimEndRatio).toInt().coerceIn(startMs + 50, dur)
                    if (startMs > 0) seekTo(startMs)
                    val randomPitch = if (cfg.randomVariation) 0.94f + Random.nextFloat() * 0.12f else 1.0f
                    applySpeedPitch(this, cfg.speed, cfg.pitch * randomPitch)
                    applyPanAndVolume(this, if (cfg.fadeInSec > 0.05f) 0.05f else vol, cfg.stereoPan)
                    setOnCompletionListener {
                        activePlayers.remove(slot.id)
                        if (_currentlyPreviewingSlot.value == slot.id) _currentlyPreviewingSlot.value = null
                        runCatching { release() }
                    }
                    start()
                    if (!cfg.loop && endMs < dur) {
                        val playWindowMs = ((endMs - startMs) / cfg.speed).toLong().coerceAtLeast(60L)
                        scope.launch {
                            if (cfg.fadeInSec > 0.05f) {
                                val steps = 6
                                val stepMs = ((cfg.fadeInSec * 1000f) / steps).toLong().coerceAtLeast(15L)
                                for (s in 1..steps) {
                                    delay(stepMs)
                                    runCatching { applyPanAndVolume(this@apply, vol * (s / steps.toFloat()), cfg.stereoPan) }
                                }
                            }
                            delay(playWindowMs)
                            if (activePlayers[slot.id] === this@apply) {
                                runCatching { stop(); release() }
                                activePlayers.remove(slot.id)
                                if (_currentlyPreviewingSlot.value == slot.id) _currentlyPreviewingSlot.value = null
                            }
                        }
                    }
                }
                activePlayers[slot.id] = mp
            }.onFailure {
                playProcedural(slot, cfg, vol)
            }
        }
    }

    private fun playProcedural(slot: AudioSlot, cfg: AudioSlotConfig, vol: Float) {
        scope.launch {
            runCatching {
                activeTracks.remove(slot.id)?.let { runCatching { it.stop(); it.release() } }
                val jitter = if (cfg.randomVariation) 0.94f + Random.nextFloat() * 0.12f else 1.0f
                val pcm = ProceduralSynth.synthesizeSlotPcm(
                    slot = slot,
                    preset = currentProfile.basePreset,
                    pitchMultiplier = cfg.pitch * jitter,
                    speedMultiplier = cfg.speed,
                    fadeInSec = cfg.fadeInSec,
                    fadeOutSec = cfg.fadeOutSec,
                    trimStart = cfg.trimStartRatio,
                    trimEnd = cfg.trimEndRatio
                )
                val track = createStaticTrack(pcm, loop = cfg.loop, vol = vol, pan = cfg.stereoPan) ?: return@runCatching
                activeTracks[slot.id] = track
                track.play()
                if (!cfg.loop) {
                    val durMs = ((pcm.size.toFloat() / ProceduralSynth.SAMPLE_RATE) * 1000f).toLong().coerceAtLeast(80L)
                    delay(durMs + 60L)
                    if (activeTracks[slot.id] === track) {
                        activeTracks.remove(slot.id)
                        if (_currentlyPreviewingSlot.value == slot.id) _currentlyPreviewingSlot.value = null
                        runCatching { track.stop(); track.release() }
                    }
                }
            }
        }
    }

    private fun createStaticTrack(pcm: ShortArray, loop: Boolean, vol: Float, pan: Float): AudioTrack? {
        if (pcm.isEmpty()) return null
        val byteLen = pcm.size * 2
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
                    .setSampleRate(ProceduralSynth.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(byteLen.coerceAtLeast(1024))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        if (loop) {
            track.setLoopPoints(0, pcm.size, -1)
        }
        val left = (vol * (1f - pan.coerceAtLeast(0f))).coerceIn(0f, 1f)
        val right = (vol * (1f + pan.coerceAtMost(0f))).coerceIn(0f, 1f)
        track.setStereoVolume(left, right)
        return track
    }

    private fun applyPanAndVolume(mp: MediaPlayer, vol: Float, pan: Float) {
        val left = (vol * (1f - pan.coerceAtLeast(0f))).coerceIn(0f, 1f)
        val right = (vol * (1f + pan.coerceAtMost(0f))).coerceIn(0f, 1f)
        mp.setVolume(left, right)
    }

    private fun applySpeedPitch(mp: MediaPlayer, speed: Float, pitch: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = PlaybackParams()
                    .setSpeed(speed.coerceIn(0.5f, 2.0f))
                    .setPitch(pitch.coerceIn(0.5f, 2.0f))
                mp.playbackParams = params
            }
        }
    }

    private fun triggerDucking() {
        duckingJob?.cancel()
        isDucked = true
        runCatching { musicPlayer?.setVolume(0.18f, 0.18f) }
        runCatching { musicTrack?.setStereoVolume(0.18f, 0.18f) }
        duckingJob = scope.launch {
            delay(650L)
            isDucked = false
            val catVol = currentProfile.categoryVolumes[AudioCategory.MUSIC.id] ?: 0.7f
            val vol = (currentProfile.masterVolume * catVol * 0.55f).coerceIn(0f, 1f)
            runCatching { musicPlayer?.setVolume(vol, vol) }
            runCatching { musicTrack?.setStereoVolume(vol, vol) }
        }
    }

    fun release() {
        stopPreview()
        stopMusic()
        stopEnvironment()
        scope.cancel()
    }
}
