package com.ieltsmastery.app.ui.screen

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.audio.EnglishSpeechPlayer
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.BilingualReadingRecord
import uniffi.ielts_core.WordLookupRecord
import uniffi.ielts_core.lookupEnglishWord

@Composable
fun BilingualReadingScreen(
    story: BilingualReadingRecord,
    darkTheme: Boolean,
    onSaveVocabToFsrs: (String, String, (String) -> Unit) -> Unit,
    onCompleteStory: (Int) -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    val speechPlayer = remember { EnglishSpeechPlayer(context) }
    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.release() }
    }

    var showVietnamese by remember(story.storyId) { mutableStateOf(true) }
    var activeWord by remember(story.storyId) { mutableStateOf<String?>(null) }
    var activeSentence by remember(story.storyId) { mutableStateOf("") }
    var lookupInfo by remember(story.storyId) { mutableStateOf<WordLookupRecord?>(null) }
    var statusBanner by remember(story.storyId) { mutableStateOf<String?>(null) }

    val selectedOpts = remember(story.storyId) { mutableStateMapOf<String, Int>() }
    var submitted by remember(story.storyId) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header with Bilingual toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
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
                Column {
                    Text(
                        text = story.levelTag,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Đọc song ngữ vỡ lòng",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (showVietnamese) {
                            AcademicPalette.emeraldTint(darkTheme)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    )
                    .border(
                        1.dp,
                        if (showVietnamese) MaterialTheme.colorScheme.primary else borderColor,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        showVietnamese = !showVietnamese
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (showVietnamese) "Đang hiện dịch" else "Hiện dịch Việt",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        HorizontalDivider(color = borderColor)

        // 1-Tap Vietnamese Dictionary + Audio Lookup Strip
        val pickedWord = activeWord
        if (pickedWord != null) {
            val info = lookupInfo
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AcademicPalette.emeraldTint(darkTheme))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val headerText = if (info != null) {
                            "${info.word}  ${info.ipa}  (${info.partOfSpeech})"
                        } else {
                            pickedWord
                        }
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = info?.meaningVi ?: "Chạm nút Lưu để thêm vào sổ từ vựng ôn tập",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { speechPlayer.speak(pickedWord, "en-GB", 0.92f) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Nghe từ",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable {
                                    val label = if (info != null) {
                                        "${info.word} [${info.ipa}] — ${info.meaningVi}"
                                    } else {
                                        pickedWord
                                    }
                                    onSaveVocabToFsrs(label, activeSentence) { msg ->
                                        statusBanner = msg
                                        activeWord = null
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "Lưu từ",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = borderColor)
        }

        if (!statusBanner.isNullOrBlank()) {
            Text(
                text = statusBanner.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = AcademicPalette.Correct,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = story.titleEn,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (showVietnamese) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = story.titleVi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Chạm từ bất kỳ để tra nghĩa tiếng Việt · Bấm loa để nghe đọc cả câu",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(14.dp))

            story.sentences.forEach { sentence ->
                var layoutResult by remember(sentence.sentenceEn) { mutableStateOf<TextLayoutResult?>(null) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(AcademicPalette.emeraldTint(darkTheme))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        speechPlayer.speak(sentence.sentenceEn, "en-GB", 0.90f)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Nghe câu",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sentence.sentenceEn,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    onTextLayout = { layoutResult = it },
                                    modifier = Modifier.pointerInput(sentence.sentenceEn) {
                                        detectTapGestures { pos ->
                                            val layout = layoutResult ?: return@detectTapGestures
                                            val idx = layout.getOffsetForPosition(pos)
                                            extractTappedWord(sentence.sentenceEn, idx)?.let { w ->
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                activeWord = w
                                                activeSentence = sentence.sentenceEn
                                                lookupInfo = lookupEnglishWord(w)
                                                speechPlayer.speak(w, "en-GB", 0.94f)
                                            }
                                        }
                                    },
                                )
                                if (showVietnamese) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = sentence.sentenceVi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = borderColor)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Kiểm tra đọc hiểu (${story.questions.size} câu)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(10.dp))

            story.questions.forEachIndexed { idx, q ->
                val chosen = selectedOpts[q.exerciseId]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Text(
                            text = "Câu ${idx + 1}: ${q.promptVi}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = q.questionEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        q.options.forEachIndexed { optIdx, opt ->
                            val isSelected = chosen == optIdx
                            val isCorrect = optIdx == q.correctIndex
                            val stroke = when {
                                !submitted -> if (isSelected) MaterialTheme.colorScheme.primary else borderColor
                                isCorrect -> AcademicPalette.Correct
                                isSelected -> AcademicPalette.Wrong
                                else -> borderColor
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            submitted && isCorrect -> AcademicPalette.emeraldTint(darkTheme)
                                            !submitted && isSelected -> AcademicPalette.emeraldTint(darkTheme)
                                            else -> AcademicPalette.subtleSurface(darkTheme)
                                        },
                                    )
                                    .border(1.dp, stroke, RoundedCornerShape(12.dp))
                                    .clickable(enabled = !submitted) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedOpts[q.exerciseId] = optIdx
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = "${('A' + optIdx)}. $opt",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }

                        if (submitted) {
                            val ok = chosen == q.correctIndex
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (ok) "Chính xác! ${q.explanationVi}" else "Giải thích: ${q.explanationVi}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (ok) AcademicPalette.Correct else AcademicPalette.Wrong,
                            )
                        }
                    }
                }
            }

            if (!submitted) {
                Button(
                    onClick = {
                        submitted = true
                        val right = story.questions.count { selectedOpts[it.exerciseId] == it.correctIndex }
                        val pct = (right * 100) / story.questions.size.coerceAtLeast(1)
                        onCompleteStory(pct)
                        statusBanner = "Hoàn thành bài đọc ($right/${story.questions.size} câu đúng)!"
                    },
                    enabled = selectedOpts.size == story.questions.size,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("Kiểm tra đáp án")
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

private fun extractTappedWord(text: String, offset: Int): String? {
    if (text.isEmpty() || offset !in text.indices) return null
    var s = offset
    while (s > 0 && (text[s - 1].isLetter() || text[s - 1] == '\'' || text[s - 1] == '-')) s--
    var e = offset
    while (e < text.length && (text[e].isLetter() || text[e] == '\'' || text[e] == '-')) e++
    val w = text.substring(s, e).trim('\'', '-')
    return w.takeIf { it.length >= 2 }
}
