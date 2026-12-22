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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.FoundationSummaryRecord
import uniffi.ielts_core.UserProfileRecord
import java.util.Calendar
import java.util.Locale

@Composable
fun TodayTab(
    profile: UserProfileRecord?,
    stats: DashboardStats?,
    foundationSummary: FoundationSummaryRecord?,
    darkTheme: Boolean,
    onOpenFoundation: () -> Unit,
    onContinueRoadmap: () -> Unit,
    onOpenFsrsReview: () -> Unit,
    onOpenPractice: () -> Unit,
    onStartPlacementTest: () -> Unit,
) {
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Chào buổi sáng"
            hour < 18 -> "Chào buổi chiều"
            else -> "Chào buổi tối"
        }
    }

    val currentBand = profile?.currentBand ?: 2.0
    val targetBand = profile?.targetBand ?: 6.5
    val streakDays = profile?.streakDays ?: 1
    val dueCards = stats?.dueFsrsCount ?: 0
    val totalCards = stats?.fsrsCardCount ?: 0
    val mistakeCount = stats?.mistakeLogCount ?: 0

    val stageInfo = when {
        currentBand < 4.0 -> "Chặng 1 · Nền tảng từ 0.0" to "Phát âm IPA, từ vựng cốt lõi & ngữ pháp căn bản"
        currentBand < 5.5 -> "Chặng 2 · Pre-IELTS" to "Cấu trúc 4 kỹ năng & đoạn văn chuẩn ngữ pháp"
        currentBand < 6.5 -> "Chặng 3 · Intermediate" to "Chiến thuật làm đề Reading, Listening & Writing"
        currentBand < 7.5 -> "Chặng 4 · Advanced" to "Paraphrase học thuật & phản biện chuyên sâu"
        else -> "Chặng 5 · Mastery" to "Tối ưu độ chính xác hướng tới 8.0+"
    }

    val paceLabel = when (profile?.effortTier) {
        "Light 30p" -> "30 phút / ngày"
        "Intense 3h+" -> "3 giờ+ / ngày"
        else -> "1.5 giờ / ngày"
    }

    val foundationPct = foundationSummary?.overallProgressPct ?: 0
    val isBeginnerStage = currentBand < 4.0
    val progressFraction = if (isBeginnerStage) {
        (foundationPct / 100f).coerceIn(0.05f, 1f)
    } else {
        ((currentBand / targetBand.coerceAtLeast(1.0)).toFloat()).coerceIn(0.08f, 1f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Clean Personal Greeting Header (Zero debug pills!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Học từng bước nhỏ, đều đặn mỗi ngày",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(AcademicPalette.amberTint(darkTheme))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = AcademicPalette.WarmAmber,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "$streakDays ngày",
                    style = MaterialTheme.typography.labelLarge,
                    color = AcademicPalette.WarmAmber,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 2. Hero Journey Card (Deep Emerald editorial centerpiece)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AcademicPalette.DeepEmerald)
                .padding(20.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stageInfo.first,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = paceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val bandRangeText = String.format(Locale.US, "Band %.1f → %.1f", currentBand, targetBand)
                Text(
                    text = bandRangeText,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBeginnerStage) {
                        "Tiến độ Chặng 1: $foundationPct% · " +
                            "IPA ${foundationSummary?.ipaMasteredCount ?: 0}/44 · " +
                            "Ngữ pháp ${foundationSummary?.grammarCompletedCount ?: 0}/6 · " +
                            "Từ vựng ${foundationSummary?.vocabCompletedCount ?: 0}/8"
                    } else {
                        stageInfo.second
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.24f),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        if (isBeginnerStage) onOpenFoundation() else onContinueRoadmap()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = AcademicPalette.DeepEmerald,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isBeginnerStage) {
                            "  Vào học Chặng 1 (IPA · Ngữ pháp · Từ vựng)"
                        } else {
                            "  Mở bài học trong Lộ trình"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 3. Today's 3-Step Daily Plan (Calm, ordered, beginner-friendly)
        Text(
            text = "Kế hoạch hôm nay",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Hoàn thành 3 bước ngắn để giữ đều nhịp tiến bộ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))

        DailyPlanStepCard(
            stepNumber = "1",
            title = if (isBeginnerStage) "Học Chặng 1 · Nền tảng từ 0.0" else "Học nền tảng theo Chặng",
            subtitle = if (isBeginnerStage) {
                "44 âm IPA, 6 bài Ngữ pháp mất gốc & 100 từ NGSL song ngữ"
            } else {
                "Xem bản đồ bài học theo đúng trình độ hiện tại của bạn"
            },
            durationLabel = "10 phút",
            borderColor = borderColor,
            darkTheme = darkTheme,
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                if (isBeginnerStage) onOpenFoundation() else onContinueRoadmap()
            },
        )

        Spacer(modifier = Modifier.height(10.dp))

        DailyPlanStepCard(
            stepNumber = "2",
            title = "Luyện tập 4 kỹ năng",
            subtitle = "Nghe, Đọc, Viết hoặc Nói với bài luyện ngắn vừa sức",
            durationLabel = "15 phút",
            borderColor = borderColor,
            darkTheme = darkTheme,
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onOpenPractice()
            },
        )

        Spacer(modifier = Modifier.height(10.dp))

        DailyPlanStepCard(
            stepNumber = "3",
            title = "Ôn lại từ vựng & lỗi sai",
            subtitle = if (dueCards > 0) {
                "Có $dueCards thẻ đang đến hạn ôn để nhớ lâu không quên"
            } else {
                "Mở sổ từ vựng & lỗi sai để củng cố kiến thức đã học"
            },
            durationLabel = "5 phút",
            borderColor = borderColor,
            darkTheme = darkTheme,
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onOpenFsrsReview()
            },
        )

        Spacer(modifier = Modifier.height(22.dp))

        // 4. Quick Tools (2 balanced side-by-side cards)
        Text(
            text = "Tiện ích học nhanh",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuickToolCard(
                icon = Icons.Rounded.AutoStories,
                title = "Từ vựng & Sổ lỗi",
                meta = "$totalCards thẻ · $mistakeCount lỗi",
                borderColor = borderColor,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f),
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenFsrsReview()
                },
            )
            QuickToolCard(
                icon = Icons.Rounded.FactCheck,
                title = "Kiểm tra trình độ",
                meta = "8 câu · 3 phút",
                borderColor = borderColor,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f),
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onStartPlacementTest()
                },
            )
        }
    }
}

@Composable
private fun DailyPlanStepCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    durationLabel: String,
    borderColor: Color,
    darkTheme: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(AcademicPalette.emeraldTint(darkTheme)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = durationLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun QuickToolCard(
    icon: ImageVector,
    title: String,
    meta: String,
    borderColor: Color,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AcademicPalette.emeraldTint(darkTheme)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = meta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
