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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.BilingualReadingRecord
import uniffi.ielts_core.FoundationSummaryRecord
import uniffi.ielts_core.GrammarLessonRecord
import uniffi.ielts_core.VocabTopicRecord

@Composable
fun FoundationHubScreen(
    summary: FoundationSummaryRecord?,
    grammarLessons: List<GrammarLessonRecord>,
    vocabTopics: List<VocabTopicRecord>,
    bilingualReadings: List<BilingualReadingRecord>,
    darkTheme: Boolean,
    onOpenIpaStudio: () -> Unit,
    onOpenGrammarLesson: (GrammarLessonRecord) -> Unit,
    onOpenVocabTopic: (VocabTopicRecord) -> Unit,
    onOpenBilingualReading: (BilingualReadingRecord) -> Unit,
    onExit: () -> Unit,
) {
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)
    val completedSet = summary?.completedLessonIds?.toSet().orEmpty()
    val progressPct = summary?.overallProgressPct ?: 0
    val ipaCount = summary?.ipaMasteredCount ?: 0
    val ipaTotal = summary?.ipaTotalCount ?: 44
    val gramCount = summary?.grammarCompletedCount ?: 0
    val gramTotal = summary?.grammarTotalCount ?: grammarLessons.size
    val vocabCount = summary?.vocabCompletedCount ?: 0
    val vocabTotal = summary?.vocabTotalCount ?: vocabTopics.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Header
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
                    text = "Chặng 1 · Nền tảng từ 0.0",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Lộ trình cầm tay chỉ việc dành riêng cho người mất gốc",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = borderColor)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            // Hero Progress Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(AcademicPalette.DeepEmerald)
                    .padding(18.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tiến độ Chặng 1 (0.0 → 4.0)",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                        Text(
                            text = "$progressPct%",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (progressPct / 100f).coerceIn(0.03f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Phát âm IPA: $ipaCount/$ipaTotal  ·  Ngữ pháp: $gramCount/$gramTotal  ·  " +
                            "Từ vựng: $vocabCount/$vocabTotal",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Pillar 1: 44 IPA Sounds + Minimal Pairs
            Text(
                text = "1. Phát âm chuẩn từ gốc (44 âm IPA)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenIpaStudio()
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AcademicPalette.emeraldTint(darkTheme)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bảng 44 âm IPA & Nghe phân biệt âm",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Hướng dẫn khẩu hình tiếng Việt, nghe phát âm chậm/thường " +
                            "và 10 bài luyện nghe cặp âm dễ nhầm.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val mpTag = if (summary?.minimalPairCompleted == true) " · Đã xong Minimal Pairs" else ""
                    Text(
                        text = "Đã nắm $ipaCount / $ipaTotal âm$mpTag",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Pillar 2: 6 Beginner Grammar Lessons
            Text(
                text = "2. Ngữ pháp mất gốc (6 chuyên đề cốt lõi)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Giải thích dễ hiểu bằng tiếng Việt, chỉ rõ lỗi người Việt hay sai & 5 câu thực hành mỗi bài",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            grammarLessons.forEach { lesson ->
                val isDone = lesson.lessonId in completedSet
                LessonListRow(
                    indexLabel = "${lesson.orderIndex}",
                    isDone = isDone,
                    badge = "${lesson.levelTag} · ${lesson.estimatedMinutes} phút",
                    title = lesson.title,
                    subtitle = lesson.subtitle,
                    borderColor = borderColor,
                    darkTheme = darkTheme,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenGrammarLesson(lesson)
                    },
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Pillar 3: 8 Bilingual NGSL Vocabulary Topics (100 Words)
            Text(
                text = "3. Kho 100 từ vựng cốt lõi song ngữ (8 chủ đề)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Học kèm phiên âm, nghe đọc chậm/thường, ví dụ Anh–Việt và tự nạp vào lịch ôn FSRS",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            vocabTopics.forEach { topic ->
                val isDone = topic.topicId in completedSet
                LessonListRow(
                    indexLabel = "${topic.orderIndex}",
                    isDone = isDone,
                    badge = "${topic.levelTag} · ${topic.words.size} từ",
                    title = topic.title,
                    subtitle = topic.subtitle,
                    borderColor = borderColor,
                    darkTheme = darkTheme,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenVocabTopic(topic)
                    },
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Pillar 4: Bilingual Beginner Readings (0.0 -> 4.5 bridge)
            Text(
                text = "4. Đọc vỡ lòng song ngữ (Cầu nối Pre-IELTS)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bật/tắt dịch tiếng Việt từng câu, bấm loa nghe phát âm và chạm từ để tra nghĩa ngay",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            bilingualReadings.forEachIndexed { idx, story ->
                val isDone = story.storyId in completedSet
                LessonListRow(
                    indexLabel = "${idx + 1}",
                    isDone = isDone,
                    badge = "${story.levelTag} · ${story.questions.size} câu hỏi",
                    title = story.titleEn,
                    subtitle = story.titleVi,
                    borderColor = borderColor,
                    darkTheme = darkTheme,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenBilingualReading(story)
                    },
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LessonListRow(
    indexLabel: String,
    isDone: Boolean,
    badge: String,
    title: String,
    subtitle: String,
    borderColor: Color,
    darkTheme: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (isDone) AcademicPalette.Correct.copy(alpha = 0.45f) else borderColor,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isDone) AcademicPalette.Correct else AcademicPalette.emeraldTint(darkTheme),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isDone) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = indexLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isDone) "$badge · Đã hoàn thành" else badge,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDone) AcademicPalette.Correct else MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
