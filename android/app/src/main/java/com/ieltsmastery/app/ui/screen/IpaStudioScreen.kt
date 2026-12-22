package com.ieltsmastery.app.ui.screen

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
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.audio.EnglishSpeechPlayer
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.IpaSoundRecord
import uniffi.ielts_core.MinimalPairRecord

private enum class IpaStudioTab(val label: String) {
    CHART("Bảng 44 âm"),
    QUIZ("Nghe phân biệt"),
}

@Composable
fun IpaStudioScreen(
    sounds: List<IpaSoundRecord>,
    minimalPairs: List<MinimalPairRecord>,
    completedIds: Set<String>,
    darkTheme: Boolean,
    initialQuizMode: Boolean = false,
    initialCategory: String = "monophthong",
    onMarkSoundMastered: (String) -> Unit,
    onCompleteMinimalPairs: (Int) -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    val speechPlayer = remember { EnglishSpeechPlayer(context) }
    var audioHint by remember { mutableStateOf<String?>(null) }

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.release() }
    }

    fun speakWord(text: String, slow: Boolean) {
        audioHint = null
        speechPlayer.speak(
            text = text,
            accentTag = "en-GB",
            speed = if (slow) 0.72f else 0.96f,
            onError = { msg -> audioHint = msg },
        )
    }

    var activeTab by remember(initialQuizMode) {
        mutableStateOf(if (initialQuizMode) IpaStudioTab.QUIZ else IpaStudioTab.CHART)
    }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    val filteredSounds = remember(sounds, selectedCategory) {
        sounds.filter { it.category == selectedCategory }
    }
    var selectedSoundId by remember(selectedCategory) {
        mutableStateOf(filteredSounds.firstOrNull()?.soundId.orEmpty())
    }
    val selectedSound = filteredSounds.firstOrNull { it.soundId == selectedSoundId }
        ?: filteredSounds.firstOrNull()

    // Minimal pairs quiz state
    var pairIdx by remember { mutableIntStateOf(0) }
    var chosenWord by remember { mutableStateOf<String?>(null) }
    var correctPairs by remember { mutableIntStateOf(0) }
    var quizFinished by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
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
                    text = "Phát âm chuẩn 44 âm IPA",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Chạm âm để nghe phát âm & xem hướng dẫn khẩu hình",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Top mode toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IpaStudioTab.entries.forEach { tab ->
                val active = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        )
                        .border(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else borderColor,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            activeTab = tab
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = borderColor)

        if (!audioHint.isNullOrBlank()) {
            Text(
                text = audioHint.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = AcademicPalette.WarmAmber,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AcademicPalette.amberTint(darkTheme))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }

        if (activeTab == IpaStudioTab.CHART) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                // Category selector (12 / 8 / 24)
                val categories = listOf(
                    "monophthong" to "Đơn (12)",
                    "diphthong" to "Đôi (8)",
                    "consonant" to "Phụ âm (24)",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { (catKey, catLabel) ->
                        val active = catKey == selectedCategory
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) {
                                        AcademicPalette.emeraldTint(darkTheme)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                )
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else borderColor,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedCategory = catKey
                                }
                                .padding(vertical = 9.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = catLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4-column IPA grid
                val rows = filteredSounds.chunked(4)
                rows.forEach { rowSounds ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowSounds.forEach { sound ->
                            val isSelected = sound.soundId == selectedSound?.soundId
                            val isMastered = sound.soundId in completedIds
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isMastered -> AcademicPalette.emeraldTint(darkTheme)
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isMastered -> AcademicPalette.Correct.copy(alpha = 0.5f)
                                            else -> borderColor
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedSoundId = sound.soundId
                                        sound.exampleWords.firstOrNull()?.let { speakWord(it.word, slow = false) }
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = sound.symbol,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = sound.exampleWords.firstOrNull()?.word.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            Color.White.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        repeat(4 - rowSounds.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Detailed Vietnamese Coaching Card for Selected Sound
                if (selectedSound != null) {
                    val mastered = selectedSound.soundId in completedIds
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                            .padding(18.dp),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = selectedSound.categoryLabelVi,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = selectedSound.symbol,
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onMarkSoundMastered(selectedSound.soundId)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    if (mastered) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = AcademicPalette.Correct,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text("  Đã nắm âm này")
                                    } else {
                                        Text("Đánh dấu đã học")
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            CoachingBlock(
                                title = "Mẹo đọc dễ nhớ",
                                body = selectedSound.vietnameseHint,
                                bgColor = AcademicPalette.emeraldTint(darkTheme),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            CoachingBlock(
                                title = "Khẩu hình môi & lưỡi",
                                body = selectedSound.mouthPositionVi,
                                bgColor = AcademicPalette.subtleSurface(darkTheme),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            CoachingBlock(
                                title = "Lỗi người Việt hay nhầm",
                                body = selectedSound.commonMistakeVi,
                                bgColor = AcademicPalette.amberTint(darkTheme),
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Bấm nghe từ ví dụ mẫu:",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            selectedSound.exampleWords.forEach { exWord ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AcademicPalette.subtleSurface(darkTheme))
                                        .clickable { speakWord(exWord.word, slow = false) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${exWord.word}  ${exWord.ipa}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Text(
                                            text = exWord.meaningVi,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .clickable { speakWord(exWord.word, slow = true) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = "Chậm",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                                .clickable { speakWord(exWord.word, slow = false) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Nghe",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        } else {
            // Minimal Pairs Listening Discrimination Quiz
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                if (quizFinished || minimalPairs.isEmpty()) {
                    val total = minimalPairs.size.coerceAtLeast(1)
                    val pct = (correctPairs * 100) / total
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, AcademicPalette.Correct, RoundedCornerShape(22.dp))
                            .padding(20.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Hoàn thành luyện nghe cặp âm!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "$correctPairs / $total câu đúng ($pct%)",
                                style = MaterialTheme.typography.displaySmall,
                                color = AcademicPalette.Correct,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tai nghe của bạn đang nhạy hơn với các cặp âm tiếng Anh dễ nhầm. " +
                                    "Bạn có thể luyện lại bất cứ lúc nào!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    pairIdx = 0
                                    correctPairs = 0
                                    chosenWord = null
                                    quizFinished = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Luyện nghe lại từ đầu")
                            }
                        }
                    }
                } else {
                    val pair = minimalPairs[pairIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Cặp âm ${pair.contrastLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Câu ${pairIdx + 1} / ${minimalPairs.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (pairIdx + 1f) / minimalPairs.size },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Bấm loa để nghe rồi chọn đúng từ bạn nghe được",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = { speakWord(pair.targetWord, slow = false) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text("  Nghe chuẩn (1.0x)")
                                }
                                OutlinedButton(
                                    onClick = { speakWord(pair.targetWord, slow = true) },
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Text("Nghe chậm")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    val choices = if (pairIdx % 2 == 0) {
                        listOf(
                            Triple(pair.targetWord, pair.targetIpa, pair.targetMeaningVi),
                            Triple(pair.distractorWord, pair.distractorIpa, pair.distractorMeaningVi),
                        )
                    } else {
                        listOf(
                            Triple(pair.distractorWord, pair.distractorIpa, pair.distractorMeaningVi),
                            Triple(pair.targetWord, pair.targetIpa, pair.targetMeaningVi),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        choices.forEach { (word, ipa, meaning) ->
                            val isAnswered = chosenWord != null
                            val isSelected = chosenWord == word
                            val isCorrectChoice = word == pair.targetWord
                            val strokeColor = when {
                                !isAnswered -> borderColor
                                isCorrectChoice -> AcademicPalette.Correct
                                isSelected -> AcademicPalette.Wrong
                                else -> borderColor
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        width = if (isAnswered && (isCorrectChoice || isSelected)) 2.dp else 1.dp,
                                        color = strokeColor,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable(enabled = !isAnswered) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        chosenWord = word
                                        if (isCorrectChoice) correctPairs += 1
                                    }
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = word,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = ipa,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (isAnswered) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = meaning,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (chosenWord != null) {
                        val isRight = chosenWord == pair.targetWord
                        Spacer(modifier = Modifier.height(14.dp))
                        CoachingBlock(
                            title = if (isRight) "Chính xác!" else "Chưa đúng — đáp án là \"${pair.targetWord}\"",
                            body = pair.tipVi,
                            bgColor = if (isRight) {
                                AcademicPalette.emeraldTint(darkTheme)
                            } else {
                                AcademicPalette.amberTint(darkTheme)
                            },
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (pairIdx < minimalPairs.lastIndex) {
                                    pairIdx += 1
                                    chosenWord = null
                                } else {
                                    quizFinished = true
                                    val pct = (correctPairs * 100) / minimalPairs.size.coerceAtLeast(1)
                                    onCompleteMinimalPairs(pct)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (pairIdx < minimalPairs.lastIndex) "Câu tiếp theo →" else "Xem kết quả")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachingBlock(title: String, body: String, bgColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
