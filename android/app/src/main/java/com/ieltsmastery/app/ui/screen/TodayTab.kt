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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.DailyStepRecord
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.FoundationSummaryRecord
import uniffi.ielts_core.UserProfileRecord
import java.util.Calendar

@Composable
fun TodayTab(
    profile: UserProfileRecord?,
    stats: DashboardStats?,
    foundationSummary: FoundationSummaryRecord?,
    dailyPlan: List<DailyStepRecord>,
    darkTheme: Boolean,
    onStartDailyStep: (DailyStepRecord) -> Unit,
    onResetToBeginnerDay1: () -> Unit,
    onOpenReview: () -> Unit,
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

    val completedIds = foundationSummary?.completedLessonIds?.toSet().orEmpty()
    val streakDays = profile?.streakDays ?: 1
    val currentBand = profile?.currentBand ?: 2.0
    val dueCards = stats?.dueFsrsCount ?: 0

    // Calculate which days of the 14-day path are completed
    val doneFlags = dailyPlan.map { step ->
        step.completionKeys.any { key -> key in completedIds }
    }
    val completedDaysCount = doneFlags.count { it }
    val nextDayIndex = doneFlags.indexOfFirst { !it }
    val activeStep = if (nextDayIndex >= 0) dailyPlan[nextDayIndex] else dailyPlan.lastOrNull()
    val all14Done = dailyPlan.isNotEmpty() && nextDayIndex == -1
    val pathFraction = if (dailyPlan.isEmpty()) {
        0.05f
    } else {
        (completedDaysCount.toFloat() / dailyPlan.size).coerceIn(0.05f, 1f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Warm Simple Greeting + Streak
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
                    text = if (all14Done) {
                        "Bạn đã hoàn thành 14 ngày đầu tiên!"
                    } else {
                        "Mỗi ngày chỉ cần làm đúng 1 bài ngắn bên dưới"
                    },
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

        Spacer(modifier = Modifier.height(18.dp))

        // 2. UNMISTAKABLE SINGLE NEXT-ACTION HERO CARD (Zero choice paralysis!)
        if (activeStep != null) {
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
                        val badgeLabel = if (all14Done) {
                            "ĐÃ XONG 14 / 14 NGÀY"
                        } else {
                            "BẮT ĐẦU TẠI ĐÂY · NGÀY ${activeStep.dayNumber} / 14"
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.90f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "~${activeStep.durationMins} phút",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (all14Done) {
                            "Sẵn sàng bước sang luyện 4 kỹ năng IELTS!"
                        } else {
                            activeStep.title
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (all14Done) {
                            "Bạn đã nắm nền tảng phát âm, ngữ pháp và từ vựng căn bản. " +
                                "Hãy chuyển sang tab Luyện tập để thử sức từng kỹ năng."
                        } else {
                            activeStep.whyVi
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { pathFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.24f),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Đã hoàn thành $completedDaysCount / ${dailyPlan.size} ngày đầu tiên",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.84f),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            if (all14Done) {
                                onOpenPractice()
                            } else {
                                onStartDailyStep(activeStep)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = AcademicPalette.DeepEmerald,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        val cta = if (all14Done) {
                            "  Chuyển sang Luyện tập 4 kỹ năng"
                        } else {
                            "  Bắt đầu học Ngày ${activeStep.dayNumber} ngay"
                        }
                        Text(text = cta, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // If user previously selected Band >= 4.0, give them a friendly 1-tap reset to absolute beginner mode
        if (currentBand >= 4.0 && completedDaysCount == 0) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AcademicPalette.amberTint(darkTheme))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onResetToBeginnerDay1()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = AcademicPalette.WarmAmber,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bạn mới mất gốc? Đặt lại về mức 0.0",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Chạm vào đây để chuyển lộ trình về chế độ người mới bắt đầu.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 3. Compact Word Review Card (Plain Vietnamese, zero "FSRS-5" jargon!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpenReview()
                }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AcademicPalette.emeraldTint(darkTheme)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ôn lại từ vựng đã học",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (dueCards > 0) {
                        "Có $dueCards từ đến lúc ôn lại để nhớ lâu"
                    } else {
                        "Chưa có từ nào cần ôn hôm nay"
                    },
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

        Spacer(modifier = Modifier.height(22.dp))

        // 4. Step-by-Step 14-Day Guided Checklist (Answer to "what comes next?")
        Text(
            text = "Hành trình 14 ngày đầu tiên",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "Đi lần lượt từ Ngày 1 đến Ngày 14 — chạm bất kỳ ngày nào để mở bài học tương ứng",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))

        dailyPlan.forEachIndexed { idx, step ->
            val isDone = doneFlags.getOrElse(idx) { false }
            val isCurrent = idx == nextDayIndex
            DailyChecklistRow(
                step = step,
                isDone = isDone,
                isCurrent = isCurrent,
                borderColor = borderColor,
                darkTheme = darkTheme,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onStartDailyStep(step)
                },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onStartPlacementTest()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Không chắc trình độ? Làm bài kiểm tra nhanh 8 câu",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun DailyChecklistRow(
    step: DailyStepRecord,
    isDone: Boolean,
    isCurrent: Boolean,
    borderColor: Color,
    darkTheme: Boolean,
    onClick: () -> Unit,
) {
    val strokeColor = when {
        isCurrent -> MaterialTheme.colorScheme.primary
        isDone -> AcademicPalette.Correct.copy(alpha = 0.45f)
        else -> borderColor
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isCurrent) {
                    AcademicPalette.emeraldTint(darkTheme)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            )
            .border(
                width = if (isCurrent) 1.5.dp else 1.dp,
                color = strokeColor,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isDone -> AcademicPalette.Correct
                        isCurrent -> MaterialTheme.colorScheme.primary
                        else -> AcademicPalette.subtleSurface(darkTheme)
                    },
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
                    text = "${step.dayNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            val statusText = when {
                isDone -> "Ngày ${step.dayNumber} · ${step.shortLabel} · Đã xong"
                isCurrent -> "Ngày ${step.dayNumber} · ${step.shortLabel} · Học ngay hôm nay"
                else -> "Ngày ${step.dayNumber} · ${step.shortLabel} · ~${step.durationMins} phút"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    isDone -> AcademicPalette.Correct
                    isCurrent -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = step.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
