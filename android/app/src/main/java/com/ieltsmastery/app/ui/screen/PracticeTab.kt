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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.delay
import uniffi.ielts_core.BandCalculationResult
import uniffi.ielts_core.CoreDiagnostics
import uniffi.ielts_core.PracticeItemSummary
import java.util.Locale

@Composable
fun PracticeTab(
    practiceItems: List<PracticeItemSummary>,
    isFocusMode: Boolean,
    darkTheme: Boolean,
    onToggleFocusMode: (Boolean) -> Unit,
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

    var remainingSeconds by remember(isFocusMode) { mutableIntStateOf(20 * 60) }
    LaunchedEffect(isFocusMode) {
        while (isFocusMode && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
    }

    var listening by remember { mutableDoubleStateOf(7.0) }
    var reading by remember { mutableDoubleStateOf(7.0) }
    var writing by remember { mutableDoubleStateOf(6.5) }
    var speaking by remember { mutableDoubleStateOf(6.5) }
    var bandResult by remember { mutableStateOf<BandCalculationResult?>(null) }
    var diagnostics by remember { mutableStateOf<CoreDiagnostics?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Focus Mode Bar (hides Floating Bottom Bar when active)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = if (isFocusMode) 1.5.dp else 1.dp,
                    color = if (isFocusMode) MaterialTheme.colorScheme.primary else dividerColor,
                    shape = RoundedCornerShape(18.dp),
                )
                .padding(16.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFocusMode) "FOCUS MODE ĐANG BẬT" else "CHẾ ĐỘ PHÒNG THI (FOCUS MODE)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val mins = remainingSeconds / 60
                        val secs = remainingSeconds % 60
                        val clock = String.format(Locale.US, "%02d:%02d", mins, secs)
                        Text(
                            text = if (isFocusMode) "Đếm ngược: $clock" else "Ẩn thanh điều hướng khi bấm giờ",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    if (isFocusMode) {
                        OutlinedButton(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onToggleFocusMode(false)
                            },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Thoát Focus")
                        }
                    } else {
                        Button(
                            onClick = {
                                val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    HapticFeedbackConstants.CONFIRM
                                } else {
                                    HapticFeedbackConstants.VIRTUAL_KEY
                                }
                                view.performHapticFeedback(fb)
                                onToggleFocusMode(true)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Bật Focus")
                        }
                    }
                }

                if (isFocusMode) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = dividerColor)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Academic Paper Canvas (Nền giấy chống mỏi mắt · line-height 1.7)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "For much of the twentieth century, municipal planners treated urban sound " +
                            "exclusively as an engineering nuisance to be measured in decibels and suppressed " +
                            "behind concrete barriers. Yet recent acoustic ecology research demonstrates that " +
                            "human comfort in dense cities depends less on absolute silence than on the " +
                            "proportion of natural and informational sounds embedded in daily environments.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Installed Offline Practice Items (loaded live from SQLite)
        Text(
            text = "BÀI LUYỆN OFFLINE ĐÃ TẢI (${practiceItems.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (practiceItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Text(
                    text = "Chưa có bài luyện offline nào. Vào tab \"Lộ trình\" tải " +
                        "Stage 1 Starter Pack để dùng offline ngay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            practiceItems.forEach { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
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
                                "Pack ${item.packId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(modifier = Modifier.height(14.dp))

        // Official IELTS Band Calculator (Rust Core UniFFI)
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
