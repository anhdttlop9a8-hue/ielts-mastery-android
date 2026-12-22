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
import uniffi.ielts_core.VocabTopicRecord
import uniffi.ielts_core.VocabWordRecord
import java.util.Locale

private data class VocabQuizItem(
    val word: VocabWordRecord,
    val optionsVi: List<String>,
    val correctIndex: Int,
)

private fun buildQuickQuiz(words: List<VocabWordRecord>): List<VocabQuizItem> {
    if (words.size < 4) return emptyList()
    val picked = words.take(5)
    return picked.mapIndexed { idx, target ->
        val distractors = words
            .filter { it.word != target.word }
            .drop((idx * 2) % (words.size - 1))
            .plus(words.filter { it.word != target.word })
            .distinctBy { it.meaningVi }
            .take(3)
            .map { it.meaningVi }
        val insertPos = idx % 4
        val opts = distractors.toMutableList()
        opts.add(insertPos.coerceAtMost(opts.size), target.meaningVi)
        VocabQuizItem(
            word = target,
            optionsVi = opts,
            correctIndex = insertPos.coerceAtMost(opts.lastIndex),
        )
    }
}

@Composable
fun VocabLessonScreen(
    topic: VocabTopicRecord,
    darkTheme: Boolean,
    onFinishAndSaveToFsrs: (scorePct: Int, (Int) -> Unit) -> Unit,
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

    fun speak(text: String, slow: Boolean) {
        if (!ttsReady) return
        ttsEngine?.setSpeechRate(if (slow) 0.70f else 0.94f)
        ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voc_${System.nanoTime()}")
    }

    // 0 = Study Cards, 1 = Quick 5-Q Check, 2 = Completed & Saved to FSRS
    var stage by remember(topic.topicId) { mutableIntStateOf(0) }
    var wordIdx by remember(topic.topicId) { mutableIntStateOf(0) }
    val quizItems = remember(topic.topicId) { buildQuickQuiz(topic.words) }
    var quizIdx by remember(topic.topicId) { mutableIntStateOf(0) }
    var chosenOpt by remember(topic.topicId) { mutableStateOf<Int?>(null) }
    var correctQuiz by remember(topic.topicId) { mutableIntStateOf(0) }
    var importedCardsCount by remember(topic.topicId) { mutableStateOf<Int?>(null) }

    val progress = when (stage) {
        0 -> 0.70f * (wordIdx + 1f) / topic.words.size.coerceAtLeast(1)
        1 -> 0.70f + 0.28f * (quizIdx + 1f) / quizItems.size.coerceAtLeast(1)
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
                    text = "Chủ đề ${topic.orderIndex} · ${topic.levelTag}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = topic.title,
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
            when (stage) {
                0 -> {
                    val word = topic.words[wordIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Học từ mới song ngữ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Từ ${wordIdx + 1} / ${topic.words.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                            .padding(22.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AcademicPalette.emeraldTint(darkTheme))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = word.partOfSpeech,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = word.word,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = word.ipa,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { speak(word.word, slow = false) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text("  Nghe chuẩn")
                                }
                                OutlinedButton(
                                    onClick = { speak(word.word, slow = true) },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text("Nghe chậm")
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            HorizontalDivider(color = borderColor)
                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = word.meaningVi,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            // Bilingual Example Box
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AcademicPalette.subtleSurface(darkTheme))
                                    .clickable { speak(word.exampleEn, slow = false) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Nghe câu ví dụ",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = word.exampleEn,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = word.exampleVi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (wordIdx > 0) {
                            OutlinedButton(
                                onClick = { wordIdx -= 1 },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(50.dp),
                            ) {
                                Text("Từ trước")
                            }
                        }
                        val isLastWord = wordIdx == topic.words.lastIndex
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                if (isLastWord) {
                                    stage = 1
                                    quizIdx = 0
                                    chosenOpt = null
                                    correctQuiz = 0
                                } else {
                                    wordIdx += 1
                                    speak(topic.words[wordIdx].word, slow = false)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp),
                        ) {
                            Text(if (isLastWord) "Kiểm tra nhanh 5 câu →" else "Từ tiếp theo →")
                        }
                    }
                }

                1 -> {
                    val item = quizItems[quizIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Kiểm tra trí nhớ nhanh",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Câu ${quizIdx + 1} / ${quizItems.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                            .clickable { speak(item.word.word, slow = false) }
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Từ này nghĩa tiếng Việt là gì?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.word.word,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = item.word.ipa,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val answered = chosenOpt != null
                    item.optionsVi.forEachIndexed { idx, optVi ->
                        val isSelected = chosenOpt == idx
                        val isRight = idx == item.correctIndex
                        val stroke = when {
                            !answered -> borderColor
                            isRight -> AcademicPalette.Correct
                            isSelected -> AcademicPalette.Wrong
                            else -> borderColor
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (answered && isRight) {
                                        AcademicPalette.emeraldTint(darkTheme)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                )
                                .border(
                                    width = if (answered && (isRight || isSelected)) 1.5.dp else 1.dp,
                                    color = stroke,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable(enabled = !answered) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    chosenOpt = idx
                                    if (isRight) correctQuiz += 1
                                }
                                .padding(15.dp),
                        ) {
                            Text(
                                text = optVi,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    if (answered) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (quizIdx < quizItems.lastIndex) {
                                    quizIdx += 1
                                    chosenOpt = null
                                } else {
                                    val pct = (correctQuiz * 100) / quizItems.size.coerceAtLeast(1)
                                    onFinishAndSaveToFsrs(pct) { saved ->
                                        importedCardsCount = saved
                                        stage = 2
                                    }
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
                            Text(
                                text = if (quizIdx < quizItems.lastIndex) {
                                    "Câu tiếp theo →"
                                } else {
                                    "Hoàn thành & Lưu vào lịch ôn FSRS"
                                },
                            )
                        }
                    }
                }

                else -> {
                    val total = quizItems.size.coerceAtLeast(1)
                    val pct = (correctQuiz * 100) / total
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
                                text = "Hoàn thành chủ đề từ vựng!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "$correctQuiz / $total đúng ($pct%)",
                                style = MaterialTheme.typography.displaySmall,
                                color = AcademicPalette.Correct,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val added = importedCardsCount ?: 0
                            val fsrsNote = if (added > 0) {
                                "Đã tự động thêm $added từ mới vào lịch ôn tập FSRS để nhắc bạn ôn đúng lúc sắp quên."
                            } else {
                                "Toàn bộ ${topic.words.size} từ của chủ đề này đã có sẵn " +
                                    "trong lịch ôn tập FSRS của bạn."
                            }
                            Text(
                                text = fsrsNote,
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
