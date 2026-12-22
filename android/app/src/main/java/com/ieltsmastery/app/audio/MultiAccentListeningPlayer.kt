package com.ieltsmastery.app.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import uniffi.ielts_core.ListeningSegmentRecord

/**
 * Dual-mode Listening Engine:
 * 1. Uses AndroidX Media3 ExoPlayer whenever an Opus/MP3/WAV audio asset URL/file is provided.
 * 2. Uses [EnglishSpeechPlayer] (natural UK/US/AU/CA cached MP3 + system TTS fallback) for text-bundled
 *    multi-accent dialogues, guaranteeing crisp speech even on devices without Google TTS installed.
 */
class MultiAccentListeningPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val speechPlayer = EnglishSpeechPlayer(appContext)
    private var exoPlayer: ExoPlayer? = null

    private var segments: List<ListeningSegmentRecord> = emptyList()
    private var loopSingleSegment = false
    private var currentSpeed = 1.0f

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeSegmentIndex = MutableStateFlow(0)
    val activeSegmentIndex: StateFlow<Int> = _activeSegmentIndex.asStateFlow()

    private val _engineLabel = MutableStateFlow("Giọng đọc đa vùng UK/US/AU/CA (Tự lưu Offline)")
    val engineLabel: StateFlow<String> = _engineLabel.asStateFlow()

    fun loadSession(audioUrl: String, sessionSegments: List<ListeningSegmentRecord>) {
        stop()
        segments = sessionSegments
        _activeSegmentIndex.value = 0
        if (audioUrl.isNotBlank()) {
            val player = exoPlayer ?: ExoPlayer.Builder(appContext).build().also { exoPlayer = it }
            player.setMediaItem(MediaItem.fromUri(audioUrl))
            player.prepare()
            player.playbackParameters = PlaybackParameters(currentSpeed)
            _engineLabel.value = "Media3 ExoPlayer"
        } else {
            exoPlayer?.stop()
            _engineLabel.value = "Giọng đọc đa vùng UK/US/AU/CA (Tự lưu Offline)"
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.75f, 1.5f)
        exoPlayer?.playbackParameters = PlaybackParameters(currentSpeed)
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
        speechPlayer.stop()
    }

    fun release() {
        stop()
        exoPlayer?.release()
        exoPlayer = null
        speechPlayer.release()
    }

    private fun speakSegmentInternal(index: Int) {
        if (index !in segments.indices || !_isPlaying.value) {
            _isPlaying.value = false
            return
        }
        val seg = segments[index]
        speechPlayer.speak(
            text = seg.text,
            accentTag = seg.accent,
            speed = currentSpeed,
            onError = { _isPlaying.value = false },
            onComplete = {
                if (!_isPlaying.value) return@speak
                if (loopSingleSegment) {
                    speakSegmentInternal(index)
                } else if (index + 1 < segments.size) {
                    _activeSegmentIndex.value = index + 1
                    speakSegmentInternal(index + 1)
                } else {
                    _isPlaying.value = false
                }
            },
        )
    }
}
