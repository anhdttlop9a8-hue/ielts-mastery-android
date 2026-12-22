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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.audio.MultiAccentListeningPlayer
import com.ieltsmastery.app.ui.glass.GlassTier
import com.ieltsmastery.app.ui.glass.LiquidGlassSurface
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.DictationGradeResult
import uniffi.ielts_core.ListeningSessionRecord
import uniffi.ielts_core.gradeDictationSegment
import java.util.Locale

private enum class ListeningMode(val label: String) {
    TRANSCRIPT("Hội thoại"),
    DICTATION("Chép chính tả"),
    SHADOWING("Nhại giọng"),
}

@Composable
fun ListeningRoomScreen(
    session: ListeningSessionRecord,
    tier: GlassTier,
    darkTheme: Boolean,
    onCompleted: (() -> Unit)? = null,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)

    val player = remember { MultiAccentListeningPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    LaunchedEffect(session.itemId) {
        player.loadSession(session.audioUrl, session.segments)
    }

    val isPlaying by player.isPlaying.collectAsState()
    val activeIdx by player.activeSegmentIndex.collectAsState()

    var mode by remember { mutableStateOf(ListeningMode.TRANSCRIPT) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var dictationInput by remember(activeIdx) { mutableStateOf("") }
    var dictationResult by remember(activeIdx) { mutableStateOf<DictationGradeResult?>(null) }
    var showVietnamese by remember(session.itemId) { mutableStateOf(session.bandLevel < 4.5) }
    var showDistractorBadges by remember(session.itemId) { mutableStateOf(false) }

    val answers = remember(session.itemId) { mutableStateMapOf<String, String>() }
    var checkedQuestions by remember(session.itemId) { mutableStateOf(false) }

    LaunchedEffect(mode) {
        player.setLoopSingleSegment(mode == ListeningMode.SHADOWING)
    }

    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
    val scroll = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Clean v2.0 Focus Top Bar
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
                        .clickable {
                            player.stop()
                            onExit()
                        },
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
                    val bandLabel = String.format(Locale.US, "Band %.1f", session.bandLevel)
                    Text(
                        text = "$bandLabel · ${session.accentMix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            HorizontalDivider(color = borderColor)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                // Crisp 3-Tab Mode Switcher (Never truncates!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ListeningMode.entries.forEach { m ->
                        val active = m == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                )
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else borderColor,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    mode = m
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (mode) {
                    ListeningMode.TRANSCRIPT -> {
                        // Clean 2-pill toggle row (zero awkward wrapping!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ToggleChip(
                                label = if (showVietnamese) "Đang hiện dịch Việt" else "Hiện dịch Việt",
                                active = showVietnamese,
                                borderColor = borderColor,
                                darkTheme = darkTheme,
                                modifier = Modifier.weight(1f),
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                showVietnamese = !showVietnamese
                            }
                            ToggleChip(
                                label = if (showDistractorBadges) "Đang hiện bẫy" else "Hiện bẫy IELTS",
                                active = showDistractorBadges,
                                borderColor = borderColor,
                                darkTheme = darkTheme,
                                modifier = Modifier.weight(1f),
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                showDistractorBadges = !showDistractorBadges
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Chạm vào câu bất kỳ để nghe phát âm đúng câu đó",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        session.segments.forEachIndexed { idx, seg ->
                            val isCurrent = idx == activeIdx
                            val secText = String.format(Locale.US, "%.1fs", seg.startMs / 1000.0)
                            Box(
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
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else borderColor,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        player.playFromSegment(idx, session.audioUrl.isNotBlank())
                                    }
                                    .padding(14.dp),
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = seg.speaker,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = secText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = seg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    if (showVietnamese && seg.translationVi.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = seg.translationVi,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (showDistractorBadges && seg.isDistractor) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Bẫy nhiễu IELTS: ${seg.keyCue}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AcademicPalette.Wrong,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = borderColor)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Câu hỏi nghe hiểu (${session.questions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        session.questions.forEachIndexed { qIdx, q ->
                            val ans = answers[q.questionId].orEmpty()
                            val correct = checkedQuestions &&
                                q.answer.split('|').any { it.trim().equals(ans.trim(), ignoreCase = true) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        when {
                                            !checkedQuestions -> borderColor
                                            correct -> AcademicPalette.Correct
                                            else -> AcademicPalette.Wrong
                                        },
                                        RoundedCornerShape(18.dp),
                                    )
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = "Câu ${qIdx + 1}. ${q.prompt}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = ans,
                                    onValueChange = { answers[q.questionId] = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    label = { Text("Nhập đáp án của bạn") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (checkedQuestions) {
                                    Text(
                                        text = if (correct) {
                                            "Chính xác!"
                                        } else {
                                            "Đáp án chuẩn: ${q.answer.substringBefore('|')}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (correct) AcademicPalette.Correct else AcademicPalette.Wrong,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                checkedQuestions = true
                                onCompleted?.invoke()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("Kiểm tra đáp án")
                        }
                    }

                    ListeningMode.DICTATION -> {
                        val seg = session.segments.getOrNull(activeIdx)
                        if (seg != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                            ) {
                                Column {
                                    Text(
                                        text = "Chép chính tả · Câu ${activeIdx + 1} / ${session.segments.size}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                player.playFromSegment(activeIdx, session.audioUrl.isNotBlank())
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = Color.White,
                                            ),
                                        ) {
                                            Text("Nghe câu này")
                                        }
                                        if (activeIdx + 1 < session.segments.size) {
                                            OutlinedButton(
                                                onClick = {
                                                    player.playFromSegment(activeIdx + 1, session.audioUrl.isNotBlank())
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Text("Câu kế tiếp")
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = dictationInput,
                                        onValueChange = { dictationInput = it },
                                        label = { Text("Gõ lại chính xác câu bạn nghe được") },
                                        minLines = 3,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            dictationResult = gradeDictationSegment(seg.text, dictationInput)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text("Chấm chính tả từng từ")
                                    }
                                    dictationResult?.let { res ->
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "Độ chính xác: ${res.accuracyPct}% " +
                                                "(${res.matchedWords}/${res.totalWords} từ)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (res.isPassed) {
                                                AcademicPalette.Correct
                                            } else {
                                                AcademicPalette.Wrong
                                            },
                                        )
                                        if (res.missedWords.isNotEmpty()) {
                                            Text(
                                                text = "Từ bị thiếu: ${res.missedWords.joinToString(", ")}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = AcademicPalette.Wrong,
                                            )
                                        }
                                        Text(
                                            text = "Bản gốc: ${seg.text}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ListeningMode.SHADOWING -> {
                        val seg = session.segments.getOrNull(activeIdx)
                        if (seg != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                                    .padding(18.dp),
                            ) {
                                Column {
                                    Text(
                                        text = "Nhại giọng lặp tự động · ${seg.speaker}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Nghe và đọc đuổi theo đúng ngữ điệu, nối âm và nhịp ngắt của câu mẫu.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = seg.text,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    if (seg.translationVi.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = seg.translationVi,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (isPlaying) {
                                                    player.stop()
                                                } else {
                                                    player.playFromSegment(activeIdx, session.audioUrl.isNotBlank())
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = Color.White,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(if (isPlaying) "Dừng lặp" else "Bắt đầu lặp")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val next = (activeIdx + 1) % session.segments.size
                                                player.playFromSegment(next, session.audioUrl.isNotBlank())
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Text("Câu sau")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Generous clearance so bottom mini-player never overlaps content
                Spacer(modifier = Modifier.height(160.dp))
            }
        }

        // Bottom atmospheric fade behind mini-player
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.0f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
                        ),
                    ),
                ),
        )

        // Floating Liquid Glass Mini Audio Player
        LiquidGlassSurface(
            tier = tier,
            darkTheme = darkTheme,
            cornerRadius = 26.dp,
            usesBackdropShader = false,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        if (isPlaying) {
                            player.stop()
                        } else {
                            player.playFromSegment(activeIdx, session.audioUrl.isNotBlank())
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                    )
                    Text(if (isPlaying) " Dừng" else " Phát")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    speeds.forEach { spd ->
                        val active = kotlin.math.abs(speed - spd) < 0.01f
                        val spdLabel = if (spd == 1.0f || spd == 1.5f) {
                            String.format(Locale.US, "%.1fx", spd)
                        } else {
                            String.format(Locale.US, "%.2fx", spd)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        AcademicPalette.subtleSurface(darkTheme)
                                    },
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    speed = spd
                                    player.setPlaybackSpeed(spd)
                                }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = spdLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleChip(
    label: String,
    active: Boolean,
    borderColor: Color,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) AcademicPalette.emeraldTint(darkTheme) else MaterialTheme.colorScheme.surface,
            )
            .border(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary else borderColor,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}
