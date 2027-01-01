package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.media.ToneGenerator
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.data.local.MicSettings
import com.example.data.local.NotificationToneOption
import com.example.data.local.VoiceFilterOption
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min
import kotlin.math.sqrt

data class RecordedAudioResult(
    val filePath: String,
    val durationMs: Long
)

class RadioAudioEngine(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var liveAudioRecord: AudioRecord? = null
    private var liveThread: Thread? = null
    private val isLiveCapturing = AtomicBoolean(false)
    @Volatile
    private var liveAmplitudeNormalized: Float = 0.08f
    private var liveStartRealtimeMs: Long = 0L

    private var noiseSuppressor: NoiseSuppressor? = null
    private var automaticGainControl: AutomaticGainControl? = null
    private var acousticEchoCanceler: AcousticEchoCanceler? = null

    private var player: MediaPlayer? = null
    private var currentOutputFile: File? = null
    private var recordStartRealtimeMs: Long = 0L
    private var toneGenerator: ToneGenerator? = null
    private var toqueToneGenerator: ToneGenerator? = null
    private val isToqueRinging = AtomicBoolean(false)
    private var toqueRingThread: Thread? = null
    private var outgoingToneGenerator: ToneGenerator? = null
    private val isOutgoingToqueRinging = AtomicBoolean(false)
    private var outgoingRingThread: Thread? = null

    var activePlayingMessageId: Long? = null
        private set

    /**
     * Starts a live microphone stream using AudioRecord without writing any file to disk.
     * Applies user MicSettings (NoiseSuppressor, AGC, AcousticEchoCanceler, gain & sample rate).
     */
    @SuppressLint("MissingPermission")
    fun startLiveStream(micSettings: MicSettings = MicSettings()): Result<Unit> = runCatching {
        stopPlayback()
        cancelRecording()
        stopLiveStream()

        val sampleRate = if (micSettings.highQualityAudio) 44_100 else 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            .coerceAtLeast(2048)

        val audioSource = if (micSettings.noiseSuppression || micSettings.echoCancellation) {
            MediaRecorder.AudioSource.VOICE_COMMUNICATION
        } else {
            MediaRecorder.AudioSource.MIC
        }

        val ar = AudioRecord(
            audioSource,
            sampleRate,
            channelConfig,
            encoding,
            minBuf * 2
        )
        if (ar.state != AudioRecord.STATE_INITIALIZED) {
            ar.release()
            error("No se pudo inicializar el micrófono en vivo.")
        }

        attachHardwareAudioEffects(ar.audioSessionId, micSettings)

        ar.startRecording()
        liveAudioRecord = ar
        liveStartRealtimeMs = SystemClock.elapsedRealtime()
        isLiveCapturing.set(true)
        liveAmplitudeNormalized = 0.12f

        val gainFactor = (micSettings.gainPercent / 100f).coerceIn(0.5f, 2.0f)
        val buffer = ShortArray(minBuf)
        liveThread = Thread({
            while (isLiveCapturing.get()) {
                val read = runCatching { ar.read(buffer, 0, buffer.size) }.getOrDefault(0)
                if (read > 0) {
                    var sumSquares = 0.0
                    for (i in 0 until read) {
                        val s = buffer[i].toDouble() * gainFactor
                        sumSquares += s * s
                    }
                    val rms = sqrt(sumSquares / read)
                    val scaled = (rms / 6500.0).toFloat()
                    liveAmplitudeNormalized = min(1f, sqrt(scaled.toDouble()).toFloat())
                        .coerceIn(0.08f, 1f)
                }
            }
        }, "FenixTalk-LiveStream").apply {
            isDaemon = true
            start()
        }
    }.onFailure {
        Log.e(TAG, "Failed to start live stream", it)
        stopLiveStream()
    }

    private fun attachHardwareAudioEffects(audioSessionId: Int, settings: MicSettings) {
        releaseAudioEffects()
        if (settings.noiseSuppression && NoiseSuppressor.isAvailable()) {
            noiseSuppressor = runCatching {
                NoiseSuppressor.create(audioSessionId)?.apply { enabled = true }
            }.getOrNull()
        }
        if (settings.autoGainControl && AutomaticGainControl.isAvailable()) {
            automaticGainControl = runCatching {
                AutomaticGainControl.create(audioSessionId)?.apply { enabled = true }
            }.getOrNull()
        }
        if (settings.echoCancellation && AcousticEchoCanceler.isAvailable()) {
            acousticEchoCanceler = runCatching {
                AcousticEchoCanceler.create(audioSessionId)?.apply { enabled = true }
            }.getOrNull()
        }
    }

    private fun releaseAudioEffects() {
        runCatching { noiseSuppressor?.release() }
        noiseSuppressor = null
        runCatching { automaticGainControl?.release() }
        automaticGainControl = null
        runCatching { acousticEchoCanceler?.release() }
        acousticEchoCanceler = null
    }

    fun stopLiveStream(): Long {
        val elapsed = if (liveStartRealtimeMs > 0L) {
            (SystemClock.elapsedRealtime() - liveStartRealtimeMs).coerceAtLeast(0L)
        } else {
            0L
        }
        isLiveCapturing.set(false)
        liveStartRealtimeMs = 0L
        liveAmplitudeNormalized = 0.08f

        val ar = liveAudioRecord
        liveAudioRecord = null
        val thread = liveThread
        liveThread = null

        if (ar != null) {
            runCatching { ar.stop() }
            runCatching { ar.release() }
        }
        releaseAudioEffects()
        runCatching { thread?.join(180L) }
        return elapsed
    }

    /**
     * Starts recording audio to a local .m4a file (used ONLY when "Guardar audios" is enabled).
     * Respects high quality vs standard quality and voice communication audio source.
     */
    fun startRecording(micSettings: MicSettings = MicSettings()): Result<File> = runCatching {
        stopPlayback()
        stopLiveStream()
        releaseRecorder()

        val audioDir = File(context.filesDir, "audio_notes").apply { mkdirs() }
        val outputFile = File(audioDir, "ft_${System.currentTimeMillis()}.m4a")

        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        val audioSource = if (micSettings.noiseSuppression || micSettings.echoCancellation) {
            MediaRecorder.AudioSource.VOICE_COMMUNICATION
        } else {
            MediaRecorder.AudioSource.MIC
        }

        mr.setAudioSource(audioSource)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioEncodingBitRate(if (micSettings.highQualityAudio) 128_000 else 64_000)
        mr.setAudioSamplingRate(if (micSettings.highQualityAudio) 48_000 else 22_050)
        mr.setOutputFile(outputFile.absolutePath)
        mr.prepare()
        mr.start()

        recorder = mr
        currentOutputFile = outputFile
        recordStartRealtimeMs = SystemClock.elapsedRealtime()
        outputFile
    }.onFailure {
        Log.e(TAG, "Failed to start recording", it)
        releaseRecorder()
        currentOutputFile?.delete()
        currentOutputFile = null
    }

    fun stopRecording(): RecordedAudioResult? {
        val file = currentOutputFile
        val elapsed = if (recordStartRealtimeMs > 0L) {
            SystemClock.elapsedRealtime() - recordStartRealtimeMs
        } else {
            0L
        }
        val mr = recorder
        recorder = null
        currentOutputFile = null
        recordStartRealtimeMs = 0L

        if (mr != null) {
            runCatching { mr.stop() }.onFailure {
                Log.w(TAG, "Recorder stop error (likely too short)", it)
                runCatching { file?.delete() }
                runCatching { mr.release() }
                return null
            }
            runCatching { mr.release() }
        }

        return if (file != null && file.exists() && file.length() > 100L && elapsed >= 350L) {
            RecordedAudioResult(filePath = file.absolutePath, durationMs = elapsed)
        } else {
            runCatching { file?.delete() }
            null
        }
    }

    fun cancelRecording() {
        val file = currentOutputFile
        releaseRecorder()
        currentOutputFile = null
        recordStartRealtimeMs = 0L
        runCatching { file?.delete() }
    }

    fun sampleAmplitudeNormalized(): Float {
        if (isLiveCapturing.get()) {
            return liveAmplitudeNormalized
        }
        val raw = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        val scaled = raw.toFloat() / 18_000f
        return min(1f, sqrt(scaled.toDouble()).toFloat()).coerceIn(0.06f, 1f)
    }

    fun getTransmissionElapsedMs(): Long {
        if (liveStartRealtimeMs > 0L) {
            return (SystemClock.elapsedRealtime() - liveStartRealtimeMs).coerceAtLeast(0L)
        }
        if (recordStartRealtimeMs > 0L) {
            return (SystemClock.elapsedRealtime() - recordStartRealtimeMs).coerceAtLeast(0L)
        }
        return 0L
    }

    /**
     * Plays a recorded voice note applying the selected VoiceFilterOption pitch & intensity.
     */
    fun playAudio(
        messageId: Long,
        filePath: String,
        voiceFilter: VoiceFilterOption = VoiceFilterOption.NORMAL,
        filterIntensity: Float = 0.7f,
        onPrepared: (durationMs: Int) -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopPlayback()
        val file = File(filePath)
        if (!file.exists()) {
            onError("El archivo de audio no está disponible.")
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener {
                    if (voiceFilter != VoiceFilterOption.NORMAL && voiceFilter != VoiceFilterOption.STUDIO) {
                        runCatching {
                            val clamped = filterIntensity.coerceIn(0f, 1f)
                            val targetPitch = 1f + (voiceFilter.pitchMultiplier - 1f) * clamped
                            val params = PlaybackParams().apply {
                                pitch = targetPitch.coerceIn(0.55f, 1.65f)
                                speed = 1.0f
                            }
                            it.playbackParams = params
                        }
                    }
                    it.start()
                    onPrepared(it.duration.coerceAtLeast(0))
                }
                setOnCompletionListener {
                    stopPlayback()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onError("No se pudo reproducir el audio.")
                    true
                }
                prepareAsync()
            }
            player = mp
            activePlayingMessageId = messageId
        }.onFailure {
            Log.e(TAG, "Failed to play audio", it)
            stopPlayback()
            onError("No se pudo iniciar la reproducción.")
        }
    }

    fun getPlaybackPositionMs(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)

    fun getPlaybackDurationMs(): Int = runCatching { player?.duration ?: 0 }.getOrDefault(0)

    fun stopPlayback() {
        val mp = player
        player = null
        activePlayingMessageId = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    fun playTxStartBeep(tone: NotificationToneOption = NotificationToneOption.CLASSIC) {
        runCatching {
            val tg = ensureToneGenerator() ?: return
            when (tone) {
                NotificationToneOption.CLASSIC ->
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP, 85)
                NotificationToneOption.DOUBLE_BEEP ->
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 130)
                NotificationToneOption.HIGH_CHIRP ->
                    tg.startTone(ToneGenerator.TONE_SUP_PIP, 95)
                NotificationToneOption.SILENT -> Unit
            }
        }
    }

    fun playRogerBeep(tone: NotificationToneOption = NotificationToneOption.CLASSIC) {
        runCatching {
            val tg = ensureToneGenerator() ?: return
            when (tone) {
                NotificationToneOption.CLASSIC ->
                    tg.startTone(ToneGenerator.TONE_PROP_ACK, 120)
                NotificationToneOption.DOUBLE_BEEP ->
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                NotificationToneOption.HIGH_CHIRP ->
                    tg.startTone(ToneGenerator.TONE_CDMA_PIP, 100)
                NotificationToneOption.SILENT -> Unit
            }
        }
    }

    fun playToneFilePreview(filePath: String, onError: ((String) -> Unit)? = null) {
        stopPlayback()
        val file = File(filePath)
        if (!file.exists()) {
            onError?.invoke("El archivo del tono no se encontró en el dispositivo.")
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopPlayback() }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onError?.invoke("No se pudo reproducir el tono.")
                    true
                }
                prepareAsync()
            }
            player = mp
        }.onFailure {
            stopPlayback()
            onError?.invoke("No se pudo abrir el tono.")
        }
    }

    private fun ensureToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 48)
            }.getOrNull()
        }
        return toneGenerator
    }

    private fun releaseRecorder() {
        val mr = recorder
        recorder = null
        if (mr != null) {
            runCatching { mr.reset() }
            runCatching { mr.release() }
        }
    }

    /**
     * Plays a repeating call-like ringtone + gentle vibration cadence for up to [durationMs] (10s default).
     * Stops immediately on [stopToqueRingtone] or [release].
     */
    fun startToqueRingtone(durationMs: Long = 10_000L) {
        stopToqueRingtone()
        isToqueRinging.set(true)
        val endAt = SystemClock.elapsedRealtime() + durationMs.coerceIn(1_000L, 15_000L)

        toqueRingThread = Thread({
            val tg = runCatching {
                ToneGenerator(AudioManager.STREAM_RING, 82)
            }.getOrElse {
                runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 82) }.getOrNull()
            }
            toqueToneGenerator = tg
            val vibrator = resolveVibrator()

            while (isToqueRinging.get() && SystemClock.elapsedRealtime() < endAt) {
                runCatching { tg?.startTone(ToneGenerator.TONE_SUP_RINGTONE, 650) }
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator?.vibrate(
                            VibrationEffect.createWaveform(longArrayOf(0, 260, 140, 260), -1)
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator?.vibrate(longArrayOf(0, 260, 140, 260), -1)
                    }
                }
                val sleepUntil = (SystemClock.elapsedRealtime() + 1_250L).coerceAtMost(endAt)
                while (isToqueRinging.get() && SystemClock.elapsedRealtime() < sleepUntil) {
                    runCatching { Thread.sleep(80L) }
                }
            }
            runCatching { tg?.stopTone() }
            runCatching { tg?.release() }
            if (toqueToneGenerator === tg) toqueToneGenerator = null
            runCatching { vibrator?.cancel() }
            isToqueRinging.set(false)
        }, "FenixTalk-ToqueRing").apply {
            isDaemon = true
            start()
        }
    }

    fun stopToqueRingtone() {
        isToqueRinging.set(false)
        val thread = toqueRingThread
        toqueRingThread = null
        runCatching { toqueToneGenerator?.stopTone() }
        runCatching { resolveVibrator()?.cancel() }
        runCatching { thread?.join(150L) }
    }

    /**
     * Plays a soft outgoing ringback pulse for up to [durationMs] while waiting for the peer.
     */
    fun startOutgoingToqueTone(durationMs: Long = 10_000L) {
        stopOutgoingToqueTone()
        isOutgoingToqueRinging.set(true)
        val endAt = SystemClock.elapsedRealtime() + durationMs.coerceIn(1_000L, 15_000L)

        outgoingRingThread = Thread({
            val tg = runCatching {
                ToneGenerator(AudioManager.STREAM_VOICE_CALL, 42)
            }.getOrElse {
                runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 38) }.getOrNull()
            }
            outgoingToneGenerator = tg
            while (isOutgoingToqueRinging.get() && SystemClock.elapsedRealtime() < endAt) {
                runCatching { tg?.startTone(ToneGenerator.TONE_SUP_RINGTONE, 420) }
                val sleepUntil = (SystemClock.elapsedRealtime() + 1_600L).coerceAtMost(endAt)
                while (isOutgoingToqueRinging.get() && SystemClock.elapsedRealtime() < sleepUntil) {
                    runCatching { Thread.sleep(80L) }
                }
            }
            runCatching { tg?.stopTone() }
            runCatching { tg?.release() }
            if (outgoingToneGenerator === tg) outgoingToneGenerator = null
            isOutgoingToqueRinging.set(false)
        }, "FenixTalk-OutgoingToque").apply {
            isDaemon = true
            start()
        }
    }

    fun stopOutgoingToqueTone() {
        isOutgoingToqueRinging.set(false)
        val thread = outgoingRingThread
        outgoingRingThread = null
        runCatching { outgoingToneGenerator?.stopTone() }
        runCatching { thread?.join(150L) }
    }

    fun playToqueAcceptedChime() {
        runCatching {
            val tg = ensureToneGenerator()
            tg?.startTone(ToneGenerator.TONE_PROP_ACK, 210)
        }
        runCatching {
            val vibrator = resolveVibrator()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 90, 60, 140), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 90, 60, 140), -1)
            }
        }
    }

    private fun resolveVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun release() {
        stopToqueRingtone()
        stopOutgoingToqueTone()
        stopLiveStream()
        cancelRecording()
        stopPlayback()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private companion object {
        const val TAG = "RadioAudioEngine"
    }
}
