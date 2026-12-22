package com.ieltsmastery.app.ui.screen

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import java.util.Locale

private data class StartLevelChoice(
    val title: String,
    val badge: String,
    val subtitle: String,
    val startingBand: Double,
    val icon: ImageVector,
)

private val START_LEVEL_CHOICES = listOf(
    StartLevelChoice(
        title = "Mất gốc / Mới bắt đầu",
        badge = "0.0 – 3.5 · Khuyên dùng",
        subtitle = "Học từ con số 0: bảng phát âm IPA, từ vựng cơ bản song ngữ và ngữ pháp dễ hiểu bằng tiếng Việt.",
        startingBand = 2.0,
        icon = Icons.Rounded.School,
    ),
    StartLevelChoice(
        title = "Có nền tiếng Anh cơ bản",
        badge = "4.0 – 5.5",
        subtitle = "Đã biết câu cơ bản, muốn làm quen cấu trúc bài thi IELTS và luyện đều 4 kỹ năng.",
        startingBand = 4.5,
        icon = Icons.Rounded.TrendingUp,
    ),
    StartLevelChoice(
        title = "Đã ôn IELTS, muốn tăng tốc",
        badge = "6.0 – 7.5",
        subtitle = "Tập trung chiến thuật làm đề chuyên sâu, từ vựng học thuật và tối ưu điểm mạnh/yếu.",
        startingBand = 6.0,
        icon = Icons.Rounded.Speed,
    ),
)

private data class PaceChoice(
    val key: String,
    val title: String,
    val subtitle: String,
)

private val PACE_CHOICES = listOf(
    PaceChoice(
        key = "Light 30p",
        title = "15 – 30 phút / ngày",
        subtitle = "Nhẹ nhàng cho người bận rộn, dễ duy trì thói quen lâu dài",
    ),
    PaceChoice(
        key = "Standard 1.5h",
        title = "1 – 1.5 giờ / ngày",
        subtitle = "Nhịp độ cân bằng nhất để tiến bộ rõ rệt sau mỗi tháng",
    ),
    PaceChoice(
        key = "Intense 3h+",
        title = "2 – 3 giờ+ / ngày",
        subtitle = "Chế độ tăng tốc dành cho mục tiêu thi sớm",
    ),
)

@Composable
fun OnboardingScreen(
    darkTheme: Boolean,
    onComplete: (currentBand: Double, targetBand: Double, effortTier: String, openPlacementAfter: Boolean) -> Unit,
) {
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    var step by remember { mutableIntStateOf(0) }
    var selectedLevelIndex by remember { mutableIntStateOf(0) }
    var selectedTargetBand by remember { mutableDoubleStateOf(6.5) }
    var selectedEffortTier by remember { mutableStateOf("Light 30p") }

    val chosenLevel = START_LEVEL_CHOICES[selectedLevelIndex]
    val stageName = when {
        chosenLevel.startingBand < 4.0 -> "Chặng 1 · Nền tảng cho người mất gốc (0.0 → 4.0)"
        chosenLevel.startingBand < 5.5 -> "Chặng 2 · Pre-IELTS làm quen 4 kỹ năng (4.0 → 5.5)"
        else -> "Chặng 3 · Chiến thuật bứt phá (5.5 → 6.5+)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 16.dp),
    ) {
        // Step progress indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "IELTS Mastery",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Bước ${step + 1} / 3",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = AcademicPalette.subtleSurface(darkTheme),
        )
        Spacer(modifier = Modifier.height(22.dp))

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            label = "onboardingStep",
        ) { activeStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                when (activeStep) {
                    0 -> {
                        Text(
                            text = "Bạn đang bắt đầu từ đâu?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Chọn mức gần nhất với hiện tại để ứng dụng sắp xếp " +
                                "bài học vừa sức, không gây ngợp.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        START_LEVEL_CHOICES.forEachIndexed { idx, choice ->
                            val selected = idx == selectedLevelIndex
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (selected) {
                                            AcademicPalette.emeraldTint(darkTheme)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else borderColor,
                                        shape = RoundedCornerShape(20.dp),
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedLevelIndex = idx
                                    }
                                    .padding(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    AcademicPalette.subtleSurface(darkTheme)
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = choice.icon,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = choice.badge,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = choice.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = choice.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Text(
                            text = "Mục tiêu & quỹ thời gian của bạn",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Bạn có thể điều chỉnh lại bất cứ lúc nào khi nhịp học thay đổi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "Mục tiêu Band IELTS",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val targets = listOf(5.5, 6.5, 7.5, 8.0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            targets.forEach { band ->
                                val active = selectedTargetBand == band
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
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
                                            shape = RoundedCornerShape(16.dp),
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            selectedTargetBand = band
                                        }
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f", band),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = "Thời gian bạn có thể học mỗi ngày",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PACE_CHOICES.forEach { pace ->
                            val active = selectedEffortTier == pace.key
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (active) {
                                            AcademicPalette.emeraldTint(darkTheme)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                    )
                                    .border(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else borderColor,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedEffortTier = pace.key
                                    }
                                    .padding(16.dp),
                            ) {
                                Column {
                                    Text(
                                        text = pace.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = pace.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(AcademicPalette.emeraldTint(darkTheme)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Lộ trình của bạn đã sẵn sàng",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Mỗi ngày bạn chỉ cần đi theo 3 bước ngắn gọn trên màn hình Hôm nay.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                                .padding(18.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SummaryItem(
                                    label = "Bắt đầu tại",
                                    value = stageName,
                                )
                                SummaryItem(
                                    label = "Mục tiêu",
                                    value = "Band ${String.format(Locale.US, "%.1f", selectedTargetBand)} IELTS",
                                )
                                SummaryItem(
                                    label = "Nhịp học mỗi ngày",
                                    value = PACE_CHOICES.first { it.key == selectedEffortTier }.title,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.8f)
                        .height(52.dp),
                ) {
                    Text("Quay lại")
                }
            }
            Button(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    if (step < 2) {
                        step += 1
                    } else {
                        onComplete(chosenLevel.startingBand, selectedTargetBand, selectedEffortTier, false)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp),
            ) {
                Text(
                    text = if (step < 2) "Tiếp tục" else "Vào màn hình học ngay",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        if (step == 0) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    onComplete(chosenLevel.startingBand, selectedTargetBand, selectedEffortTier, true)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Hoặc làm bài kiểm tra đầu vào nhanh (8 câu)")
            }
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}
