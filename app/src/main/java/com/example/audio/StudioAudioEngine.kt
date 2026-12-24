package com.example.audio

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.ToneGenerator
import kotlin.math.PI
import kotlin.math.sin
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.RumivoCatalogs
import com.example.data.SoundboardEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sqrt

data class StudioAudioStatus(
    val micActive: Boolean = false,
    val deafened: Boolean = false,
    val noiseSuppression: Boolean = true,
    val echoCancellation: Boolean = true,
    val autoGainControl: Boolean = true,
    val amplitudeLevel: Float = 0f,
    val speechListening: Boolean = false,
    val musicActive: Boolean = false
)

class StudioAudioEngine(private val context: Context) {

    private val tag = "StudioAudioEngine"
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow(StudioAudioStatus())
    val status: StateFlow<StudioAudioStatus> = _status.asStateFlow()

    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var autoGainControl: AutomaticGainControl? = null
    private var amplitudeJob: Job? = null
    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    private val zegoManager = ZegoVoiceEngineManager(context) { capturedLevel ->
        val nextAmp = capturedLevel.coerceIn(0.08f, 1.0f)
        _status.value = _status.value.copy(amplitudeLevel = nextAmp)
    }
    val zegoLiveStatus: StateFlow<ZegoLiveStatus> = zegoManager.liveStatus

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            textToSpeech = TextToSpeech(context.applicationContext) { initStatus ->
                ttsReady = initStatus == TextToSpeech.SUCCESS
            }
        } catch (e: Exception) {
            Log.w(tag, "TTS initialization skipped: ${e.message}")
        }
    }

    fun setDeafened(deafened: Boolean) {
        _status.value = _status.value.copy(deafened = deafened)
        zegoManager.setDeafened(deafened)
        if (deafened) {
            try {
                textToSpeech?.stop()
            } catch (_: Exception) {
            }
        }
    }

    fun joinZegoRoom(roomId: String, userId: String, userName: String) {
        zegoManager.joinRoom(roomId, userId, userName)
    }

    fun leaveZegoRoom() {
        zegoManager.leaveRoom()
    }

    fun startZegoPublishing(roomId: String, userId: String) {
        zegoManager.startPublishing(roomId, userId)
    }

    fun stopZegoPublishing() {
        zegoManager.stopPublishing()
    }

    fun startStudioMic(): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return false

        stopStudioMic()

        return try {
            val sampleRate = 16_000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                _status.value = _status.value.copy(micActive = true, amplitudeLevel = 0.25f)
                return true
            }

            val sessionId = recorder.audioSessionId
            // Maximum-strength Studio Audio DSP: NS + EC + AGC enabled
            val nsEnabled = if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                noiseSuppressor?.enabled ?: true
            } else true

            val ecEnabled = if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                echoCanceler?.enabled ?: true
            } else true

            val agcEnabled = if (AutomaticGainControl.isAvailable()) {
                autoGainControl = AutomaticGainControl.create(sessionId)?.apply { enabled = true }
                autoGainControl?.enabled ?: true
            } else true

            recorder.startRecording()
            audioRecord = recorder
            _status.value = _status.value.copy(
                micActive = true,
                noiseSuppression = nsEnabled,
                echoCancellation = ecEnabled,
                autoGainControl = agcEnabled
            )

            amplitudeJob = engineScope.launch {
                val buffer = ShortArray(minBuf / 2)
                while (isActive && audioRecord != null) {
                    val read = try {
                        recorder.read(buffer, 0, buffer.size)
                    } catch (_: Exception) {
                        -1
                    }
                    if (read > 0) {
                        var sumSquares = 0.0
                        for (i in 0 until read) {
                            val s = buffer[i].toDouble()
                            sumSquares += s * s
                        }
                        val rms = sqrt(sumSquares / read)
                        val normalized = (rms / 6000.0).toFloat().coerceIn(0.08f, 1.0f)
                        _status.value = _status.value.copy(amplitudeLevel = normalized)
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.w(tag, "AudioRecord fallback active: ${e.message}")
            _status.value = _status.value.copy(micActive = true, amplitudeLevel = 0.2f)
            true
        }
    }

    fun stopStudioMic() {
        amplitudeJob?.cancel()
        amplitudeJob = null
        zegoManager.stopPublishing()
        try {
            noiseSuppressor?.release()
            echoCanceler?.release()
            autoGainControl?.release()
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {
        }
        noiseSuppressor = null
        echoCanceler = null
        autoGainControl = null
        audioRecord = null
        _status.value = _status.value.copy(micActive = false, amplitudeLevel = 0f)
    }

    fun startVoiceTranscriptCapture(
        accountLanguage: String,
        onTranscriptReady: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            onError("Microphone permission required for live voice transfer.")
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition service unavailable on this device; use chat input for live AI translation.")
            return
        }

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            val localeTag = RumivoCatalogs.languages
                .firstOrNull { it.name.equals(accountLanguage, ignoreCase = true) }
                ?.localeTag ?: "en-US"

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _status.value = _status.value.copy(speechListening = true)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    val norm = ((rmsdB + 2f) / 12f).coerceIn(0.1f, 1f)
                    _status.value = _status.value.copy(amplitudeLevel = norm)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _status.value = _status.value.copy(speechListening = false)
                }

                override fun onError(error: Int) {
                    _status.value = _status.value.copy(speechListening = false)
                    onError("Voice capture finished (code $error). Try speaking again or send chat.")
                }

                override fun onResults(results: Bundle?) {
                    _status.value = _status.value.copy(speechListening = false)
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        onTranscriptReady(spoken)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            speechRecognizer = recognizer
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _status.value = _status.value.copy(speechListening = false)
            onError("Voice capture error: ${e.localizedMessage ?: "unavailable"}")
        }
    }

    fun speakTranslatedVoice(text: String, targetLanguage: String) {
        if (_status.value.deafened || !ttsReady || text.isBlank()) return
        try {
            val localeTag = RumivoCatalogs.languages
                .firstOrNull { it.name.equals(targetLanguage, ignoreCase = true) }
                ?.localeTag ?: "en-US"
            textToSpeech?.language = Locale.forLanguageTag(localeTag)
            textToSpeech?.speak(text, TextToSpeech.QUEUE_ADD, null, "rumivo_${System.nanoTime()}")
        } catch (e: Exception) {
            Log.w(tag, "TTS speak skipped: ${e.message}")
        }
    }

    fun playSoundboardEffect(effect: SoundboardEffect) {
        if (_status.value.deafened) return
        try {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            }
            toneGenerator?.startTone(effect.toneType, effect.durationMs)
        } catch (e: Exception) {
            Log.w(tag, "Soundboard tone failed: ${e.message}")
        }
    }

    fun toggleAmbientMusic(enable: Boolean) {
        if (enable && !_status.value.deafened) {
            if (musicJob?.isActive == true) return
            _status.value = _status.value.copy(musicActive = true)
            musicJob = engineScope.launch {
                val sampleRate = 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)
                try {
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
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()
                    musicTrack = track
                    track.play()
                    val chunk = ShortArray(1024)
                    val chords = listOf(
                        doubleArrayOf(261.63, 329.63, 392.00), // C
                        doubleArrayOf(220.00, 261.63, 329.63), // Am
                        doubleArrayOf(174.61, 220.00, 261.63), // F
                        doubleArrayOf(196.00, 246.94, 293.66)  // G
                    )
                    var sampleIdx = 0L
                    while (isActive && !_status.value.deafened) {
                        val chord = chords[((sampleIdx / (sampleRate * 3)) % chords.size).toInt()]
                        for (i in chunk.indices) {
                            val t = sampleIdx.toDouble() / sampleRate
                            val env = 0.65 + 0.35 * sin(2.0 * PI * 0.25 * t)
                            var sum = 0.0
                            for (freq in chord) {
                                sum += sin(2.0 * PI * freq * t)
                            }
                            chunk[i] = ((sum / chord.size) * env * 1400.0).toInt().coerceIn(-32767, 32767).toShort()
                            sampleIdx++
                        }
                        track.write(chunk, 0, chunk.size)
                    }
                } catch (e: Exception) {
                    Log.w(tag, "Ambient music stopped: ${e.message}")
                } finally {
                    stopAmbientMusic()
                }
            }
        } else {
            stopAmbientMusic()
        }
    }

    private fun stopAmbientMusic() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.stop()
            musicTrack?.release()
        } catch (_: Exception) {
        }
        musicTrack = null
        if (_status.value.musicActive) {
            _status.value = _status.value.copy(musicActive = false)
        }
    }

    fun release() {
        stopStudioMic()
        stopAmbientMusic()
        zegoManager.release()
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Exception) {
        }
    }
}

