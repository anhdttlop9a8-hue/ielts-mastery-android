package com.ieltsmastery.app.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import uniffi.ielts_core.VadAnalysisResult
import uniffi.ielts_core.analyzeSpeakingPcm16
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Low-latency 16kHz 16-bit mono PCM recorder + local AudioTrack playback.
 * Feeds raw PCM16 bytes directly into Rust Core `analyzeSpeakingPcm16` for real VAD fluency analysis.
 */
class SpeakingAudioRecorder {
    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        private const val MAX_RECORDING_BYTES = SAMPLE_RATE_HZ * 2 * 180
    }

    private val recording = AtomicBoolean(false)
    private val playing = AtomicBoolean(false)
    private var recorderThread: Thread? = null
    private var playbackThread: Thread? = null

    @Volatile
    private var capturedPcm: ByteArray = ByteArray(0)

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _liveLevel = MutableStateFlow(0f)
    val liveLevel: StateFlow<Float> = _liveLevel.asStateFlow()

    private val _hasRecording = MutableStateFlow(false)
    val hasRecording: StateFlow<Boolean> = _hasRecording.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(): Result<Unit> = runCatching {
        stopPlayback()
        if (recording.get()) return@runCatching

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2,
        )
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            error("Không khởi tạo được AudioRecord (16kHz PCM).")
        }

        recording.set(true)
        _isRecording.value = true
        _hasRecording.value = false
        _liveLevel.value = 0f

        recorderThread = Thread {
            val out = ByteArrayOutputStream(64 * 1024)
            val chunk = ByteArray(minBuf)
            try {
                audioRecord.startRecording()
                while (recording.get() && out.size() < MAX_RECORDING_BYTES) {
                    val read = audioRecord.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        out.write(chunk, 0, read)
                        _liveLevel.value = computeChunkRms(chunk, read)
                    }
                }
            } finally {
                runCatching { audioRecord.stop() }
                runCatching { audioRecord.release() }
                capturedPcm = out.toByteArray()
                _hasRecording.value = capturedPcm.size >= 640
                _liveLevel.value = 0f
                recording.set(false)
                _isRecording.value = false
            }
        }.apply {
            name = "ielts-pcm-recorder"
            start()
        }
    }

    fun stopRecording() {
        recording.set(false)
        runCatching { recorderThread?.join(1500) }
        recorderThread = null
        _isRecording.value = false
        _liveLevel.value = 0f
    }

    fun playLastRecording() {
        val bytes = capturedPcm
        if (bytes.size < 640 || recording.get()) return
        stopPlayback()

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE_HZ)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        playing.set(true)
        _isPlaying.value = true
        playbackThread = Thread {
            try {
                track.play()
                var offset = 0
                val step = 4096
                while (playing.get() && offset < bytes.size) {
                    val count = minOf(step, bytes.size - offset)
                    val written = track.write(bytes, offset, count)
                    if (written <= 0) break
                    offset += written
                }
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                playing.set(false)
                _isPlaying.value = false
            }
        }.apply {
            name = "ielts-pcm-player"
            start()
        }
    }

    fun stopPlayback() {
        playing.set(false)
        runCatching { playbackThread?.join(800) }
        playbackThread = null
        _isPlaying.value = false
    }

    suspend fun analyzeLastRecording(): VadAnalysisResult = withContext(Dispatchers.Default) {
        analyzeSpeakingPcm16(capturedPcm, SAMPLE_RATE_HZ)
    }

    fun release() {
        stopRecording()
        stopPlayback()
        capturedPcm = ByteArray(0)
    }

    private fun computeChunkRms(buf: ByteArray, length: Int): Float {
        val samples = length / 2
        if (samples == 0) return 0f
        var sumSq = 0.0
        var i = 0
        while (i + 1 < length) {
            val lo = buf[i].toInt() and 0xFF
            val hi = buf[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val norm = sample / 32768.0
            sumSq += norm * norm
            i += 2
        }
        val rms = sqrt(sumSq / samples).toFloat()
        return (rms * 4.5f).coerceIn(0f, 1f)
    }
}
