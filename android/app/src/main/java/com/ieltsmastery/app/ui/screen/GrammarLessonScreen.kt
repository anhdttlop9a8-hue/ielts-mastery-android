package com.ieltsmastery.app.ui.screen

import android.speech.tts.TextToSpeech
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.GrammarLessonRecord
import java.util.Locale

@Composable
fun GrammarLessonScreen(
    lesson: GrammarLessonRecord,
    darkTheme: Boolean,
    onCompleteLesson: (scorePct: Int) -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.UK
                ttsReady = true
            }
        }
        ttsEngine = engine
        onDispose {
            runCatching { engine?.stop() }
            runCatching { engine?.shutdown() }
        }
    }

    fun speak(sentence: String) {
        if (!ttsReady) return
        ttsEngine?.setSpeechRate(0.92f)
        ttsEngine?.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "gram_${System.nanoTime()}")
    }

    // 0 = Theory & Formulas, 1 = Vietnamese Mistakes, 2 = 5-Question Practice, 3 = Summary
    var phase by remember(lesson.lessonId) { mutableIntStateOf(0) }
    var qIndex by remember(lesson.lessonId) { mutableIntStateOf(0) }
    var chosenOpt by remember(lesson.lessonId) { mutableStateOf<Int?>(null) }
    var correctCount by remember(lesson.lessonId) { mutableIntStateOf(0) }

    val progress = when (phase) {
        0 -> 0.25f
        1 -> 0.50f
        2 -> 0.55f + (0.40f * (qIndex + 1) / lesson.exercises.size.coerceAtLeast(1))
        else -> 1f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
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
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                    .clickable(onClick = onExit),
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
                Text(
                    text = "Bài ${lesson.orderIndex} · ${lesson.levelTag}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = AcademicPalette.subtleSurface(darkTheme),
        )
        HorizontalDivider(color = borderColor)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            when (phase) {
                0 -> {
                    Text(
                        text = "Bước 1 / 3 · Hiểu bản chất",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                            .padding(16.dp),
                    ) {
                        Text(
                            text = lesson.coreExplanationVi,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Công thức ngắn dễ nhớ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(AcademicPalette.emeraldTint(darkTheme))
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            lesson.formulaLines.forEach { line ->
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Ví dụ song ngữ (chạm để nghe đọc)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    lesson.examples.forEach { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                                .clickable { speak(ex.sentenceEn) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(AcademicPalette.emeraldTint(darkTheme)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Nghe",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.sentenceEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ex.sentenceVi,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            phase = 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text("Tiếp: Xem lỗi người Việt hay sai →")
                    }
                }

                1 -> {
                    Text(
                        text = "Bước 2 / 3 · Tránh lỗi kinh điển",
                        style = MaterialTheme.typography.labelLarge,
                        color = AcademicPalette.WarmAmber,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Nắm chắc 2 bẫy dịch thẳng từ tiếng Việt sang tiếng Anh này để không bị trừ điểm oan:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    lesson.vietnameseMistakes.forEach { m ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                        ) {
                            Column {
                                Text(
                                    text = "✗  ${m.wrongSentence}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AcademicPalette.Wrong,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "✓  ${m.rightSentence}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AcademicPalette.Correct,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = m.reasonVi,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { phase = 0 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .height(50.dp),
                        ) {
                            Text("Xem lại")
                        }
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                phase = 2
                                qIndex = 0
                                chosenOpt = null
                                correctCount = 0
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp),
                        ) {
                            Text("Làm 5 câu thực hành →")
                        }
                    }
                }

                2 -> {
                    val ex = lesson.exercises[qIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Bước 3 / 3 · Thực hành",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Câu ${qIndex + 1} / ${lesson.exercises.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = ex.promptVi,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                    ) {
                        Text(
                            text = ex.questionEn,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    val isAnswered = chosenOpt != null
                    ex.options.forEachIndexed { idx, opt ->
                        val isSelected = chosenOpt == idx
                        val isRightOpt = idx == ex.correctIndex
                        val strokeColor = when {
                            !isAnswered -> borderColor
                            isRightOpt -> AcademicPalette.Correct
                            isSelected -> AcademicPalette.Wrong
                            else -> borderColor
                        }
                        val fillColor = when {
                            !isAnswered -> MaterialTheme.colorScheme.surface
                            isRightOpt -> AcademicPalette.emeraldTint(darkTheme)
                            isSelected -> AcademicPalette.Wrong.copy(alpha = 0.08f)
                            else -> MaterialTheme.colorScheme.surface
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(fillColor)
                                .border(
                                    width = if (isAnswered && (isRightOpt || isSelected)) 1.5.dp else 1.dp,
                                    color = strokeColor,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable(enabled = !isAnswered) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    chosenOpt = idx
                                    if (isRightOpt) correctCount += 1
                                }
                                .padding(15.dp),
                        ) {
                            Text(
                                text = "${('A' + idx)}. $opt",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    if (isAnswered) {
                        val gotRight = chosenOpt == ex.correctIndex
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (gotRight) {
                                        AcademicPalette.emeraldTint(darkTheme)
                                    } else {
                                        AcademicPalette.amberTint(darkTheme)
                                    },
                                )
                                .padding(14.dp),
                        ) {
                            Column {
                                Text(
                                    text = if (gotRight) "Chính xác!" else "Chưa đúng — xem giải thích:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (gotRight) AcademicPalette.Correct else AcademicPalette.WarmAmber,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ex.explanationVi,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (qIndex < lesson.exercises.lastIndex) {
                                    qIndex += 1
                                    chosenOpt = null
                                } else {
                                    val pct = (correctCount * 100) / lesson.exercises.size.coerceAtLeast(1)
                                    onCompleteLesson(pct)
                                    phase = 3
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Text(if (qIndex < lesson.exercises.lastIndex) "Câu tiếp theo →" else "Hoàn thành bài học")
                        }
                    }
                }

                else -> {
                    val total = lesson.exercises.size.coerceAtLeast(1)
                    val pct = (correctCount * 100) / total
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, AcademicPalette.Correct, RoundedCornerShape(22.dp))
                            .padding(22.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Hoàn thành bài ngữ pháp!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "$correctCount / $total đúng ($pct%)",
                                style = MaterialTheme.typography.displaySmall,
                                color = AcademicPalette.Correct,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tiến độ Chặng 1 của bạn đã được lưu lại. Tiếp tục sang bài tiếp theo nhé!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = onExit,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                Text("Quay về lộ trình Chặng 1")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
