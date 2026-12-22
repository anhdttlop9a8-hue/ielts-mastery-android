package com.ieltsmastery.app.ui.screen

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Print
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.audio.EnglishSpeechPlayer
import com.ieltsmastery.app.ui.glass.GlassTier
import com.ieltsmastery.app.ui.glass.LiquidGlassSurface
import com.ieltsmastery.app.ui.glass.liquidGlassBackdrop
import com.ieltsmastery.app.ui.theme.AcademicPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uniffi.ielts_core.ReadingAnswerInput
import uniffi.ielts_core.ReadingHighlightRecord
import uniffi.ielts_core.ReadingPassageDetail
import uniffi.ielts_core.ReadingQuestionGraded
import uniffi.ielts_core.ReadingQuestionRecord
import uniffi.ielts_core.ReadingSubmissionResult
import uniffi.ielts_core.lookupEnglishWord
import java.util.Locale

private data class WordSelection(
    val word: String,
    val sentence: String,
    val sentenceStart: Int,
    val sentenceEnd: Int,
)

@Composable
fun ReadingRoomScreen(
    detail: ReadingPassageDetail,
    initialHighlights: List<ReadingHighlightRecord>,
    tier: GlassTier,
    darkTheme: Boolean,
    onSaveHighlight: (Int, Int, String, String, (ReadingHighlightRecord) -> Unit) -> Unit,
    onSaveVocabToFsrs: (String, String, (String) -> Unit) -> Unit,
    onSubmitAnswers: (List<ReadingAnswerInput>, (ReadingSubmissionResult) -> Unit) -> Unit,
    onPrintPdf: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.toFloat()

    val speechPlayer = remember { EnglishSpeechPlayer(context) }
    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.release() }
    }

    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight
    val passageScroll = rememberScrollState()
    val sheetScroll = rememberScrollState()

    var remainingSeconds by remember { mutableIntStateOf(20 * 60) }
    var submission by remember { mutableStateOf<ReadingSubmissionResult?>(null) }
    LaunchedEffect(submission) {
        while (submission == null && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
    }

    var highlights by remember(detail.itemId) { mutableStateOf(initialHighlights) }
    var activePenColor by remember { mutableStateOf("yellow") }
    var selectedWord by remember { mutableStateOf<WordSelection?>(null) }
    var toastStatus by remember { mutableStateOf<String?>(null) }
    var activeEvidenceSpan by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val userAnswers = remember(detail.itemId) { mutableStateMapOf<String, String>() }
    var passageLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var passageTopPx by remember { mutableStateOf(0f) }

    // Draggable Glass Bottom Sheet height in dp (snaps smoothly with Spring Physics)
    val collapsedDp = 176f
    val halfDp = (screenHeightDp * 0.48f).coerceAtLeast(320f)
    val expandedDp = (screenHeightDp * 0.78f).coerceAtLeast(460f)
    val sheetHeightDp = remember { Animatable(halfDp) }
    var sheetBounds by remember { mutableStateOf(Rect.Zero) }
    var lightPos by remember { mutableStateOf(Offset(320f, 1200f)) }

    val annotatedPassage = remember(detail.passageText, highlights, activeEvidenceSpan, darkTheme) {
        buildAnnotatedString {
            append(detail.passageText)
            val len = detail.passageText.length
            highlights.forEach { hl ->
                val s = hl.startUtf16.coerceIn(0, len)
                val e = hl.endUtf16.coerceIn(s, len)
                if (e > s) {
                    val bg = resolveHighlightColor(hl.colorKey, darkTheme)
                    addStyle(SpanStyle(background = bg), s, e)
                }
            }
            activeEvidenceSpan?.let { (start, end) ->
                val s = start.coerceIn(0, len)
                val e = end.coerceIn(s, len)
                if (e > s) {
                    val evidenceBg = if (darkTheme) {
                        AcademicPalette.DeepEmeraldDark.copy(alpha = 0.55f)
                    } else {
                        AcademicPalette.DeepEmerald.copy(alpha = 0.24f)
                    }
                    addStyle(
                        SpanStyle(
                            background = evidenceBg,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        s,
                        e,
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Layer 2: Full-Screen Academic Paper Canvas (refracts through the Draggable Glass Sheet)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackdrop(
                    tier = tier,
                    glassRect = sheetBounds,
                    cornerRadius = 26.dp,
                    lightPosition = lightPos,
                    darkTheme = darkTheme,
                )
                .statusBarsPadding(),
        ) {
            // Focus Mode Top Bar (replaces Floating Bottom Nav)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExit) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Thoát phòng đọc",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                // 3-Color Highlight Pen Picker + Print/PDF A4 Action
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HighlightPenDot("yellow", AcademicPalette.HighlightYellow, activePenColor == "yellow") {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        activePenColor = "yellow"
                    }
                    HighlightPenDot("sky", AcademicPalette.HighlightSky, activePenColor == "sky") {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        activePenColor = "sky"
                    }
                    HighlightPenDot("rose", AcademicPalette.HighlightRose, activePenColor == "rose") {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        activePenColor = "rose"
                    }
                    IconButton(onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onPrintPdf()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = "Xuất PDF A4",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            HorizontalDivider(color = dividerColor)

            // Contextual 1-Tap Vietnamese Dictionary + Audio + Highlight Popover Strip
            val picked = selectedWord
            if (picked != null) {
                val dictInfo = remember(picked.word) { lookupEnglishWord(picked.word) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AcademicPalette.emeraldTint(darkTheme))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val header = if (dictInfo != null) {
                                "${dictInfo.word}  ${dictInfo.ipa}"
                            } else {
                                picked.word
                            }
                            Text(
                                text = header,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = dictInfo?.meaningVi ?: "Chạm lưu từ vào sổ ôn tập hoặc tô màu câu",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { speechPlayer.speak(picked.word, "en-GB", 0.94f) },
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
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactReadingAction("Tô màu câu") {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSaveHighlight(
                                picked.sentenceStart,
                                picked.sentenceEnd,
                                activePenColor,
                                "",
                            ) { saved ->
                                highlights = highlights.filterNot { it.highlightId == saved.highlightId } + saved
                                toastStatus = "Đã lưu phần tô màu."
                                selectedWord = null
                            }
                        }
                        CompactReadingAction("Lưu sổ từ vựng", isPrimary = true) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val termToSave = if (dictInfo != null) {
                                "${dictInfo.word} [${dictInfo.ipa}] — ${dictInfo.meaningVi}"
                            } else {
                                picked.word
                            }
                            onSaveVocabToFsrs(termToSave, picked.sentence) { msg ->
                                toastStatus = msg
                                selectedWord = null
                            }
                        }
                    }
                }
                HorizontalDivider(color = dividerColor)
            }

            if (!toastStatus.isNullOrBlank()) {
                Text(
                    text = toastStatus.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = AcademicPalette.Correct,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            // Academic Paper Reading Passage (pure paper, 1.7x line-height, 1-tap word/sentence lookup)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(passageScroll)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Text(
                    text = "ACADEMIC READING · BAND ${String.format(Locale.US, "%.1f", detail.bandLevel)} · " +
                        "${detail.wordCount} WORDS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = detail.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Chạm vào bất kỳ từ nào để tra ngữ cảnh, tô highlight 3 màu hoặc lưu vào FSRS-5.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = annotatedPassage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    onTextLayout = { passageLayout = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            passageTopPx = coords.boundsInRoot().top
                        }
                        .pointerInput(detail.passageText) {
                            detectTapGestures { offset ->
                                val layout = passageLayout ?: return@detectTapGestures
                                val idx = layout.getOffsetForPosition(offset)
                                extractWordAndSentence(detail.passageText, idx)?.let { sel ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedWord = sel
                                }
                            }
                        },
                )

                // Scroll clearance so the final paragraph reads clearly above the collapsed glass sheet
                Spacer(modifier = Modifier.height(340.dp))
            }
        }

        // Layer 1: Draggable Liquid Glass Bottom Sheet (Questions, Grading & Scroll-to-Evidence)
        LiquidGlassSurface(
            tier = tier,
            darkTheme = darkTheme,
            cornerRadius = 26.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 2.dp)
                .height(sheetHeightDp.value.dp)
                .onGloballyPositioned { coords ->
                    sheetBounds = coords.boundsInRoot()
                },
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Drag handle region
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(collapsedDp, halfDp, expandedDp) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    val cur = sheetHeightDp.value
                                    val target = listOf(collapsedDp, halfDp, expandedDp)
                                        .minByOrNull { kotlin.math.abs(it - cur) } ?: halfDp
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    scope.launch {
                                        sheetHeightDp.animateTo(
                                            targetValue = target,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        )
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val deltaDp = with(density) { (-dragAmount).toDp().value }
                                    val next = (sheetHeightDp.value + deltaDp)
                                        .coerceIn(collapsedDp - 16f, expandedDp + 16f)
                                    scope.launch { sheetHeightDp.snapTo(next) }
                                    lightPos = Offset(
                                        x = sheetBounds.left + change.position.x,
                                        y = sheetBounds.top,
                                    )
                                },
                            )
                        }
                        .padding(top = 10.dp, bottom = 8.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val sub = submission
                        Text(
                            text = if (sub == null) {
                                "Câu hỏi (${userAnswers.size}/${detail.questions.size})"
                            } else {
                                val band = String.format(Locale.US, "%.1f", sub.estimatedBand)
                                "Kết quả: ${sub.correctCount}/${sub.totalCount} · Band $band"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (sub != null) {
                                AcademicPalette.Correct
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                        )
                        Text(
                            text = "Kéo lên / xuống",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = dividerColor)

                // Questions / Graded Review List inside the Glass Sheet
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(sheetScroll)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    val gradedMap = submission?.results?.associateBy { it.questionId }.orEmpty()

                    detail.questions.forEachIndexed { idx, q ->
                        val graded = gradedMap[q.questionId]
                        QuestionCard(
                            index = idx + 1,
                            question = q,
                            currentAnswer = userAnswers[q.questionId].orEmpty(),
                            graded = graded,
                            borderColor = dividerColor,
                            onAnswerChange = { ans ->
                                if (submission == null) {
                                    userAnswers[q.questionId] = ans
                                }
                            },
                            onJumpToEvidence = { start, end ->
                                activeEvidenceSpan = start to end
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                scope.launch {
                                    // Collapse glass sheet & scroll passage right to the verbatim evidence quote
                                    launch {
                                        sheetHeightDp.animateTo(
                                            targetValue = collapsedDp,
                                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                        )
                                    }
                                    val layout = passageLayout
                                    if (layout != null && start in 0 until detail.passageText.length) {
                                        val box = layout.getBoundingBox(start)
                                        val scrollTarget = (box.top - 120f).coerceAtLeast(0f).toInt()
                                        passageScroll.animateScrollTo(scrollTarget)
                                    }
                                }
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    if (submission == null) {
                        Button(
                            onClick = {
                                val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    HapticFeedbackConstants.CONFIRM
                                } else {
                                    HapticFeedbackConstants.VIRTUAL_KEY
                                }
                                view.performHapticFeedback(fb)
                                val payload = detail.questions.map { q ->
                                    ReadingAnswerInput(
                                        questionId = q.questionId,
                                        userAnswer = userAnswers[q.questionId].orEmpty(),
                                    )
                                }
                                onSubmitAnswers(payload) { res ->
                                    submission = res
                                    if (res.loggedMistakesCount > 0) {
                                        toastStatus = "Đã tự động lưu ${res.loggedMistakesCount} câu sai " +
                                            "vào Sổ lỗi để ôn lại!"
                                    }
                                }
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
                            Text("Nộp bài & Chấm điểm", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    submission = null
                                    activeEvidenceSpan = null
                                    userAnswers.clear()
                                    remainingSeconds = 20 * 60
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Làm lại")
                            }
                            Button(
                                onClick = onPrintPdf,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.weight(1.2f),
                            ) {
                                Text("Xuất đề PDF A4")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(
    index: Int,
    question: ReadingQuestionRecord,
    currentAnswer: String,
    graded: ReadingQuestionGraded?,
    borderColor: Color,
    onAnswerChange: (String) -> Unit,
    onJumpToEvidence: (Int, Int) -> Unit,
) {
    val view = LocalView.current
    val strokeColor = when {
        graded == null -> borderColor
        graded.isCorrect -> AcademicPalette.Correct
        else -> AcademicPalette.Wrong
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
            .border(1.dp, strokeColor, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Q$index · ${question.questionType}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            question.wordLimit?.let { lim ->
                Text(
                    text = "Tối đa $lim từ",
                    style = MaterialTheme.typography.labelMedium,
                    color = AcademicPalette.Wrong,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = question.prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))

        val qt = question.questionType.uppercase(Locale.US)
        if (qt == "TFNG" || qt == "YNNG") {
            val choices = if (qt == "YNNG") listOf("YES", "NO", "NOT GIVEN") else listOf("TRUE", "FALSE", "NOT GIVEN")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                choices.forEach { opt ->
                    val selected = currentAnswer.equals(opt, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            )
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else borderColor,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable(enabled = graded == null) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onAnswerChange(opt)
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        } else if (qt == "MCQ" && question.options.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                question.options.forEach { opt ->
                    val key = opt.take(1)
                    val selected = currentAnswer.equals(key, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            )
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else borderColor,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable(enabled = graded == null) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onAnswerChange(key)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = currentAnswer,
                onValueChange = onAnswerChange,
                enabled = graded == null,
                singleLine = true,
                label = { Text("Nhập đáp án (chấp nhận Anh-Anh / Anh-Mỹ)") },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (graded != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (graded.isCorrect) {
                    "Chính xác (${graded.correctAnswer})"
                } else {
                    "Sai · Đáp án đúng: ${graded.correctAnswer} · ${graded.errorCategory}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (graded.isCorrect) AcademicPalette.Correct else AcademicPalette.Wrong,
            )
            if (graded.logicProof.isNotBlank()) {
                Text(
                    text = graded.logicProof,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = { onJumpToEvidence(graded.evidenceStartUtf16, graded.evidenceEndUtf16) },
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("Xem bằng chứng trong bài đọc")
            }
        }
    }
}

@Composable
private fun HighlightPenDot(
    colorKey: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
    )
}

@Composable
private fun CompactReadingAction(
    label: String,
    isPrimary: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isPrimary) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.background
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isPrimary) Color.White else MaterialTheme.colorScheme.onBackground,
        )
    }
}

private fun resolveHighlightColor(colorKey: String, darkTheme: Boolean): Color {
    val alpha = if (darkTheme) 0.36f else 0.72f
    return when (colorKey) {
        "sky" -> AcademicPalette.HighlightSky.copy(alpha = alpha)
        "rose" -> AcademicPalette.HighlightRose.copy(alpha = alpha)
        else -> AcademicPalette.HighlightYellow.copy(alpha = alpha)
    }
}

private fun extractWordAndSentence(text: String, offset: Int): WordSelection? {
    if (text.isEmpty() || offset !in text.indices) return null
    var wStart = offset
    while (wStart > 0 && (text[wStart - 1].isLetterOrDigit() || text[wStart - 1] == '-' || text[wStart - 1] == '\'')) {
        wStart--
    }
    var wEnd = offset
    while (wEnd < text.length && (text[wEnd].isLetterOrDigit() || text[wEnd] == '-' || text[wEnd] == '\'')) {
        wEnd++
    }
    val word = text.substring(wStart, wEnd).trim('-', '\'')
    if (word.length < 2) return null

    var sStart = wStart
    while (sStart > 0 && text[sStart - 1] !in charArrayOf('.', '!', '?', '\n')) {
        sStart--
    }
    while (sStart < text.length && text[sStart].isWhitespace()) {
        sStart++
    }
    var sEnd = wEnd
    while (sEnd < text.length && text[sEnd] !in charArrayOf('.', '!', '?', '\n')) {
        sEnd++
    }
    if (sEnd < text.length && text[sEnd] in charArrayOf('.', '!', '?')) {
        sEnd++
    }
    val sentence = text.substring(sStart, sEnd).trim()
    return WordSelection(word, sentence, sStart, sEnd)
}
