package com.ieltsmastery.app.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ieltsmastery.app.audio.EnglishSpeechPlayer
import com.ieltsmastery.app.audio.SpeakingAudioRecorder
import com.ieltsmastery.app.ui.theme.AcademicPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uniffi.ielts_core.SpeakingCueCardRecord
import uniffi.ielts_core.VadAnalysisResult
import java.util.Locale

private enum class TimerPhase {
    IDLE,
    PREP,
    SPEAK,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakingRoomScreen(
    topic: SpeakingCueCardRecord,
    darkTheme: Boolean,
    onSessionCompleted: (durationSecs: Int, accuracyPct: Int) -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    val recorder = remember { SpeakingAudioRecorder() }
    val isRecording by recorder.isRecording.collectAsState()
    val isPlaying by recorder.isPlaying.collectAsState()
    val liveLevel by recorder.liveLevel.collectAsState()
    val hasRecording by recorder.hasRecording.collectAsState()

    val speechPlayer = remember { EnglishSpeechPlayer(context) }
    DisposableEffect(speechPlayer) {
        onDispose {
            speechPlayer.release()
            recorder.release()
        }
    }

    var timerPhase by remember { mutableStateOf(TimerPhase.IDLE) }
    var remainingSecs by remember(topic.topicId) { mutableIntStateOf(topic.prepSeconds) }
    var prepNotes by remember(topic.topicId) { mutableStateOf("") }
    var vadResult by remember(topic.topicId) { mutableStateOf<VadAnalysisResult?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var xpAwarded by remember(topic.topicId) { mutableStateOf(false) }

    LaunchedEffect(timerPhase, remainingSecs) {
        if (timerPhase != TimerPhase.IDLE && remainingSecs > 0) {
            delay(1000L)
            remainingSecs -= 1
            if (remainingSecs == 0 && timerPhase == TimerPhase.PREP) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                timerPhase = TimerPhase.SPEAK
                remainingSecs = topic.speakSeconds
                statusMessage = "Hết thời gian chuẩn bị — bắt đầu nói!"
            } else if (remainingSecs == 0 && timerPhase == TimerPhase.SPEAK) {
                timerPhase = TimerPhase.IDLE
                statusMessage = "Hết giờ Speaking! Bấm Dừng & Phân tích VAD nếu đang ghi âm."
            }
        }
    }

    fun startMicRecording() {
        recorder.startRecording()
            .onSuccess {
                vadResult = null
                timerPhase = TimerPhase.SPEAK
                remainingSecs = topic.speakSeconds
                statusMessage = "Đang thu âm 16kHz PCM trực tiếp... Nói rõ vào micro."
            }
            .onFailure { err ->
                statusMessage = "Không mở được micro: ${err.message}"
            }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startMicRecording()
        } else {
            statusMessage = "Cần cấp quyền Micro (RECORD_AUDIO) để ghi âm & chấm Rust VAD."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Clean v2.0 Focus Mode Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                    .clickable {
                        recorder.stopRecording()
                        recorder.stopPlayback()
                        onExit()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                val bandStr = String.format(Locale.US, "%.1f", topic.bandTarget)
                Text(
                    text = "${topic.part.replace('_', ' ')} · Band $bandStr · Giọng ${topic.examinerAccent}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Phòng luyện nói IELTS",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        HorizontalDivider(color = dividerColor)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Text(
                text = topic.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Examiner Prompt + Cue Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Đề bài & Gợi ý",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(AcademicPalette.emeraldTint(darkTheme))
                                .clickable {
                                    val spoken = buildString {
                                        append(topic.promptText)
                                        append(". ")
                                        topic.bulletPoints.forEach { bp ->
                                            append(bp)
                                            append(". ")
                                        }
                                    }
                                    statusMessage = "Đang phát câu hỏi giọng giám khảo (${topic.examinerAccent})..."
                                    speechPlayer.speak(
                                        text = spoken,
                                        accentTag = topic.examinerAccent,
                                        speed = 0.96f,
                                        onError = { msg -> statusMessage = msg },
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Nghe đề",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = topic.promptText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    topic.bulletPoints.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "TỪ KHÓA / COLLOCATIONS BAND 7.5–8.0:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        topic.modelKeywords.forEach { kw ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = kw,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Authentic Prep + Speak Timer Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val phaseLabel = when (timerPhase) {
                            TimerPhase.IDLE -> "SẴN SÀNG"
                            TimerPhase.PREP -> "ĐANG CHUẨN BỊ (PREP)"
                            TimerPhase.SPEAK -> "ĐANG NÓI (SPEAKING)"
                        }
                        Text(
                            text = phaseLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (timerPhase == TimerPhase.SPEAK) {
                                AcademicPalette.Correct
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        val mins = remainingSecs / 60
                        val secs = remainingSecs % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                timerPhase = TimerPhase.PREP
                                remainingSecs = topic.prepSeconds
                                statusMessage = "Bắt đầu ${topic.prepSeconds}s ghi chú dàn ý."
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Chuẩn bị ${topic.prepSeconds}s")
                        }
                        OutlinedButton(
                            onClick = {
                                timerPhase = TimerPhase.IDLE
                                remainingSecs = topic.prepSeconds
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Đặt lại giờ")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = prepNotes,
                        onValueChange = { prepNotes = it },
                        label = { Text("Ghi chú dàn ý nhanh (Keywords cho 1 phút chuẩn bị)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Audio Recorder + Live Level Meter + Rust VAD Analysis Trigger
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        if (isRecording) AcademicPalette.Wrong else dividerColor,
                        RoundedCornerShape(16.dp),
                    )
                    .padding(14.dp),
            ) {
                Column {
                    Text(
                        text = "Ghi âm & Đo độ trôi chảy",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (isRecording) liveLevel.coerceIn(0.05f, 1f) else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (isRecording) AcademicPalette.Wrong else MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                if (isRecording) {
                                    recorder.stopRecording()
                                    timerPhase = TimerPhase.IDLE
                                    scope.launch {
                                        val res = recorder.analyzeLastRecording()
                                        vadResult = res
                                        statusMessage = "Rust VAD xong (${res.speechRatioPct}% thời lượng nói)."
                                        if (!xpAwarded && res.totalDurationSecs >= 10.0) {
                                            xpAwarded = true
                                            onSessionCompleted(
                                                res.totalDurationSecs.toInt(),
                                                res.speechRatioPct.coerceIn(0, 100),
                                            )
                                        }
                                    }
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        startMicRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) {
                                    AcademicPalette.Wrong
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.weight(1.4f),
                        ) {
                            Text(
                                text = if (isRecording) "Dừng & Phân tích" else "Bắt đầu ghi âm",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        if (hasRecording && !isRecording) {
                            OutlinedButton(
                                onClick = {
                                    if (isPlaying) {
                                        recorder.stopPlayback()
                                    } else {
                                        recorder.playLastRecording()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.9f),
                            ) {
                                Text(if (isPlaying) "Dừng phát" else "Nghe lại")
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Rust VAD Fluency & Hesitation Result Card
            val vad = vadResult
            if (vad != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.5.dp, AcademicPalette.Correct, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "PHÂN TÍCH ĐỘ TRÔI CHẢY (FLUENCY)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AcademicPalette.Correct,
                                )
                                val estBand = String.format(Locale.US, "%.1f", vad.fluencyBandEstimate)
                                Text(
                                    text = "Ước lượng Fluency: Band $estBand",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Text(
                                text = "${vad.speechRatioPct}% nói",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val durLine = String.format(
                            Locale.US,
                            "Tổng %.1fs · Phát âm %.1fs · Im lặng %.1fs · Peak %.1f dB",
                            vad.totalDurationSecs,
                            vad.speechDurationSecs,
                            vad.silenceDurationSecs,
                            vad.peakRmsDb,
                        )
                        Text(
                            text = durLine,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Khoảng ngập ngừng > 800ms: ${vad.longPauseCount} lần " +
                                "(lâu nhất ${vad.longestPauseMs} ms)",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (vad.longPauseCount > 2) AcademicPalette.Wrong else AcademicPalette.Correct,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = vad.feedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            if (topic.followUpQuestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Column {
                        Text(
                            text = "CHIẾN THUẬT PHÒNG THI",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        topic.followUpQuestions.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
