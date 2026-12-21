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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.FsrsCardRecord
import uniffi.ielts_core.FsrsReviewOutcome
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.MistakeLogRecord
import java.util.Locale

@Composable
fun ErrorFsrsTab(
    stats: DashboardStats?,
    dueCards: List<FsrsCardRecord>,
    mistakes: List<MistakeLogRecord>,
    installedPacks: List<InstalledPackRecord>,
    darkTheme: Boolean,
    onReviewCard: (String, Int, (FsrsReviewOutcome) -> Unit) -> Unit,
    onJumpToRoadmap: () -> Unit,
) {
    val view = LocalView.current
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight
    val currentCard = dueCards.firstOrNull()
    var isFlipped by remember(currentCard?.cardId) { mutableStateOf(false) }
    var lastOutcomeText by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Live FSRS-5 Spaced Repetition Review Deck
        Text(
            text = "ÔN TẬP FSRS-5 HÔM NAY (${stats?.dueFsrsCount ?: dueCards.size} THẺ ĐẾN HẠN)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (currentCard != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        isFlipped = !isFlipped
                    }
                    .padding(18.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isFlipped) "NGỮ CẢNH & LỊCH FSRS-5" else "CHẠM ĐỂ LẬT THẺ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val statLine = String.format(
                            Locale.US,
                            "S=%.1fd · D=%.1f · R%d",
                            currentCard.stability,
                            currentCard.difficulty,
                            currentCard.reps,
                        )
                        Text(
                            text = statLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = currentCard.termOrPattern,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    if (isFlipped) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = dividerColor)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = currentCard.contextSentence,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FsrsRatingPill("Again", AcademicPalette.Wrong, Modifier.weight(1f)) {
                                triggerReview(view, currentCard.cardId, 1, onReviewCard) { out ->
                                    lastOutcomeText = formatOutcome(out)
                                    isFlipped = false
                                }
                            }
                            FsrsRatingPill("Hard", AcademicPalette.OxfordNavy, Modifier.weight(1f)) {
                                triggerReview(view, currentCard.cardId, 2, onReviewCard) { out ->
                                    lastOutcomeText = formatOutcome(out)
                                    isFlipped = false
                                }
                            }
                            FsrsRatingPill("Good", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                                triggerReview(view, currentCard.cardId, 3, onReviewCard) { out ->
                                    lastOutcomeText = formatOutcome(out)
                                    isFlipped = false
                                }
                            }
                            FsrsRatingPill("Easy", AcademicPalette.Correct, Modifier.weight(1f)) {
                                triggerReview(view, currentCard.cardId, 4, onReviewCard) { out ->
                                    lastOutcomeText = formatOutcome(out)
                                    isFlipped = false
                                }
                            }
                        }
                    }
                }
            }
        } else {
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
                        text = if ((stats?.fsrsCardCount ?: 0) > 0) {
                            "Tuyệt vời! Bạn đã hoàn thành toàn bộ thẻ FSRS-5 đến hạn hôm nay."
                        } else {
                            "Chưa có thẻ FSRS nào. Hãy tải Content Pack hoặc chạm từ mới khi đọc bài."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (installedPacks.isEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onJumpToRoadmap,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Tải Content Pack ngay")
                        }
                    }
                }
            }
        }

        if (!lastOutcomeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = lastOutcomeText.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = AcademicPalette.Correct,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Live SQLite Counters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                title = "Tổng thẻ FSRS",
                value = "${stats?.fsrsCardCount ?: 0}",
                subtitle = "Đến hạn: ${stats?.dueFsrsCount ?: 0}",
                borderColor = dividerColor,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                title = "Smart Error Log",
                value = "${stats?.mistakeLogCount ?: 0}",
                subtitle = "Tự bơm vào FSRS",
                borderColor = dividerColor,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "SMART ERROR LOG (${mistakes.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (mistakes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Text(
                    text = "Chưa ghi nhận lỗi sai nào. Khi làm bài Reading ở tab 4 kỹ năng, " +
                        "mọi câu sai sẽ tự phân loại lỗi và bơm vào FSRS-5.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            mistakes.forEach { m ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Column {
                        Text(
                            text = "${m.skill.uppercase(Locale.US)} · ${m.errorCategory}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcademicPalette.Wrong,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Bạn điền: ${m.userAnswer}  →  Đáp án: ${m.correction}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (m.linkedFsrsId != null) {
                            Text(
                                text = "Đã gắn lịch ôn FSRS-5 (${m.linkedFsrsId})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun triggerReview(
    view: android.view.View,
    cardId: String,
    rating: Int,
    onReviewCard: (String, Int, (FsrsReviewOutcome) -> Unit) -> Unit,
    onDone: (FsrsReviewOutcome) -> Unit,
) {
    val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    view.performHapticFeedback(fb)
    onReviewCard(cardId, rating, onDone)
}

private fun formatOutcome(out: FsrsReviewOutcome): String {
    val nextText = if (out.nextIntervalDays <= 0.0) {
        "ôn lại sau 15 phút"
    } else {
        "hẹn ôn lại sau ${out.nextIntervalDays.toInt()} ngày"
    }
    val sText = String.format(Locale.US, "%.1f", out.card.stability)
    return "FSRS-5 đã cập nhật: $nextText (Stability=${sText}d, R=${out.retrievabilityPct}%)"
}

@Composable
private fun FsrsRatingPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    subtitle: String,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
