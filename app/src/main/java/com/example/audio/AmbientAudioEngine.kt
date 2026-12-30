package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class AmbientMixerState(
    val volumes: Map<String, Float> = emptyMap(),
    val isMasterPaused: Boolean = false,
    val masterVolume: Float = 0.85f,
    val sleepRemainingSeconds: Int? = null
) {
    val activeSoundsCount: Int
        get() = volumes.count { it.value > 0.01f }

    val isActivelyPlaying: Boolean
        get() = !isMasterPaused && activeSoundsCount > 0
}

class AmbientAudioEngine(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(AmbientMixerState())
    val state: StateFlow<AmbientMixerState> = _state.asStateFlow()

    private val channels: Map<String, SoundChannel> = AmbientSoundCatalog.allSounds.associate { item ->
        item.id to SoundChannel(item)
    }

    @Volatile
    private var playbackJob: Job? = null

    @Volatile
    private var sleepTimerJob: Job? = null

    fun restoreSavedVolumes(saved: Map<String, Float>) {
        if (saved.isEmpty()) return
        _state.update { current ->
            if (current.volumes.isNotEmpty()) current else current.copy(volumes = saved, isMasterPaused = true)
        }
    }

    fun applyPreset(presetVolumes: Map<String, Float>) {
        _state.update { current ->
            current.copy(volumes = presetVolumes, isMasterPaused = false)
        }
        syncPlaybackLoop()
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepRemainingSeconds = null) }
            return
        }
        val totalSeconds = minutes * 60
        _state.update { it.copy(sleepRemainingSeconds = totalSeconds) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (isActive && remaining > 0) {
                kotlinx.coroutines.delay(1000L)
                remaining--
                _state.update { it.copy(sleepRemainingSeconds = remaining) }
            }
            if (isActive) {
                _state.update { it.copy(isMasterPaused = true, sleepRemainingSeconds = null) }
                syncPlaybackLoop()
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _state.update { it.copy(sleepRemainingSeconds = null) }
    }

    fun setSoundVolume(soundId: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.update { current ->
            val updated = current.volumes.toMutableMap()
            if (clamped <= 0.01f) {
                updated.remove(soundId)
            } else {
                updated[soundId] = clamped
            }
            val shouldUnpause = if (clamped > 0.01f && current.volumes.isEmpty()) false else current.isMasterPaused
            current.copy(volumes = updated, isMasterPaused = shouldUnpause)
        }
        syncPlaybackLoop()
    }

    fun toggleSound(soundId: String) {
        val currentVol = _state.value.volumes[soundId] ?: 0f
        if (currentVol > 0.01f) {
            setSoundVolume(soundId, 0f)
        } else {
            setSoundVolume(soundId, 0.55f)
        }
    }

    fun toggleMasterPause() {
        _state.update { it.copy(isMasterPaused = !it.isMasterPaused) }
        syncPlaybackLoop()
    }

    fun setMasterVolume(volume: Float) {
        _state.update { it.copy(masterVolume = volume.coerceIn(0f, 1f)) }
    }

    fun stopAll() {
        cancelSleepTimer()
        _state.update { it.copy(volumes = emptyMap(), isMasterPaused = false) }
        syncPlaybackLoop()
    }

    private fun syncPlaybackLoop() {
        val shouldPlay = _state.value.isActivelyPlaying
        if (shouldPlay) {
            startForegroundServiceSafe()
            if (playbackJob?.isActive != true) {
                startAudioLoop()
            }
        } else {
            playbackJob?.cancel()
            playbackJob = null
            stopForegroundServiceSafe()
        }
    }

    private fun startForegroundServiceSafe() {
        runCatching {
            val intent = Intent(appContext, AmbientPlaybackService::class.java).apply {
                action = AmbientPlaybackService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        }
    }

    private fun stopForegroundServiceSafe() {
        runCatching {
            val intent = Intent(appContext, AmbientPlaybackService::class.java).apply {
                action = AmbientPlaybackService.ACTION_STOP
            }
            appContext.startService(intent)
        }
    }

    private fun startAudioLoop() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)
            val chunkSamples = (minBuffer / 2).coerceIn(1024, 4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(minBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val pcmBuffer = ShortArray(chunkSamples)
            runCatching { track.play() }

            try {
                while (isActive && _state.value.isActivelyPlaying) {
                    val snapshot = _state.value
                    val activeChannels = snapshot.volumes.entries.mapNotNull { (id, targetVol) ->
                        val channel = channels[id]
                        if (channel != null && targetVol > 0.005f) channel to targetVol else null
                    }
                    if (activeChannels.isEmpty()) break

                    val master = snapshot.masterVolume
                    for (i in 0 until chunkSamples) {
                        var mixed = 0.0
                        for (cIdx in activeChannels.indices) {
                            val (channel, targetVol) = activeChannels[cIdx]
                            mixed += channel.nextSample(sampleRate, targetVol)
                        }
                        // Soft analog limiting to prevent clipping when layering many sounds
                        val limited = tanh(mixed * master * 0.65)
                        pcmBuffer[i] = (limited * 32760.0).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(pcmBuffer, 0, chunkSamples)
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
            }
        }
    }

    private class SoundChannel(private val item: AmbientSoundItem) {
        private val rng = Random(item.id.hashCode())
        private var smoothedVol = 0.0
        private var pinkB0 = 0.0
        private var pinkB1 = 0.0
        private var pinkB2 = 0.0
        private var brown = 0.0
        private var lp1 = 0.0
        private var lp2 = 0.0
        private var lp3 = 0.0
        private var phase1 = rng.nextDouble() * 2.0 * PI
        private var phase2 = rng.nextDouble() * 2.0 * PI
        private var phase3 = rng.nextDouble() * 2.0 * PI
        private var eventEnv = 0.0
        private var eventFreq = 220.0
        private var eventPhase = 0.0
        private var secondaryEnv = 0.0
        private var sampleTick = 0L

        fun nextSample(sampleRate: Int, targetVolume: Float): Double {
            smoothedVol += (targetVolume - smoothedVol) * 0.0025
            sampleTick++
            val t = sampleTick.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0

            // Pink noise (Paul Kellet 3-stage approximation)
            pinkB0 = 0.99765 * pinkB0 + white * 0.0990460
            pinkB1 = 0.96300 * pinkB1 + white * 0.2965164
            pinkB2 = 0.57000 * pinkB2 + white * 1.0526913
            val pink = (pinkB0 + pinkB1 + pinkB2 + white * 0.1848) * 0.22

            // Brown noise
            brown = (brown + white * 0.045) * 0.995
            val brownNorm = brown.coerceIn(-1.0, 1.0)

            val raw: Double = when (item.synthesisType) {
                SynthesisType.SOFT_RAIN -> {
                    lp1 += (pink - lp1) * 0.24
                    val drop = if (rng.nextDouble() < 0.003) (rng.nextDouble() * 0.55) else 0.0
                    lp2 = lp2 * 0.92 + drop
                    lp1 * 0.85 + lp2 * 0.35
                }
                SynthesisType.HEAVY_THUNDERSTORM -> {
                    lp1 += (pink - lp1) * 0.34
                    if (rng.nextDouble() < 0.000045) {
                        eventEnv = 1.0
                    }
                    eventEnv *= 0.99992
                    lp2 += (brownNorm - lp2) * 0.03
                    val rumble = lp2 * eventEnv * 2.6
                    lp1 * 0.85 + rumble
                }
                SynthesisType.TIN_ROOF_RAIN -> {
                    lp1 += (white * 0.45 - lp1) * 0.38
                    if (rng.nextDouble() < 0.012) eventEnv = 0.75 + rng.nextDouble() * 0.25
                    eventEnv *= 0.94
                    val tap = sin(sampleTick * 0.42) * eventEnv * 0.35
                    lp1 * 0.65 + tap
                }
                SynthesisType.WINDOW_RAIN -> {
                    lp1 += (pink - lp1) * 0.12
                    if (rng.nextDouble() < 0.004) eventEnv = 0.6
                    eventEnv *= 0.96
                    lp1 * 0.9 + white * eventEnv * 0.18
                }
                SynthesisType.ROLLING_THUNDER -> {
                    if (rng.nextDouble() < 0.00007) eventEnv = 1.0
                    eventEnv *= 0.99991
                    lp1 += (brownNorm - lp1) * 0.025
                    val swell = 0.25 + 0.75 * eventEnv
                    lp1 * swell * 2.2
                }
                SynthesisType.OCEAN_SHORE -> {
                    val wave = 0.5 - 0.5 * sin(2.0 * PI * 0.105 * t + 0.3 * sin(2.0 * PI * 0.023 * t))
                    val shapedWave = wave * wave * 0.82 + 0.18
                    lp1 += (pink - lp1) * (0.06 + 0.24 * shapedWave)
                    lp1 * shapedWave * 1.15
                }
                SynthesisType.DEEP_SEA_SWELL -> {
                    val swell = 0.5 + 0.5 * sin(2.0 * PI * 0.065 * t)
                    lp1 += (brownNorm - lp1) * (0.04 + 0.12 * swell)
                    lp1 * (0.4 + 0.6 * swell) * 1.4
                }
                SynthesisType.BABBLING_BROOK -> {
                    val mod = 0.6 + 0.4 * sin(2.0 * PI * 0.9 * t + sin(2.0 * PI * 0.27 * t))
                    lp1 += (pink - lp1) * 0.35
                    lp2 += (lp1 - lp2) * 0.18
                    val sparkle = (lp1 - lp2) * 1.7 * mod
                    lp2 * 0.5 + sparkle
                }
                SynthesisType.WATERFALL -> {
                    lp1 += (pink - lp1) * 0.32
                    lp2 += (brownNorm - lp2) * 0.08
                    lp1 * 0.65 + lp2 * 0.75
                }
                SynthesisType.SNOWY_WIND -> {
                    val gust = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.09 * t + 0.9 * sin(2.0 * PI * 0.031 * t)))
                    val cutoff = 0.04 + 0.14 * gust
                    lp1 += (pink - lp1) * cutoff
                    val whistle = sin(2.0 * PI * (310.0 + 95.0 * gust) * t) * 0.05 * gust
                    lp1 * (0.6 + 0.8 * gust) + whistle
                }
                SynthesisType.PINE_BREEZE -> {
                    val breeze = 0.45 + 0.55 * sin(2.0 * PI * 0.13 * t)
                    lp1 += (pink - lp1) * (0.10 + 0.14 * breeze)
                    lp1 * (0.55 + 0.55 * breeze)
                }
                SynthesisType.AUTUMN_LEAVES -> {
                    val burst = 0.4 + 0.6 * (0.5 + 0.5 * sin(2.0 * PI * 0.24 * t))
                    lp1 += (white * 0.4 - lp1) * 0.45
                    val high = white * 0.35 - lp1 * 0.5
                    high * burst * 0.75 + pink * 0.25
                }
                SynthesisType.FIREPLACE_CRACKLE -> {
                    lp1 += (brownNorm - lp1) * 0.06
                    if (rng.nextDouble() < 0.0028) {
                        eventEnv = 0.65 + rng.nextDouble() * 0.35
                    }
                    eventEnv *= 0.91
                    if (rng.nextDouble() < 0.00045) {
                        secondaryEnv = 0.9
                    }
                    secondaryEnv *= 0.965
                    val pop = white * eventEnv * 0.9 + (white * 0.5) * secondaryEnv * 0.6
                    lp1 * 0.9 + pop
                }
                SynthesisType.CAMPFIRE_EMBERS -> {
                    lp1 += (brownNorm - lp1) * 0.09
                    if (rng.nextDouble() < 0.0018) eventEnv = 0.8
                    eventEnv *= 0.92
                    lp1 * 0.75 + pink * 0.2 + white * eventEnv * 0.7
                }
                SynthesisType.NIGHT_CRICKETS -> {
                    val burstGate = if ((t % 0.95) < 0.36 && ((t * 14.0).toInt() % 2 == 0)) 1.0 else 0.08
                    val tone = sin(2.0 * PI * 4150.0 * t) * 0.14 * burstGate
                    lp1 += (brownNorm - lp1) * 0.04
                    lp1 * 0.35 + tone
                }
                SynthesisType.DISTANT_OWLS -> {
                    val cycle = t % 6.5
                    val hoot = when {
                        cycle in 0.4..0.85 -> sin(2.0 * PI * 370.0 * t) * sin(PI * (cycle - 0.4) / 0.45) * 0.22
                        cycle in 1.1..1.85 -> sin(2.0 * PI * 345.0 * t) * sin(PI * (cycle - 1.1) / 0.75) * 0.24
                        else -> 0.0
                    }
                    lp1 += (pink - lp1) * 0.06
                    lp1 * 0.45 + hoot
                }
                SynthesisType.DAWN_BIRDS -> {
                    if (rng.nextDouble() < 0.00022) {
                        eventEnv = 1.0
                        eventFreq = 2200.0 + rng.nextDouble() * 1400.0
                    }
                    eventEnv *= 0.9985
                    val warble = eventFreq + sin(2.0 * PI * 18.0 * t) * 260.0
                    eventPhase += 2.0 * PI * warble / sampleRate
                    val chirp = sin(eventPhase) * eventEnv * 0.22
                    lp1 += (pink - lp1) * 0.08
                    lp1 * 0.3 + chirp
                }
                SynthesisType.SUMMER_CICADAS -> {
                    val shimmer = 0.55 + 0.45 * sin(2.0 * PI * 2.8 * t)
                    val buzz = (sin(2.0 * PI * 4400.0 * t) * 0.08 + sin(2.0 * PI * 5100.0 * t) * 0.06) * shimmer
                    lp1 += (pink - lp1) * 0.1
                    lp1 * 0.35 + buzz
                }
                SynthesisType.QUIET_LIBRARY -> {
                    lp1 += (brownNorm - lp1) * 0.05
                    if (rng.nextDouble() < 0.00009) eventEnv = 0.35
                    eventEnv *= 0.997
                    lp1 * 0.65 + pink * eventEnv * 0.3
                }
                SynthesisType.PAGE_TURNS -> {
                    if (rng.nextDouble() < 0.00018) eventEnv = 0.9
                    eventEnv *= 0.9988
                    lp1 += (white * 0.35 - lp1) * 0.28
                    lp2 += (brownNorm - lp2) * 0.04
                    val rustle = (white * 0.35 - lp1 * 0.4) * eventEnv
                    lp2 * 0.35 + rustle * 0.75
                }
                SynthesisType.COFFEE_SHOP -> {
                    val murmur = 0.6 + 0.4 * sin(2.0 * PI * 0.42 * t + sin(2.0 * PI * 0.19 * t))
                    lp1 += (pink - lp1) * 0.16
                    lp2 += (brownNorm - lp2) * 0.07
                    val clink = if (rng.nextDouble() < 0.00012) {
                        eventEnv = 0.7; 0.0
                    } else 0.0
                    eventEnv *= 0.996
                    val ceramic = sin(2.0 * PI * 2450.0 * t) * eventEnv * 0.12 + clink
                    lp1 * 0.55 * murmur + lp2 * 0.5 + ceramic
                }
                SynthesisType.TRAIN_JOURNEY -> {
                    // Classic ba-dum ... ba-dum track rhythm
                    val beatCycle = t % 1.15
                    val clack = if (beatCycle < 0.06 || (beatCycle in 0.18..0.24)) 0.85 else 0.0
                    lp2 = lp2 * 0.95 + clack * 0.15
                    lp1 += (brownNorm - lp1) * 0.08
                    lp1 * 0.8 + pink * 0.22 + lp2 * white * 0.35
                }
                SynthesisType.VINYL_CRACKLE -> {
                    lp1 += (brownNorm - lp1) * 0.05
                    if (rng.nextDouble() < 0.0022) eventEnv = 0.8
                    eventEnv *= 0.88
                    lp1 * 0.35 + white * eventEnv * 0.42 + pink * 0.12
                }
                SynthesisType.CLOCK_TICK -> {
                    val step = (sampleTick % (sampleRate / 1)).toInt()
                    val isTick = step < 180
                    val isTock = (sampleTick % (sampleRate * 2)).toInt() in sampleRate..(sampleRate + 180)
                    val env = if (isTick || isTock) exp(-(step % sampleRate) / 45.0) else 0.0
                    val tone = sin(2.0 * PI * (if (isTock) 880.0 else 1040.0) * t) * env * 0.45
                    lp1 += (brownNorm - lp1) * 0.04
                    lp1 * 0.25 + tone
                }
                SynthesisType.CAT_PURR -> {
                    val breath = 0.55 + 0.45 * sin(2.0 * PI * 0.48 * t)
                    val rumble = (sin(2.0 * PI * 27.0 * t) * 0.42 + sin(2.0 * PI * 54.0 * t) * 0.28) * breath
                    lp1 += (brownNorm - lp1) * 0.06
                    rumble + lp1 * 0.25 * breath
                }
                SynthesisType.SINGING_BOWL -> {
                    if (rng.nextDouble() < 0.00004 || sampleTick == 1L) eventEnv = 1.0
                    eventEnv *= 0.999955
                    val f1 = sin(2.0 * PI * 216.0 * t) * 0.35
                    val f2 = sin(2.0 * PI * 432.5 * t) * 0.18
                    val f3 = sin(2.0 * PI * 649.0 * t) * 0.10
                    (f1 + f2 + f3) * (0.25 + 0.75 * eventEnv)
                }
                SynthesisType.WIND_CHIMES -> {
                    if (rng.nextDouble() < 0.00018) {
                        val pentatonic = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5)
                        eventFreq = pentatonic[rng.nextInt(pentatonic.size)]
                        eventEnv = 0.85
                    }
                    eventEnv *= 0.99975
                    eventPhase += 2.0 * PI * eventFreq / sampleRate
                    val chime = sin(eventPhase) * eventEnv * 0.24
                    lp1 += (pink - lp1) * 0.07
                    lp1 * 0.28 + chime
                }
                SynthesisType.BROWN_NOISE -> {
                    lp1 += (brownNorm - lp1) * 0.15
                    lp1 * 1.4
                }
                SynthesisType.PINK_NOISE -> {
                    lp1 += (pink - lp1) * 0.42
                    lp1 * 1.15
                }
                SynthesisType.HARBOR_FOGHORN -> {
                    val cycle = t % 11.0
                    val hornEnv = if (cycle in 1.0..3.6) {
                        sin(PI * (cycle - 1.0) / 2.6)
                    } else 0.0
                    val horn = (sin(2.0 * PI * 98.0 * t) * 0.26 + sin(2.0 * PI * 147.0 * t) * 0.14) * hornEnv
                    val wave = 0.5 + 0.5 * sin(2.0 * PI * 0.12 * t)
                    lp1 += (pink - lp1) * (0.07 + 0.12 * wave)
                    lp1 * 0.65 + horn
                }
            }

            return raw * smoothedVol
        }
    }
}
