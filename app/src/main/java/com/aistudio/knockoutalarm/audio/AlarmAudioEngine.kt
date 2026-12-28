package com.aistudio.knockoutalarm.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import com.aistudio.knockoutalarm.model.AlarmSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Multi-sound Android Audio Engine for KnockOut Alarm.
 *
 * Supports:
 * 1. Four distinct synthesized wake-up alarms (Siren, Round Bell Blitz, Air Horn, Digital Pulse).
 * 2. Dynamic ducking (38% volume during active punches/push-ups).
 * 3. Live sound preview for Alarm Editor.
 * 4. Impact SFX, KO bell, and optional 3-minute interval transition chimes.
 * 5. Queued TTS announcer cues with chime fallback.
 */
class AlarmAudioEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private val sampleRate = 22050
    private var isPlaying = false
    private var isDucked = false

    private var sirenJob: Job? = null
    private var previewJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var sirenTrack: AudioTrack? = null

    @Volatile
    private var currentSirenVolume = 1.0f
    private val duckedVolume = 0.38f

    private var lastPunchTimeMs = 0L
    private var unduckRunnable: Runnable? = null

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private val announcerQueue = ConcurrentLinkedQueue<String>()
    private var isAnnouncing = false

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Exception) {
            // Graceful fallback if TTS is unavailable
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setPitch(0.95f)
            tts?.setSpeechRate(1.15f)
            isTtsReady = true
        }
    }

    /**
     * Starts continuous looping alarm audio using the selected [AlarmSound].
     */
    fun startAlarm(soundId: String = AlarmSound.SIREN.id) {
        if (isPlaying) return
        stopPreview()
        isPlaying = true
        currentSirenVolume = 1.0f
        isDucked = false
        val sound = AlarmSound.fromId(soundId)

        sirenJob = scope.launch {
            playAlarmLoop(sound = sound, previewOnly = false)
        }
    }

    /**
     * Plays a short preview of [soundId] (non-looping) for the Alarm Editor sound picker.
     */
    fun previewSound(soundId: String, onFinished: () -> Unit = {}) {
        stopPreview()
        val sound = AlarmSound.fromId(soundId)
        previewJob = scope.launch {
            try {
                val durationSec = 2.0
                val totalSamples = (sampleRate * durationSec).toInt()
                val buffer = ShortArray(totalSamples)
                fillWaveformBuffer(buffer, sound, 0L, 0.55)
                val track = createStaticTrack(buffer.size * 2, AudioAttributes.USAGE_MEDIA)
                track.write(buffer, 0, buffer.size)
                track.play()
                delay((durationSec * 1000).toLong() + 80L)
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            } catch (_: Exception) {
            } finally {
                mainHandler.post(onFinished)
            }
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
    }

    private fun playAlarmLoop(sound: AlarmSound, previewOnly: Boolean) {
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 2)

        val usage = if (previewOnly) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(minBuffer)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }

        sirenTrack = track
        try {
            track.play()
            val pcmBuffer = ShortArray(minBuffer / 2)
            var sampleOffset = 0L

            while (isPlaying) {
                fillWaveformBuffer(
                    buffer = pcmBuffer,
                    sound = sound,
                    startSampleOffset = sampleOffset,
                    gain = currentSirenVolume * 0.78
                )
                sampleOffset += pcmBuffer.size
                val written = track.write(pcmBuffer, 0, pcmBuffer.size)
                if (written < 0) break
            }
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
            if (sirenTrack === track) sirenTrack = null
        }
    }

    private fun fillWaveformBuffer(
        buffer: ShortArray,
        sound: AlarmSound,
        startSampleOffset: Long,
        gain: Double
    ) {
        var phase = 0.0
        for (i in buffer.indices) {
            val globalIdx = startSampleOffset + i
            val tSec = globalIdx.toDouble() / sampleRate
            val rawSample = when (sound) {
                AlarmSound.SIREN -> {
                    val freq = 760.0 + 210.0 * sin(2.0 * PI * 1.5 * tSec)
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase)
                }
                AlarmSound.BELL_BLITZ -> {
                    // Rapid ring bell strike every 0.5 seconds
                    val localT = tSec % 0.5
                    val env = exp(-6.5 * localT)
                    val strike = sin(2.0 * PI * 1380.0 * localT) * 0.55 +
                        sin(2.0 * PI * 2760.0 * localT) * 0.30 +
                        sin(2.0 * PI * 4140.0 * localT) * 0.15
                    strike * env
                }
                AlarmSound.AIR_HORN -> {
                    // Punchy dual horn bursts inside a 1.0s loop
                    val localT = tSec % 1.0
                    val active = (localT in 0.0..0.34) || (localT in 0.44..0.78)
                    if (!active) {
                        0.0
                    } else {
                        val brass = sin(2.0 * PI * 311.0 * tSec) * 0.42 +
                            sin(2.0 * PI * 392.0 * tSec) * 0.35 +
                            sin(2.0 * PI * 622.0 * tSec) * 0.23
                        brass.coerceIn(-1.0, 1.0)
                    }
                }
                AlarmSound.DIGITAL_PULSE -> {
                    // Classic crisp tactical 4-beep cadence inside a 1.0s cycle
                    val localT = tSec % 1.0
                    val beepOn = (localT in 0.0..0.09) ||
                        (localT in 0.14..0.23) ||
                        (localT in 0.28..0.37) ||
                        (localT in 0.42..0.51)
                    if (!beepOn) {
                        0.0
                    } else {
                        val sq = if (sin(2.0 * PI * 1040.0 * tSec) >= 0) 0.72 else -0.72
                        val fundamental = sin(2.0 * PI * 1040.0 * tSec) * 0.4
                        (sq * 0.5 + fundamental * 0.5).coerceIn(-1.0, 1.0)
                    }
                }
            }
            buffer[i] = (rawSample * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Plays impact SFX, ducks alarm volume, and schedules unduck 2s after reps pause.
     */
    fun onPunchLanded() {
        playPunchImpactSFX()
        currentSirenVolume = duckedVolume
        isDucked = true
        lastPunchTimeMs = System.currentTimeMillis()

        unduckRunnable?.let { mainHandler.removeCallbacks(it) }
        val restoreRunnable = Runnable {
            if (System.currentTimeMillis() - lastPunchTimeMs >= 1900L) {
                currentSirenVolume = 1.0f
                isDucked = false
            }
        }
        unduckRunnable = restoreRunnable
        mainHandler.postDelayed(restoreRunnable, 2000L)
    }

    /**
     * Plays a short cue tone when switching phases in the optional 3-minute round.
     */
    fun playRoundTransitionChime(isWorkPhase: Boolean) {
        scope.launch {
            try {
                if (isWorkPhase) {
                    playSingleBellChime(freqFundamental = 1320.0, durationMs = 360)
                } else {
                    playSingleBellChime(freqFundamental = 784.0, durationMs = 280)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun playPunchImpactSFX() {
        scope.launch {
            try {
                val durationMs = 120
                val numSamples = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(numSamples)
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    val freq = 220.0 * (1.0 - t * 0.8)
                    phase += 2.0 * PI * freq / sampleRate
                    val envelope = (1.0 - t) * (1.0 - t)
                    val sample = sin(phase) * envelope * 0.95
                    buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }
                val track = createStaticTrack(buffer.size * 2, AudioAttributes.USAGE_ALARM)
                track.write(buffer, 0, buffer.size)
                track.play()
                delay(durationMs.toLong() + 50L)
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun enqueueAnnouncerCue(text: String) {
        announcerQueue.offer(text)
        processAnnouncerQueue()
    }

    private fun processAnnouncerQueue() {
        if (isAnnouncing) return
        val nextCue = announcerQueue.poll() ?: return

        isAnnouncing = true
        if (isTtsReady && tts != null) {
            tts?.speak(nextCue, TextToSpeech.QUEUE_FLUSH, null, "ANN_${System.currentTimeMillis()}")
            mainHandler.postDelayed({
                isAnnouncing = false
                processAnnouncerQueue()
            }, 1200L)
        } else {
            playChimeTone()
            mainHandler.postDelayed({
                isAnnouncing = false
                processAnnouncerQueue()
            }, 600L)
        }
    }

    private fun playChimeTone() {
        scope.launch {
            try {
                val numSamples = (sampleRate * 200) / 1000
                val buffer = ShortArray(numSamples)
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    phase += 2.0 * PI * 880.0 / sampleRate
                    val sample = sin(phase) * (1.0 - t) * 0.8
                    buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }
                val track = createStaticTrack(buffer.size * 2, AudioAttributes.USAGE_ALARM)
                track.write(buffer, 0, buffer.size)
                track.play()
                delay(250L)
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun playKnockoutBell() {
        stopAlarm()
        scope.launch {
            repeat(3) {
                playSingleBellChime(freqFundamental = 1320.0, durationMs = 500)
                delay(350L)
            }
        }
    }

    private suspend fun playSingleBellChime(freqFundamental: Double, durationMs: Int) {
        try {
            val numSamples = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(numSamples)
            var phase1 = 0.0
            var phase2 = 0.0
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                phase1 += 2.0 * PI * freqFundamental / sampleRate
                phase2 += 2.0 * PI * (freqFundamental * 2.0) / sampleRate
                val envelope = exp(-4.0 * t)
                val sample = (sin(phase1) * 0.7 + sin(phase2) * 0.3) * envelope
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            val track = createStaticTrack(buffer.size * 2, AudioAttributes.USAGE_ALARM)
            track.write(buffer, 0, buffer.size)
            track.play()
            delay(durationMs.toLong())
            track.release()
        } catch (_: Exception) {
        }
    }

    private fun createStaticTrack(bufferBytes: Int, usage: Int): AudioTrack {
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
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
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
    }

    fun stopAlarm() {
        isPlaying = false
        sirenJob?.cancel()
        sirenJob = null
        unduckRunnable?.let { mainHandler.removeCallbacks(it) }
        try {
            sirenTrack?.stop()
            sirenTrack?.release()
        } catch (_: Exception) {
        }
        sirenTrack = null
    }

    fun release() {
        stopPreview()
        stopAlarm()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
