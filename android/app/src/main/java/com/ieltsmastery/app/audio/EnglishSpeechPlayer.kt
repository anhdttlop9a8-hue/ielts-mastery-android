package com.ieltsmastery.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Reliable multi-accent English speech engine that works across ALL Android devices —
 * including Xiaomi/HyperOS China ROMs without Google Speech Services installed.
 *
 * Strategy:
 * 1. Checks permanent on-device MP3 cache (`filesDir/speech_cache/<sha256>.mp3`) -> instant 0ms offline playback.
 * 2. Fetches natural UK/US/AU/CA pronunciation MP3 and caches permanently to disk, playing via MediaPlayer
 *    with real pitch-preserving speed control (`0.70x` slow -> `1.50x` fast) on `USAGE_MEDIA`.
 * 3. Falls back cleanly to Android system TextToSpeech (when bound via `<queries>`) if offline and uncached.
 */
class EnglishSpeechPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.filesDir, "speech_cache").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var activeJob: Job? = null

    private var ttsReady = false
    private var ttsEngine: TextToSpeech? = null

    init {
        ttsEngine = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                ttsEngine?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
            }
        }
    }

    fun speak(
        text: String,
        accentTag: String = "en-GB",
        speed: Float = 1.0f,
        onError: ((String) -> Unit)? = null,
        onComplete: (() -> Unit)? = null,
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            onComplete?.invoke()
            return
        }
        stop()

        val clampedSpeed = speed.coerceIn(0.65f, 1.55f)
        val chunks = splitIntoChunks(cleanText, maxLen = 175)

        activeJob = scope.launch {
            var playedAll = true
            for (chunk in chunks) {
                if (!isActive) return@launch
                val cachedFile = resolveOrDownloadMp3(chunk, accentTag)
                if (!isActive) return@launch

                if (cachedFile != null) {
                    val ok = playMp3File(cachedFile, clampedSpeed)
                    if (!ok) {
                        playedAll = false
                        break
                    }
                } else {
                    val ttsOk = speakViaSystemTts(chunk, accentTag, clampedSpeed)
                    if (!ttsOk) {
                        playedAll = false
                        onError?.invoke("Cần kết nối mạng lần đầu để tải âm thanh phát âm về máy.")
                        break
                    }
                }
            }
            if (isActive && playedAll) {
                onComplete?.invoke()
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        releaseMediaPlayer()
        if (ttsReady) {
            runCatching { ttsEngine?.stop() }
        }
    }

    fun release() {
        stop()
        scope.cancel()
        runCatching {
            if (ttsReady) {
                ttsEngine?.stop()
                ttsEngine?.shutdown()
            }
        }
        ttsEngine = null
        ttsReady = false
    }

    private fun releaseMediaPlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
    }

    private suspend fun resolveOrDownloadMp3(
        text: String,
        accentTag: String,
    ): File? = withContext(Dispatchers.IO) {
        val normalizedAccent = normalizeAccentTag(accentTag)
        val key = sha256Hex("$normalizedAccent|$text")
        val target = File(cacheDir, "$key.mp3")
        if (target.exists() && target.length() > 512) {
            return@withContext target
        }

        val tmp = File(cacheDir, "$key.tmp")
        return@withContext try {
            val encoded = URLEncoder.encode(text, "UTF-8")
            val endpoint = "https://translate.google.com/translate_tts" +
                "?ie=UTF-8&client=tw-ob&tl=$normalizedAccent&q=$encoded"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    null
                } else {
                    conn.inputStream.use { input ->
                        FileOutputStream(tmp).use { out ->
                            input.copyTo(out)
                        }
                    }
                    if (tmp.length() > 256) {
                        if (!tmp.renameTo(target)) {
                            tmp.copyTo(target, overwrite = true)
                            tmp.delete()
                        }
                        target
                    } else {
                        tmp.delete()
                        null
                    }
                }
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            tmp.delete()
            null
        }
    }

    private suspend fun playMp3File(file: File, speed: Float): Boolean = suspendCancellableCoroutine { cont ->
        releaseMediaPlayer()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { player ->
                    runCatching {
                        player.playbackParams = PlaybackParams().setSpeed(speed)
                    }
                    player.start()
                }
                setOnCompletionListener {
                    releaseMediaPlayer()
                    if (cont.isActive) cont.resume(true)
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    if (cont.isActive) cont.resume(false)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
            cont.invokeOnCancellation { releaseMediaPlayer() }
        } catch (_: Exception) {
            releaseMediaPlayer()
            if (cont.isActive) cont.resume(false)
        }
    }

    private suspend fun speakViaSystemTts(
        text: String,
        accentTag: String,
        speed: Float,
    ): Boolean {
        val engine = ttsEngine
        if (!ttsReady || engine == null) return false

        val preferred = Locale.forLanguageTag(normalizeAccentTag(accentTag))
        val candidates = listOf(preferred, Locale.UK, Locale.US, Locale.ENGLISH)
        var selectedLocaleOk = false
        for (loc in candidates) {
            val res = engine.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                selectedLocaleOk = true
                break
            }
        }
        if (!selectedLocaleOk) return false

        return suspendCancellableCoroutine { cont ->
            val utteranceId = "ielts_tts_${System.nanoTime()}"
            engine.setSpeechRate(speed)
            engine.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit

                    override fun onDone(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(true)
                    }

                    @Deprecated("Required by UtteranceProgressListener")
                    override fun onError(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(false)
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId && cont.isActive) cont.resume(false)
                    }
                },
            )
            val rc = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (rc != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
            cont.invokeOnCancellation {
                runCatching { engine.stop() }
            }
        }
    }

    private fun normalizeAccentTag(tag: String): String = when (tag.lowercase(Locale.US)) {
        "en-gb", "uk" -> "en-GB"
        "en-au", "au" -> "en-AU"
        "en-ca", "ca" -> "en-CA"
        "en-us", "us" -> "en-US"
        else -> "en-GB"
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val out = mutableListOf<String>()
        val sentences = text.split(Regex("(?<=[.!?])\\s+"))
        val current = StringBuilder()
        for (s in sentences) {
            if (current.isNotEmpty() && current.length + s.length + 1 > maxLen) {
                out.add(current.toString().trim())
                current.clear()
            }
            if (s.length > maxLen) {
                if (current.isNotEmpty()) {
                    out.add(current.toString().trim())
                    current.clear()
                }
                s.chunked(maxLen).forEach { out.add(it.trim()) }
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(s)
            }
        }
        if (current.isNotEmpty()) out.add(current.toString().trim())
        return out
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
