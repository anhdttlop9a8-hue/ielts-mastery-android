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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.audio.EnglishSpeechPlayer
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
    val context = LocalContext.current
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    val speechPlayer = remember { EnglishSpeechPlayer(context) }
    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.release() }
    }

    val currentCard = dueCards.firstOrNull()
    var isFlipped by remember(currentCard?.cardId) { mutableStateOf(false) }
    var lastOutcomeText by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Friendly Spaced Repetition Review Deck (Zero technical FSRS jargon!)
        Text(
            text = "Ôn lại để nhớ lâu (${stats?.dueFsrsCount ?: dueCards.size} thẻ cần ôn)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Chạm vào thẻ để xem nghĩa và ví dụ, sau đó tự đánh giá mức độ nhớ của bạn",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (currentCard != null) {
            val spokenWord = currentCard.termOrPattern
                .substringBefore('[')
                .substringBefore('—')
                .trim()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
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
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isFlipped) "Nghĩa & ví dụ sử dụng" else "Chạm vào thẻ để xem đáp án",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (spokenWord.isNotBlank() && !spokenWord.startsWith("[")) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(AcademicPalette.emeraldTint(darkTheme))
                                    .clickable { speechPlayer.speak(spokenWord, "en-GB", 0.92f) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Nghe từ",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = currentCard.termOrPattern,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    if (isFlipped) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = borderColor)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = currentCard.contextSentence,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Bạn nhớ thẻ này mức nào?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ReviewRatingPill("Quên rồi", AcademicPalette.Wrong, Modifier.weight(1f)) {
                                triggerReview(view, currentCard.cardId, 1, onReviewCard) { out ->
                                    lastOutcomeText = formatOutcome(out)
                                    isFlipped = false
                                }
                            }
                            ReviewRatingPill("Hơi khó", AcademicPalette.WarmAmber, Modifier.weight(1f)) {
                                triggerReview(view, currentCard.cardId, 2, onReviewCard) { out ->
                                    lastOutcomeText = formatOutcome(out)
                                    isFlipped = false
                                }
                            }
                            ReviewRatingPill("Nhớ ổn", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                                triggerReview(view, currentCard.cardId, 3, onReviewCard) { out ->
                                    lastOutcomeText = formatOutcome(out)
                                    isFlipped = false
                                }
                            }
                            ReviewRatingPill("Rất dễ", AcademicPalette.Correct, Modifier.weight(1f)) {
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
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Column {
                    Text(
                        text = if ((stats?.fsrsCardCount ?: 0) > 0) {
                            "Tuyệt vời! Bạn đã ôn xong toàn bộ từ cần nhớ hôm nay."
                        } else {
                            "Chưa có từ vựng nào trong sổ. Hãy học Ngày 3 ở màn Hôm nay " +
                                "hoặc chạm vào từ mới khi đọc bài để lưu lại nhé."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (installedPacks.isEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onJumpToRoadmap,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Xem lộ trình học")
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

        // 2. Clean 2-Card Overview Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                title = "Tổng số thẻ",
                value = "${stats?.fsrsCardCount ?: 0}",
                subtitle = "Cần ôn: ${stats?.dueFsrsCount ?: 0}",
                borderColor = borderColor,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                title = "Sổ lỗi sai",
                value = "${stats?.mistakeLogCount ?: 0}",
                subtitle = "Tự động lưu lại",
                borderColor = borderColor,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Các câu bạn từng làm sai (${mistakes.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (mistakes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Text(
                    text = "Chưa có lỗi sai nào được ghi lại. Khi làm bài đọc, " +
                        "những câu bạn trả lời chưa đúng sẽ tự động lưu ở đây để ôn lại.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            mistakes.forEach { m ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Text(
                            text = "${m.skill.uppercase(Locale.US)} · ${m.errorCategory}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcademicPalette.Wrong,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Bạn chọn: ${m.userAnswer}  →  Đáp án đúng: ${m.correction}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (m.linkedFsrsId != null) {
                            Text(
                                text = "Đã thêm vào lịch ôn lại tự động",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp),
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
        "nhắc bạn ôn lại sau 15 phút"
    } else {
        "hẹn nhắc ôn lại sau ${out.nextIntervalDays.toInt()} ngày"
    }
    return "Đã lưu! Ứng dụng sẽ $nextText."
}

@Composable
private fun ReviewRatingPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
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
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
