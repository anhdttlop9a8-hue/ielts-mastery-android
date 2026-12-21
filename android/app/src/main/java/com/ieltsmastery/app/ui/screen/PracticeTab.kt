package com.ieltsmastery.app.ui.screen

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import uniffi.ielts_core.CoreDiagnostics
import uniffi.ielts_core.ListeningSessionRecord
import uniffi.ielts_core.PracticeItemSummary
import uniffi.ielts_core.SpeakingCueCardRecord
import uniffi.ielts_core.WritingPromptRecord
import java.util.Locale

@Composable
fun PracticeTab(
    practiceItems: List<PracticeItemSummary>,
    listeningSessions: List<ListeningSessionRecord>,
    writingPrompts: List<WritingPromptRecord>,
    speakingTopics: List<SpeakingCueCardRecord>,
    darkTheme: Boolean,
    onOpenReadingItem: (String) -> Unit,
    onPrintReadingPdf: (String, String) -> Unit,
    onOpenListeningSession: (ListeningSessionRecord) -> Unit,
    onOpenWritingPrompt: (WritingPromptRecord) -> Unit,
    onOpenSpeakingTopic: (SpeakingCueCardRecord) -> Unit,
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
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    var listening by remember { mutableDoubleStateOf(7.0) }
    var reading by remember { mutableDoubleStateOf(7.0) }
    var writing by remember { mutableDoubleStateOf(6.5) }
    var speaking by remember { mutableDoubleStateOf(6.5) }
    var bandResult by remember { mutableStateOf<BandCalculationResult?>(null) }
    var diagnostics by remember { mutableStateOf<CoreDiagnostics?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Flagship Academic Reading Passages (Offline SQLite + Draggable Glass Sheet + A4 PDF)
        Text(
            text = "ACADEMIC READING · BÀI LUYỆN OFFLINE (${practiceItems.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (practiceItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(16.dp))
                    .padding(16.dp),
            ) {
                Column {
                    Text(
                        text = "Chưa có bài đọc offline nào trong SQLite. Vào tab Lộ trình tải " +
                            "Stage 1–3 Pack để luyện Reading & xuất PDF A4 ngay.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onJumpToRoadmap,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("Đi tới kho Content Packs")
                    }
                }
            }
        } else {
            practiceItems.forEach { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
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
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Band ${String.format(Locale.US, "%.1f", item.bandLevel)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val skillUpper = item.skill.uppercase(Locale.US)
                        Text(
                            text = "$skillUpper · ${item.questionCount} câu (QA Verified) · " +
                                "Highlight 3 màu + Bằng chứng",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onOpenReadingItem(item.itemId)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.weight(1.3f),
                            ) {
                                Text("Làm bài (Focus Mode)", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onPrintReadingPdf(item.itemId, item.title)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.9f),
                            ) {
                                Text("In PDF A4")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(modifier = Modifier.height(14.dp))

        // 2. Listening Multi-Accent (UK/US/AU/CA + Dictation + Shadowing)
        Text(
            text = "LISTENING · ĐA GIỌNG UK/US/AU/CA (${listeningSessions.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        listeningSessions.forEach { session ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Band ${String.format(Locale.US, "%.1f", session.bandLevel)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${session.accentMix} · ${session.segments.size} câu đồng bộ · " +
                            "Dictation & Shadowing",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenListeningSession(session)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Vào phòng nghe (Synced + Dictation)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(modifier = Modifier.height(14.dp))

        // 3. Writing Task 1 & Task 2 (Paragraph Builder + ML Kit OCR + 4-Criterion Grader)
        Text(
            text = "WRITING · TASK 1 & TASK 2 + ML KIT OCR (${writingPrompts.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        writingPrompts.forEach { prompt ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column {
                    Text(
                        text = prompt.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${prompt.taskType.replace('_', ' ')} · Tối thiểu ${prompt.minWords} từ · " +
                            "Gõ trực tiếp hoặc Chụp bài viết tay OCR",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenWritingPrompt(prompt)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Viết bài & Chấm 4 tiêu chí", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(modifier = Modifier.height(14.dp))

        // 4. Speaking Part 1-2-3 Simulator + Rust VAD Fluency Analysis
        Text(
            text = "SPEAKING · PART 1–2–3 + RUST VAD FLUENCY (${speakingTopics.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        speakingTopics.forEach { topic ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Band ${String.format(Locale.US, "%.1f", topic.bandTarget)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${topic.part.replace('_', ' ')} · Giám khảo ${topic.examinerAccent} · " +
                            "Prep ${topic.prepSeconds}s / Nói ${topic.speakSeconds}s · Ghi âm VAD",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenSpeakingTopic(topic)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Vào phòng Speaking (Cue Card + VAD)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(modifier = Modifier.height(14.dp))

        // 5. Official IELTS Band Calculator (Rust Core UniFFI)
        Text(
            text = "CÔNG CỤ CHẤM & LÀM TRÒN BAND CHUẨN IELTS (RUST CORE)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkillScoreStepper("L", listening, Modifier.weight(1f)) { d ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        listening = (listening + d).coerceIn(0.0, 9.0)
                    }
                    SkillScoreStepper("R", reading, Modifier.weight(1f)) { d ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        reading = (reading + d).coerceIn(0.0, 9.0)
                    }
                    SkillScoreStepper("W", writing, Modifier.weight(1f)) { d ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        writing = (writing + d).coerceIn(0.0, 9.0)
                    }
                    SkillScoreStepper("S", speaking, Modifier.weight(1f)) { d ->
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
                            outcome.onSuccess { (res, diag) ->
                                bandResult = res
                                diagnostics = diag
                                errorMessage = null
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Rust FFI call failed"
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Tính Band Overall qua Rust Core", style = MaterialTheme.typography.labelLarge)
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
                                text = "OVERALL BAND",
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
                            val avgText = String.format(Locale.US, "%.3f", res.rawAverage)
                            Text(
                                text = "CEFR ${res.cefrLevel} · Avg $avgText",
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
                    diagnostics?.let { diag ->
                        Text(
                            text = "libielts_core v${diag.crateVersion} · ${diag.targetArch}-${diag.targetOs}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillScoreStepper(
    label: String,
    score: Double,
    modifier: Modifier = Modifier,
    onDelta: (Double) -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = String.format(Locale.US, "%.1f", score),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StepTapButton("−") { onDelta(-0.5) }
            StepTapButton("+") { onDelta(0.5) }
        }
    }
}

@Composable
private fun StepTapButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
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
