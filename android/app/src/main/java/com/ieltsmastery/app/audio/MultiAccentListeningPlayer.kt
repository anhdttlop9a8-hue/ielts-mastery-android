package com.ieltsmastery.app.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import uniffi.ielts_core.ListeningSegmentRecord
import java.util.Locale

/**
 * Dual-mode Listening Engine:
 * 1. Uses AndroidX Media3 ExoPlayer whenever an Opus/MP3/WAV audio asset URL/file is provided.
 * 2. Seamlessly synthesizes offline Multi-Accent voices (UK/US/AU/CA) via Android TTS
 *    when practicing text-bundled offline packs, with exact sentence-level sync and speed control.
 */
class MultiAccentListeningPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var exoPlayer: ExoPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var segments: List<ListeningSegmentRecord> = emptyList()
    private var loopSingleSegment = false
    private var currentSpeed = 1.0f

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeSegmentIndex = MutableStateFlow(0)
    val activeSegmentIndex: StateFlow<Int> = _activeSegmentIndex.asStateFlow()

    private val _engineLabel = MutableStateFlow("Offline Multi-Accent Neural/System TTS")
    val engineLabel: StateFlow<String> = _engineLabel.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.setOnUtteranceProgressListener(
                    object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isPlaying.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            val idx = utteranceId?.removePrefix("seg_")?.toIntOrNull() ?: return
                            if (!_isPlaying.value) return
                            if (loopSingleSegment) {
                                speakSegmentInternal(idx)
                            } else if (idx + 1 < segments.size) {
                                _activeSegmentIndex.value = idx + 1
                                speakSegmentInternal(idx + 1)
                            } else {
                                _isPlaying.value = false
                            }
                        }

                        @Deprecated("Deprecated in Android API")
                        override fun onError(utteranceId: String?) {
                            _isPlaying.value = false
                        }
                    },
                )
            }
        }
    }

    fun loadSession(audioUrl: String, sessionSegments: List<ListeningSegmentRecord>) {
        stop()
        segments = sessionSegments
        _activeSegmentIndex.value = 0
        if (audioUrl.isNotBlank()) {
            val player = exoPlayer ?: ExoPlayer.Builder(appContext).build().also { exoPlayer = it }
            player.setMediaItem(MediaItem.fromUri(audioUrl))
            player.prepare()
            player.playbackParameters = PlaybackParameters(currentSpeed)
            _engineLabel.value = "Media3 ExoPlayer (Opus/Stream)"
        } else {
            exoPlayer?.stop()
            _engineLabel.value = "Offline Multi-Accent TTS (UK/US/AU/CA)"
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.75f, 1.5f)
        exoPlayer?.playbackParameters = PlaybackParameters(currentSpeed)
        tts?.setSpeechRate(currentSpeed)
    }

    fun setLoopSingleSegment(loop: Boolean) {
        loopSingleSegment = loop
    }

    fun playFromSegment(index: Int, hasExternalAudio: Boolean = false) {
        if (segments.isEmpty()) return
        val safeIdx = index.coerceIn(0, segments.lastIndex)
        _activeSegmentIndex.value = safeIdx
        if (hasExternalAudio && exoPlayer != null) {
            val player = exoPlayer!!
            player.seekTo(segments[safeIdx].startMs)
            player.playbackParameters = PlaybackParameters(currentSpeed)
            player.play()
            _isPlaying.value = true
        } else {
            _isPlaying.value = true
            speakSegmentInternal(safeIdx)
        }
    }

    fun stop() {
        _isPlaying.value = false
        exoPlayer?.pause()
        tts?.stop()
    }

    fun release() {
        stop()
        exoPlayer?.release()
        exoPlayer = null
        tts?.shutdown()
        tts = null
    }

    private fun speakSegmentInternal(index: Int) {
        val engine = tts ?: return
        if (!ttsReady || index !in segments.indices) {
            _isPlaying.value = false
            return
        }
        val seg = segments[index]
        val locale = parseAccentLocale(seg.accent)
        val availability = engine.setLanguage(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.UK)
        }
        engine.setSpeechRate(currentSpeed)
        engine.speak(seg.text, TextToSpeech.QUEUE_FLUSH, null, "seg_$index")
    }

    private fun parseAccentLocale(accentTag: String): Locale =
        when (accentTag.lowercase(Locale.US)) {
            "en-gb" -> Locale.UK
            "en-us" -> Locale.US
            "en-au" -> Locale("en", "AU")
            "en-ca" -> Locale.CANADA
            else -> Locale.UK
        }
}
