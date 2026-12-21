package com.ieltsmastery.app.ui.screen

import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ieltsmastery.app.ai.ByokWritingGrader
import com.ieltsmastery.app.ocr.HandwritingOcrEngine
import com.ieltsmastery.app.ui.theme.AcademicPalette
import kotlinx.coroutines.launch
import uniffi.ielts_core.WritingChartBar
import uniffi.ielts_core.WritingEvaluationResult
import uniffi.ielts_core.WritingPromptRecord
import java.io.File
import java.util.Locale

@Composable
fun WritingRoomScreen(
    prompt: WritingPromptRecord,
    grader: ByokWritingGrader,
    darkTheme: Boolean,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    var useParagraphBuilder by remember { mutableStateOf(true) }
    var introPara by remember(prompt.promptId) { mutableStateOf("") }
    var body1Para by remember(prompt.promptId) { mutableStateOf("") }
    var body2Para by remember(prompt.promptId) { mutableStateOf("") }
    var conclusionPara by remember(prompt.promptId) { mutableStateOf("") }
    var freeEssay by remember(prompt.promptId) { mutableStateOf("") }

    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var ocrStatus by remember { mutableStateOf<String?>(null) }
    var isGrading by remember { mutableStateOf(false) }
    var evaluation by remember { mutableStateOf<WritingEvaluationResult?>(null) }

    fun runOcr(uri: Uri) {
        scope.launch {
            ocrStatus = "Đang quét chữ viết tay bằng ML Kit OCR..."
            runCatching { HandwritingOcrEngine.recognizeFromUri(context, uri) }
                .onSuccess { text ->
                    if (text.isBlank()) {
                        ocrStatus = "ML Kit không nhận diện được chữ trong ảnh. Hãy chụp rõ nét hơn."
                    } else {
                        freeEssay = if (freeEssay.isBlank()) text else "$freeEssay\n\n$text"
                        useParagraphBuilder = false
                        ocrStatus = "ML Kit OCR thành công (${text.split(Regex("\\s+")).size} từ)!"
                    }
                }
                .onFailure { err ->
                    ocrStatus = "Lỗi OCR: ${err.message}"
                }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { ok ->
        val uri = pendingPhotoUri
        if (ok && uri != null) {
            runOcr(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            runOcr(uri)
        }
    }

    val combinedEssay = if (useParagraphBuilder) {
        listOf(introPara, body1Para, body2Para, conclusionPara)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
    } else {
        freeEssay.trim()
    }
    val wordCount = if (combinedEssay.isBlank()) 0 else combinedEssay.split(Regex("\\s+")).size
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Focus Mode Top Bar with live tabular-nums word count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExit) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Thoát Writing",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = prompt.taskType.replace('_', ' '),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "$wordCount / ${prompt.minWords} từ",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = if (wordCount >= prompt.minWords) {
                    AcademicPalette.Correct
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.padding(end = 12.dp),
            )
        }
        HorizontalDivider(color = dividerColor)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Text(
                text = prompt.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = prompt.instructions,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )

            // Crisp Vector Chart for Writing Task 1 (drawn natively from verified JSON data)
            if (prompt.chartBars.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                AcademicVectorBarChart(
                    title = prompt.chartTitle,
                    unit = prompt.chartUnit,
                    bars = prompt.chartBars,
                    borderColor = dividerColor,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Input Mode Switch + Handwritten Essay OCR Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ModeChip("Paragraph Builder", useParagraphBuilder, dividerColor, Modifier.weight(1f)) {
                    useParagraphBuilder = true
                }
                ModeChip("Tự do / OCR", !useParagraphBuilder, dividerColor, Modifier.weight(1f)) {
                    if (freeEssay.isBlank() && combinedEssay.isNotBlank()) {
                        freeEssay = combinedEssay
                    }
                    useParagraphBuilder = false
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val ocrDir = File(context.cacheDir, "ocr").apply { mkdirs() }
                        val photoFile = File(ocrDir, "essay_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            photoFile,
                        )
                        pendingPhotoUri = uri
                        cameraLauncher.launch(uri)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Text(" Chụp OCR")
                }
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null)
                    Text(" Ảnh OCR")
                }
            }

            if (!ocrStatus.isNullOrBlank()) {
                Text(
                    text = ocrStatus.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (useParagraphBuilder) {
                OutlinedTextField(
                    value = introPara,
                    onValueChange = { introPara = it },
                    label = { Text("1. Introduction (Paraphrase đề bài)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = body1Para,
                    onValueChange = { body1Para = it },
                    label = { Text("2. Overview / Body 1") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = body2Para,
                    onValueChange = { body2Para = it },
                    label = { Text("3. Body 2 (Dẫn chứng & đối chiếu)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = conclusionPara,
                    onValueChange = { conclusionPara = it },
                    label = { Text("4. Conclusion / Summary") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = freeEssay,
                    onValueChange = { freeEssay = it },
                    label = { Text("Bài viết đầy đủ (hỗ trợ bàn phím Bluetooth & ML Kit OCR)") },
                    minLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.VIRTUAL_KEY
                    }
                    view.performHapticFeedback(fb)
                    scope.launch {
                        isGrading = true
                        evaluation = grader.evaluateEssay(prompt, combinedEssay)
                        isGrading = false
                    }
                },
                enabled = !isGrading && combinedEssay.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                val label = when {
                    isGrading -> "Đang chấm theo 4 tiêu chí IELTS..."
                    grader.hasByokKey() -> "Chấm 4 tiêu chí bằng BYOK AI (JSON Verified)"
                    else -> "Chấm 4 tiêu chí Offline (Rust Analyzer)"
                }
                Text(label, style = MaterialTheme.typography.labelLarge)
            }

            evaluation?.let { res ->
                Spacer(modifier = Modifier.height(16.dp))
                WritingResultCard(res = res, borderColor = dividerColor)
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun AcademicVectorBarChart(
    title: String,
    unit: String,
    bars: List<WritingChartBar>,
    borderColor: Color,
) {
    val maxVal = (bars.maxOfOrNull { it.value } ?: 100.0).coerceAtLeast(1.0)
    val barColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(10.dp))
        bars.forEach { bar ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(0.28f),
                )
                Canvas(
                    modifier = Modifier
                        .weight(0.54f)
                        .height(16.dp),
                ) {
                    val frac = (bar.value / maxVal).toFloat().coerceIn(0f, 1f)
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.14f),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset.Zero,
                        size = Size(size.width * frac, size.height),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                }
                Text(
                    text = String.format(Locale.US, " %.0f%s", bar.value, unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(0.18f),
                )
            }
        }
    }
}

@Composable
private fun WritingResultCard(
    res: WritingEvaluationResult,
    borderColor: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(
            text = res.mode,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = "Band ${String.format(Locale.US, "%.1f", res.overallBand)}",
                style = MaterialTheme.typography.displaySmall,
                color = AcademicPalette.Correct,
            )
            Text(
                text = "${res.wordCount} từ",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CriterionPill("TA/TR", res.taskScore, Modifier.weight(1f))
            CriterionPill("CC", res.coherenceScore, Modifier.weight(1f))
            CriterionPill("LR", res.lexicalScore, Modifier.weight(1f))
            CriterionPill("GRA", res.grammarScore, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = res.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        if (res.errorSpans.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "LỖI CẦN SỬA (${res.errorSpans.size})",
                style = MaterialTheme.typography.labelMedium,
                color = AcademicPalette.Wrong,
            )
            res.errorSpans.forEach { err ->
                Text(
                    text = "• [${err.errorType}] \"${err.quote}\" — ${err.explanation}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        if (res.bandUpgrades.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = borderColor)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "NÂNG CẤP CÂU (BAND 7.0 & 8.0)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            res.bandUpgrades.forEach { up ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Gốc: ${up.originalSentence}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Band 7.0: ${up.band7Rewrite}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Band 8.0: ${up.band8Rewrite}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AcademicPalette.Correct,
                )
            }
        }
    }
}

@Composable
private fun CriterionPill(label: String, score: Double, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = String.format(Locale.US, "%.1f", score),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    active: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (active) MaterialTheme.colorScheme.primary else borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
        )
    }
}
