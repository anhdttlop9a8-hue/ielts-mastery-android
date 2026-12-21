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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
    TRANSCRIPT("Transcript đồng bộ"),
    DICTATION("Dictation"),
    SHADOWING("Shadowing"),
}

@Composable
fun ListeningRoomScreen(
    session: ListeningSessionRecord,
    tier: GlassTier,
    darkTheme: Boolean,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    val player = remember { MultiAccentListeningPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    LaunchedEffect(session.itemId) {
        player.loadSession(session.audioUrl, session.segments)
    }

    val isPlaying by player.isPlaying.collectAsState()
    val activeIdx by player.activeSegmentIndex.collectAsState()
    val engineLabel by player.engineLabel.collectAsState()

    var mode by remember { mutableStateOf(ListeningMode.TRANSCRIPT) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var dictationInput by remember(activeIdx) { mutableStateOf("") }
    var dictationResult by remember(activeIdx) { mutableStateOf<DictationGradeResult?>(null) }
    var showDistractorBadges by remember { mutableStateOf(false) }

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
            // Focus Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(onClick = {
                        player.stop()
                        onExit()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Thoát Listening",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Column {
                        Text(
                            text = "LISTENING · ${session.accentMix}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = engineLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(color = dividerColor)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Mode Switcher: Transcript | Dictation | Shadowing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ListeningMode.entries.forEach { m ->
                        val active = m == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                )
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else dividerColor,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    mode = m
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Chạm câu bất kỳ để nhảy đúng giây:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { showDistractorBadges = !showDistractorBadges },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(if (showDistractorBadges) "Ẩn bẫy" else "Hiện bẫy IELTS")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        session.segments.forEachIndexed { idx, seg ->
                            val isCurrent = idx == activeIdx
                            val secText = String.format(Locale.US, "%.1fs", seg.startMs / 1000.0)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                    )
                                    .border(
                                        width = if (isCurrent) 1.5.dp else 1.dp,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else dividerColor,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        player.playFromSegment(idx, session.audioUrl.isNotBlank())
                                    }
                                    .padding(12.dp),
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${seg.speaker} · ${seg.accent}",
                                            style = MaterialTheme.typography.labelMedium,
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
                                    if (showDistractorBadges && seg.isDistractor) {
                                        Text(
                                            text = "BẪY NHIỄU IELTS (Distractor): ${seg.keyCue}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AcademicPalette.Wrong,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = dividerColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "CÂU HỎI NGHE HIỂU (${session.questions.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        session.questions.forEachIndexed { qIdx, q ->
                            val ans = answers[q.questionId].orEmpty()
                            val correct = checkedQuestions &&
                                q.answer.split('|').any { it.trim().equals(ans.trim(), ignoreCase = true) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        when {
                                            !checkedQuestions -> dividerColor
                                            correct -> AcademicPalette.Correct
                                            else -> AcademicPalette.Wrong
                                        },
                                        RoundedCornerShape(14.dp),
                                    )
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = "Q${qIdx + 1}. ${q.prompt}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = ans,
                                    onValueChange = { answers[q.questionId] = it },
                                    singleLine = true,
                                    label = { Text("Đáp án của bạn") },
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
                            onClick = { checkedQuestions = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Kiểm tra đáp án Listening")
                        }
                    }

                    ListeningMode.DICTATION -> {
                        val seg = session.segments.getOrNull(activeIdx)
                        if (seg != null) {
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
                                        text = "CHÉP CHÍNH TẢ · CÂU ${activeIdx + 1}/" +
                                            "${session.segments.size} (${seg.accent})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                player.playFromSegment(activeIdx, session.audioUrl.isNotBlank())
                                            },
                                            shape = RoundedCornerShape(10.dp),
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
                                                shape = RoundedCornerShape(10.dp),
                                            ) {
                                                Text("Câu kế tiếp")
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = dictationInput,
                                        onValueChange = { dictationInput = it },
                                        label = { Text("Gõ lại chính xác câu bạn nghe được") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            dictationResult = gradeDictationSegment(seg.text, dictationInput)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Chấm chính tả từng từ (Rust LCS)")
                                    }
                                    dictationResult?.let { res ->
                                        Spacer(modifier = Modifier.height(10.dp))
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                    .padding(16.dp),
                            ) {
                                Column {
                                    Text(
                                        text = "SHADOWING LOOP · ${seg.speaker} (${seg.accent})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Chế độ lặp tự động từng câu giúp bạn nhại ngữ điệu " +
                                            "và nối âm ngay theo giọng chuẩn.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = seg.text,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (isPlaying) {
                                                    player.stop()
                                                } else {
                                                    player.playFromSegment(activeIdx, session.audioUrl.isNotBlank())
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = Color.White,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(if (isPlaying) "Dừng lặp" else "Bắt đầu lặp Shadowing")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val next = (activeIdx + 1) % session.segments.size
                                                player.playFromSegment(next, session.audioUrl.isNotBlank())
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Text("Câu sau")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(140.dp))
            }
        }

        // Layer 1: Floating Liquid Glass Mini Audio Player
        LiquidGlassSurface(
            tier = tier,
            darkTheme = darkTheme,
            cornerRadius = 24.dp,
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
                    shape = RoundedCornerShape(12.dp),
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

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    speeds.forEach { spd ->
                        val active = kotlin.math.abs(speed - spd) < 0.01f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    speed = spd
                                    player.setPlaybackSpeed(spd)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${spd}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
        }
    }
}
