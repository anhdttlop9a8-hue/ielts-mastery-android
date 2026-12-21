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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.PlacementAnswerInput
import uniffi.ielts_core.PlacementQuestionRecord
import uniffi.ielts_core.PlacementResultRecord
import java.util.Locale

@Composable
fun PlacementTestScreen(
    questions: List<PlacementQuestionRecord>,
    darkTheme: Boolean,
    onSubmitPlacement: (List<PlacementAnswerInput>, (PlacementResultRecord) -> Unit) -> Unit,
    onExit: () -> Unit,
) {
    val view = LocalView.current
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight
    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
    var currentIndex by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<PlacementResultRecord?>(null) }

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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, dividerColor, RoundedCornerShape(10.dp))
                    .clickable(onClick = onExit)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "← Thoát",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "PLACEMENT TEST · 0.0 → 8.0",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        HorizontalDivider(color = dividerColor)

        val finalRes = result
        if (finalRes != null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.5.dp, AcademicPalette.Correct, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Column {
                        Text(
                            text = "KẾT QUẢ CHẨN ĐOÁN ĐẦU VÀO",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcademicPalette.Correct,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Band ${String.format(Locale.US, "%.1f", finalRes.diagnosedBand)} · " +
                                "CEFR ${finalRes.cefrLevel}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = finalRes.stageLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = finalRes.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onExit,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Áp dụng vào Lộ trình 5 Chặng")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "GIẢI THÍCH CHI TIẾT (${finalRes.correctCount}/${finalRes.totalCount} ĐÚNG)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                questions.forEachIndexed { idx, q ->
                    val chosen = selectedAnswers[q.questionId]
                    val isRight = chosen == q.correctIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (isRight) AcademicPalette.Correct else AcademicPalette.Wrong,
                                RoundedCornerShape(14.dp),
                            )
                            .padding(12.dp),
                    ) {
                        Column {
                            Text(
                                text = "Câu ${idx + 1} · ${q.skill} · ${if (isRight) "ĐÚNG" else "SAI"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isRight) AcademicPalette.Correct else AcademicPalette.Wrong,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = q.prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val correctText = q.options.getOrElse(q.correctIndex) { "" }
                            Text(
                                text = "Đáp án: $correctText",
                                style = MaterialTheme.typography.labelLarge,
                                color = AcademicPalette.Correct,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            return
        }

        val currentQuestion = questions.getOrNull(currentIndex)
        if (currentQuestion == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Chưa tải được bộ câu hỏi Placement Test.")
            }
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Chặng ${currentQuestion.stageLevel} · ${currentQuestion.skill}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Câu ${currentIndex + 1} / ${questions.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / questions.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (currentQuestion.passageSnippet.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = currentQuestion.passageSnippet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(
                text = currentQuestion.prompt,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(12.dp))

            val chosenIdx = selectedAnswers[currentQuestion.questionId]
            currentQuestion.options.forEachIndexed { idx, opt ->
                val selected = chosenIdx == idx
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else dividerColor,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            selectedAnswers[currentQuestion.questionId] = idx
                        }
                        .padding(14.dp),
                ) {
                    Text(
                        text = "${('A' + idx)}. $opt",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (currentIndex > 0) {
                    OutlinedButton(
                        onClick = { currentIndex -= 1 },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Câu trước")
                    }
                }
                val isLast = currentIndex == questions.lastIndex
                Button(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        if (isLast) {
                            val inputs = questions.map { q ->
                                PlacementAnswerInput(
                                    questionId = q.questionId,
                                    selectedIndex = selectedAnswers[q.questionId] ?: -1,
                                )
                            }
                            onSubmitPlacement(inputs) { res -> result = res }
                        } else {
                            currentIndex += 1
                        }
                    },
                    enabled = chosenIdx != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.weight(1.4f),
                ) {
                    Text(
                        text = if (isLast) "Chấm điểm & Mở khóa Lộ trình" else "Câu tiếp theo →",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
