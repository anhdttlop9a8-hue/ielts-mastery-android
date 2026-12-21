package com.ieltsmastery.app.ui.screen

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.glass.GlassTier
import com.ieltsmastery.app.ui.glass.GlassTierResolver
import com.ieltsmastery.app.ui.glass.LiquidGlassSurface
import com.ieltsmastery.app.ui.glass.liquidGlassBackdrop
import com.ieltsmastery.app.ui.theme.AcademicPalette
import kotlinx.coroutines.launch
import uniffi.ielts_core.BandCalculationResult
import uniffi.ielts_core.CoreDiagnostics
import uniffi.ielts_core.calculateOverallBand
import uniffi.ielts_core.coreDiagnostics
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VerticalSliceScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val detectedTier = remember { GlassTierResolver.detect(context) }
    var tierOverride by remember { mutableStateOf<GlassTier?>(null) }
    val activeTier = tierOverride ?: detectedTier

    var listening by remember { mutableDoubleStateOf(7.0) }
    var reading by remember { mutableDoubleStateOf(7.0) }
    var writing by remember { mutableDoubleStateOf(6.5) }
    var speaking by remember { mutableDoubleStateOf(6.5) }

    var bandResult by remember { mutableStateOf<BandCalculationResult?>(null) }
    var diagnostics by remember { mutableStateOf<CoreDiagnostics?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var glassBounds by remember { mutableStateOf(Rect.Zero) }
    var lightPos by remember { mutableStateOf(Offset(260f, 920f)) }
    val dragOffsetY = remember { Animatable(0f) }

    val cornerRadius = 26.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Layer 2: Academic Paper Canvas (refracts authentically underneath the floating Liquid Glass panel)
        AcademicPaperBackdrop(
            darkTheme = darkTheme,
            activeTier = activeTier,
            detectedTier = detectedTier,
            onToggleTheme = onToggleTheme,
            onCycleTier = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                tierOverride = when (tierOverride) {
                    null -> GlassTier.TIER_1_FULL_AGSL
                    GlassTier.TIER_1_FULL_AGSL -> GlassTier.TIER_2_LIGHT_GLASS
                    GlassTier.TIER_2_LIGHT_GLASS -> GlassTier.TIER_3_CRISP_FROST
                    GlassTier.TIER_3_CRISP_FROST -> null
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackdrop(
                    tier = activeTier,
                    glassRect = glassBounds,
                    cornerRadius = cornerRadius,
                    lightPosition = lightPos,
                    darkTheme = darkTheme,
                ),
        )

        // Layer 1: Floating Liquid Glass Control Sheet (draggable with Spring physics + Haptics)
        LiquidGlassSurface(
            tier = activeTier,
            darkTheme = darkTheme,
            cornerRadius = cornerRadius,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                .onGloballyPositioned { coords ->
                    val rect = coords.boundsInRoot()
                    glassBounds = rect
                    if (lightPos == Offset(260f, 920f) && rect.width > 0f) {
                        lightPos = Offset(rect.left + rect.width * 0.25f, rect.top)
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (dragOffsetY.value + dragAmount).coerceIn(-120f, 48f)
                            scope.launch { dragOffsetY.snapTo(next) }
                            lightPos = Offset(
                                x = (glassBounds.left + change.position.x)
                                    .coerceIn(glassBounds.left, glassBounds.right.coerceAtLeast(glassBounds.left + 1f)),
                                y = (glassBounds.top + change.position.y)
                                    .coerceIn(glassBounds.top, glassBounds.bottom.coerceAtLeast(glassBounds.top + 1f)),
                            )
                        },
                    )
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                // Drag pill indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Rust Core · IELTS Band Engine",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = activeTier.description,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4-skill compact steppers (0.0 -> 9.0, 0.5 increments)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkillStepper(
                        label = "L",
                        score = listening,
                        onDelta = { delta ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            listening = (listening + delta).coerceIn(0.0, 9.0)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SkillStepper(
                        label = "R",
                        score = reading,
                        onDelta = { delta ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            reading = (reading + delta).coerceIn(0.0, 9.0)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SkillStepper(
                        label = "W",
                        score = writing,
                        onDelta = { delta ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            writing = (writing + delta).coerceIn(0.0, 9.0)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SkillStepper(
                        label = "S",
                        score = speaking,
                        onDelta = { delta ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            speaking = (speaking + delta).coerceIn(0.0, 9.0)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Rust UniFFI trigger button
                Button(
                    onClick = {
                        val confirmFeedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            HapticFeedbackConstants.CONFIRM
                        } else {
                            HapticFeedbackConstants.VIRTUAL_KEY
                        }
                        view.performHapticFeedback(confirmFeedback)
                        runCatching {
                            val result = calculateOverallBand(listening, reading, writing, speaking)
                            val diag = coreDiagnostics()
                            result to diag
                        }.onSuccess { (result, diag) ->
                            bandResult = result
                            diagnostics = diag
                            errorMessage = null
                        }.onFailure { err ->
                            errorMessage = err.message ?: "Rust FFI call failed"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "Tính điểm qua Rust Core (UniFFI)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                // Rust Result Readout
                AnimatedContent(
                    targetState = Triple(bandResult, diagnostics, errorMessage),
                    label = "rustResultReadout",
                ) { (res, diag, err) ->
                    when {
                        err != null -> {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AcademicPalette.Wrong,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                        res != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                            ) {
                                HorizontalDivider(
                                    color = if (darkTheme) {
                                        AcademicPalette.GlassDividerDark
                                    } else {
                                        AcademicPalette.GlassDividerLight
                                    },
                                )
                                Spacer(modifier = Modifier.height(10.dp))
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
                                    Column(horizontalAlignment = Alignment.End) {
                                        val avgText = String.format(Locale.US, "%.3f", res.rawAverage)
                                        Text(
                                            text = "CEFR ${res.cefrLevel} · Avg $avgText",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Text(
                                            text = res.stageLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (diag != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "libielts_core v${diag.crateVersion} · " +
                                            "${diag.targetArch}-${diag.targetOs}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        else -> {
                            Text(
                                text = "Kéo nhẹ thẻ kính hoặc cuộn bài đọc phía sau để kiểm chứng khúc xạ AGSL 120fps.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademicPaperBackdrop(
    darkTheme: Boolean,
    activeTier: GlassTier,
    detectedTier: GlassTier,
    onToggleTheme: () -> Unit,
    onCycleTier: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val borderColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        // Editorial top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "IELTS MASTERY",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Milestone 0 · Vertical Slice",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactChip(
                    label = activeTier.shortLabel,
                    borderColor = borderColor,
                    onClick = onCycleTier,
                )
                CompactChip(
                    label = if (darkTheme) "Paper Light" else "Paper Dark",
                    borderColor = borderColor,
                    onClick = onToggleTheme,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = borderColor)
        Spacer(modifier = Modifier.height(18.dp))

        // Authentic academic reading excerpt rendered strictly on Layer 2 Paper Canvas
        Text(
            text = "ACADEMIC READING · SAMPLE PASSAGE",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "The Architecture of Urban Acoustic Landscapes",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "For much of the twentieth century, municipal planners treated urban sound " +
                "exclusively as an engineering nuisance to be measured in decibels and suppressed " +
                "behind concrete barriers. Yet recent acoustic ecology research demonstrates that " +
                "human comfort in dense cities depends less on absolute silence than on the " +
                "proportion of natural and informational sounds embedded in daily environments.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Calibrated highlight callout demonstrating locked semantic palette
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (darkTheme) {
                        AcademicPalette.DeepEmerald.copy(alpha = 0.25f)
                    } else {
                        AcademicPalette.HighlightYellow.copy(alpha = 0.55f)
                    },
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = "Evidence Quote Check: \"human comfort in dense cities depends less on " +
                    "absolute silence than on the proportion of natural and informational sounds\"",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Field studies conducted across courtyard districts in Copenhagen and Kyoto " +
                "found that water channels, timber facades, and deciduous canopies scatter " +
                "high-frequency traffic reflections without obstructing pedestrian conversation. " +
                "Crucially, residents reported higher cognitive restoration when ambient sound " +
                "levels remained moderate rather than artificially muted.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Detected Device Tier: ${detectedTier.shortLabel} (API ${Build.VERSION.SDK_INT}). " +
                "Scroll this passage underneath the floating Liquid Glass sheet below to verify " +
                "edge refraction, specular response, and 60–120fps frame stability.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Extra scroll clearance so the passage scrolls smoothly behind the floating glass sheet
        Spacer(modifier = Modifier.height(340.dp))
    }
}

@Composable
private fun CompactChip(
    label: String,
    borderColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun SkillStepper(
    label: String,
    score: Double,
    onDelta: (Double) -> Unit,
    modifier: Modifier = Modifier,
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepperButton(symbol = "−", onClick = { onDelta(-0.5) })
            StepperButton(symbol = "+", onClick = { onDelta(0.5) })
        }
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    onClick: () -> Unit,
) {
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
