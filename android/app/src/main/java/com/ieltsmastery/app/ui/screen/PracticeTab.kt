package com.ieltsmastery.app.ui.screen

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.BandCalculationResult
import uniffi.ielts_core.BilingualReadingRecord
import uniffi.ielts_core.CoreDiagnostics
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.FsrsCardRecord
import uniffi.ielts_core.FsrsReviewOutcome
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.ListeningSessionRecord
import uniffi.ielts_core.MistakeLogRecord
import uniffi.ielts_core.PracticeItemSummary
import uniffi.ielts_core.SpeakingCueCardRecord
import uniffi.ielts_core.WritingPromptRecord
import java.util.Locale

enum class PracticeSection(val label: String) {
    READING("Đọc"),
    LISTENING("Nghe"),
    WRITING("Viết"),
    SPEAKING("Nói"),
    VOCAB_FSRS("Từ vựng"),
}

@Composable
fun PracticeTab(
    selectedSection: PracticeSection,
    onSelectSection: (PracticeSection) -> Unit,
    bilingualReadings: List<BilingualReadingRecord>,
    practiceItems: List<PracticeItemSummary>,
    listeningSessions: List<ListeningSessionRecord>,
    writingPrompts: List<WritingPromptRecord>,
    speakingTopics: List<SpeakingCueCardRecord>,
    stats: DashboardStats?,
    dueCards: List<FsrsCardRecord>,
    mistakes: List<MistakeLogRecord>,
    installedPacks: List<InstalledPackRecord>,
    darkTheme: Boolean,
    onOpenBilingualReading: (BilingualReadingRecord) -> Unit,
    onOpenReadingItem: (String) -> Unit,
    onPrintReadingPdf: (String, String) -> Unit,
    onOpenListeningSession: (ListeningSessionRecord) -> Unit,
    onOpenWritingPrompt: (WritingPromptRecord) -> Unit,
    onOpenSpeakingTopic: (SpeakingCueCardRecord) -> Unit,
    onReviewCard: (String, Int, (FsrsReviewOutcome) -> Unit) -> Unit,
    onJumpToRoadmap: () -> Unit,
    onComputeBand: (
        Double,
        Double,
        Double,
        Double,
        (Result<Pair<BandCalculationResult, CoreDiagnostics>>) -> Unit,
    ) -> Unit,
) {
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    var showCalculator by remember { mutableStateOf(false) }
    var listening by remember { mutableDoubleStateOf(6.5) }
    var reading by remember { mutableDoubleStateOf(6.5) }
    var writing by remember { mutableDoubleStateOf(6.0) }
    var speaking by remember { mutableDoubleStateOf(6.0) }
    var bandResult by remember { mutableStateOf<BandCalculationResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Clean Editorial Page Header
        Text(
            text = "Luyện tập",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Chọn từng kỹ năng gọn gàng để tập trung rèn luyện",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))

        // 2. Horizontal Skill Pill Selector (Replaces the old 12-button wall!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PracticeSection.entries.forEach { section ->
                val active = section == selectedSection
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        )
                        .border(
                            width = 1.dp,
                            color = if (active) MaterialTheme.colorScheme.primary else borderColor,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelectSection(section)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Focused Content for Selected Skill Only
        when (selectedSection) {
            PracticeSection.READING -> {
                if (bilingualReadings.isNotEmpty()) {
                    Text(
                        text = "Đọc vỡ lòng song ngữ (0.0 → 4.5)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    bilingualReadings.forEach { story ->
                        SkillItemCard(
                            badge = story.levelTag,
                            title = story.titleEn,
                            subtitle = "${story.titleVi} · Có dịch song ngữ & tra từ tiếng Việt",
                            borderColor = borderColor,
                            darkTheme = darkTheme,
                        ) {
                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onOpenBilingualReading(story)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Đọc song ngữ ngay", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Academic Reading IELTS (5.5 → 8.0)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (practiceItems.isEmpty()) {
                    EmptySkillCard(
                        title = "Chưa có bài đọc trên máy",
                        body = "Tải gói học liệu miễn phí trong mục Lộ trình " +
                            "để mở bài Đọc hiểu Offline và in đề PDF A4.",
                        buttonText = "Mở kho học liệu",
                        borderColor = borderColor,
                        onAction = onJumpToRoadmap,
                    )
                } else {
                    practiceItems.forEach { item ->
                        SkillItemCard(
                            badge = "Band ${String.format(Locale.US, "%.1f", item.bandLevel)}",
                            title = item.title,
                            subtitle = "${item.questionCount} câu hỏi · " +
                                "Highlight 3 màu & đối chiếu bằng chứng",
                            borderColor = borderColor,
                            darkTheme = darkTheme,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onOpenReadingItem(item.itemId)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier.weight(1.4f),
                                ) {
                                    Text("Làm bài đọc", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onPrintReadingPdf(item.itemId, item.title)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.9f),
                                ) {
                                    Text("In PDF")
                                }
                            }
                        }
                    }
                }
            }

            PracticeSection.LISTENING -> {
                listeningSessions.forEach { session ->
                    SkillItemCard(
                        badge = "Band ${String.format(Locale.US, "%.1f", session.bandLevel)}",
                        title = session.title,
                        subtitle = "${session.accentMix} · ${session.segments.size} câu đồng bộ · " +
                            "Chép chính tả & Nhại giọng",
                        borderColor = borderColor,
                        darkTheme = darkTheme,
                    ) {
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpenListeningSession(session)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Bắt đầu luyện nghe", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            PracticeSection.WRITING -> {
                writingPrompts.forEach { prompt ->
                    val typeLabel = if (prompt.taskType.contains("1")) "Writing Task 1" else "Writing Task 2"
                    SkillItemCard(
                        badge = "$typeLabel · ≥ ${prompt.minWords} từ",
                        title = prompt.title,
                        subtitle = "Gõ theo khung đoạn văn hoặc chụp ảnh bài viết tay để chấm 4 tiêu chí IELTS",
                        borderColor = borderColor,
                        darkTheme = darkTheme,
                    ) {
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpenWritingPrompt(prompt)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Viết bài & Chấm điểm", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            PracticeSection.SPEAKING -> {
                speakingTopics.forEach { topic ->
                    val partLabel = topic.part.replace('_', ' ')
                    SkillItemCard(
                        badge = "$partLabel · Band ${String.format(Locale.US, "%.1f", topic.bandTarget)}",
                        title = topic.title,
                        subtitle = "Chuẩn bị ${topic.prepSeconds}s · Nói ${topic.speakSeconds}s · " +
                            "Đo độ trôi chảy & khoảng ngập ngừng",
                        borderColor = borderColor,
                        darkTheme = darkTheme,
                    ) {
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpenSpeakingTopic(topic)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Luyện nói ngay", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            PracticeSection.VOCAB_FSRS -> {
                ErrorFsrsTab(
                    stats = stats,
                    dueCards = dueCards,
                    mistakes = mistakes,
                    installedPacks = installedPacks,
                    darkTheme = darkTheme,
                    onReviewCard = onReviewCard,
                    onJumpToRoadmap = onJumpToRoadmap,
                )
            }
        }

        // 4. Collapsible Clean IELTS Band Calculator (Collapsed by default so UI stays airy!)
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                .padding(16.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCalculator = !showCalculator },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Công cụ tính điểm Band IELTS",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Quy tắc làm tròn chuẩn 0.25 → 0.5, 0.75 → +1.0",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = if (showCalculator) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(visible = showCalculator) {
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SkillScoreStepper("Nghe", listening, darkTheme, Modifier.weight(1f)) { d ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                listening = (listening + d).coerceIn(0.0, 9.0)
                            }
                            SkillScoreStepper("Đọc", reading, darkTheme, Modifier.weight(1f)) { d ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                reading = (reading + d).coerceIn(0.0, 9.0)
                            }
                            SkillScoreStepper("Viết", writing, darkTheme, Modifier.weight(1f)) { d ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                writing = (writing + d).coerceIn(0.0, 9.0)
                            }
                            SkillScoreStepper("Nói", speaking, darkTheme, Modifier.weight(1f)) { d ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                speaking = (speaking + d).coerceIn(0.0, 9.0)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    HapticFeedbackConstants.CONFIRM
                                } else {
                                    HapticFeedbackConstants.VIRTUAL_KEY
                                }
                                view.performHapticFeedback(fb)
                                onComputeBand(listening, reading, writing, speaking) { outcome ->
                                    outcome.onSuccess { (res, _) ->
                                        bandResult = res
                                        errorMessage = null
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Không tính được điểm"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Tính điểm Overall", style = MaterialTheme.typography.labelLarge)
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AcademicPalette.Wrong,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        } else if (bandResult != null) {
                            val res = bandResult!!
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text(
                                        text = "Điểm Overall",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f", res.overallBand),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = AcademicPalette.Correct,
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 12.dp),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    val avgText = String.format(Locale.US, "%.2f", res.rawAverage)
                                    Text(
                                        text = "CEFR ${res.cefrLevel} · TB $avgText",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.End,
                                    )
                                    Text(
                                        text = res.stageLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillItemCard(
    badge: String,
    title: String,
    subtitle: String,
    borderColor: Color,
    darkTheme: Boolean,
    actions: @Composable () -> Unit,
) {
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
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AcademicPalette.emeraldTint(darkTheme))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            actions()
        }
    }
}

@Composable
private fun EmptySkillCard(
    title: String,
    body: String,
    buttonText: String,
    borderColor: Color,
    onAction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                ),
            ) {
                Text(buttonText)
            }
        }
    }
}

@Composable
private fun SkillScoreStepper(
    label: String,
    score: Double,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onDelta: (Double) -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AcademicPalette.subtleSurface(darkTheme))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = String.format(Locale.US, "%.1f", score),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StepTapButton("−", darkTheme) { onDelta(-0.5) }
            StepTapButton("+", darkTheme) { onDelta(0.5) }
        }
    }
}

@Composable
private fun StepTapButton(symbol: String, darkTheme: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AcademicPalette.emeraldTint(darkTheme))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
