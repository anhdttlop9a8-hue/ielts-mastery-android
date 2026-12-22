package com.ieltsmastery.app.ui.screen

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.FoundationSummaryRecord
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.PackCatalogEntry
import uniffi.ielts_core.UserProfileRecord
import java.util.Locale

private data class RoadmapStageSpec(
    val stage: Int,
    val title: String,
    val bandRange: String,
    val focus: String,
    val modules: List<String>,
    val etaLight: String,
    val etaStandard: String,
    val etaIntense: String,
)

private val ROADMAP_STAGES = listOf(
    RoadmapStageSpec(
        stage = 1,
        title = "Nền tảng (Foundation)",
        bandRange = "0.0 → 4.0",
        focus = "Dành cho người mất gốc: làm chủ phát âm IPA, từ vựng căn bản và ghép câu chuẩn.",
        modules = listOf(
            "Bảng 44 âm IPA tiếng Việt + nghe phân biệt âm",
            "Từ vựng cốt lõi NGSL song ngữ theo chủ đề đời sống",
            "6 chuyên đề Ngữ pháp căn bản A1–A2 + bài tập thực hành",
            "Đọc & Nghe vỡ lòng kèm dịch song ngữ từng câu",
        ),
        etaLight = "6 tháng",
        etaStandard = "2.5 tháng",
        etaIntense = "1.5 tháng",
    ),
    RoadmapStageSpec(
        stage = 2,
        title = "Làm quen IELTS (Pre-IELTS)",
        bandRange = "4.0 → 5.5",
        focus = "Hiểu cấu trúc 4 kỹ năng, viết đoạn văn đúng ngữ pháp và trả lời Speaking Part 1.",
        modules = listOf(
            "Cấu trúc đề thi IELTS 4 kỹ năng cho người mới",
            "Đọc hiểu đoạn ngắn & kỹ năng tìm từ khóa",
            "Viết đoạn văn mạch lạc & luyện Speaking Part 1",
        ),
        etaLight = "6 tháng",
        etaStandard = "3 tháng",
        etaIntense = "1.5 tháng",
    ),
    RoadmapStageSpec(
        stage = 3,
        title = "Chiến thuật (Intermediate)",
        bandRange = "5.5 → 6.5",
        focus = "Nắm chắc chiến thuật từng dạng bài Reading/Listening, dàn ý Task 1–2 và Part 2.",
        modules = listOf(
            "Chiến thuật TFNG, Short Answer & bẫy Distractor",
            "Dàn ý chuẩn Writing Task 1 (biểu đồ) & Task 2",
            "Speaking Part 2 Cue Card trôi chảy trọn 2 phút",
        ),
        etaLight = "8 tháng",
        etaStandard = "3.5 tháng",
        etaIntense = "2 tháng",
    ),
    RoadmapStageSpec(
        stage = 4,
        title = "Bứt phá (Advanced)",
        bandRange = "6.5 → 7.5",
        focus = "Paraphrasing học thuật, cụm từ AWL/ACL và lập luận phản biện chiều sâu.",
        modules = listOf(
            "Academic Reading chuyên sâu & phân tích bằng chứng",
            "Từ vựng học thuật AWL/ACL nâng cấp câu Band 7.5",
            "Phản biện đa chiều Writing Task 2 & Speaking Part 3",
        ),
        etaLight = "9 tháng",
        etaStandard = "4 tháng",
        etaIntense = "2.5 tháng",
    ),
    RoadmapStageSpec(
        stage = 5,
        title = "Đỉnh cao (Mastery)",
        bandRange = "7.5 → 8.0+",
        focus = "Triệt tiêu lỗi tinh vi, luyện đề chuẩn áp lực thời gian và tối ưu điểm mạnh/yếu.",
        modules = listOf(
            "Tinh chỉnh văn phong học thuật & sắc thái từ vựng",
            "Luyện đề tổng hợp 4 kỹ năng bấm giờ thực chiến",
            "Xử lý triệt để các lỗi lặp lại qua Sổ lỗi FSRS",
        ),
        etaLight = "Duy trì",
        etaStandard = "Tối ưu",
        etaIntense = "Tăng tốc",
    ),
)

private val EFFORT_TIERS = listOf(
    "Light 30p" to "30p / ngày",
    "Standard 1.5h" to "1.5h / ngày",
    "Intense 3h+" to "3h+ / ngày",
)

@Composable
fun RoadmapTab(
    profile: UserProfileRecord?,
    foundationSummary: FoundationSummaryRecord?,
    catalog: List<PackCatalogEntry>,
    installedPacks: List<InstalledPackRecord>,
    isLoadingCatalog: Boolean,
    downloadingPackId: String?,
    packStatusMessage: String?,
    darkTheme: Boolean,
    onUpdateGoal: (Double, Double, String) -> Unit,
    onStartPlacementTest: () -> Unit,
    onOpenFoundation: () -> Unit,
    onOpenPractice: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onInstallPack: (PackCatalogEntry) -> Unit,
) {
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)
    val currentBand = profile?.currentBand ?: 2.0
    val targetBand = profile?.targetBand ?: 6.5
    val effortTier = profile?.effortTier ?: "Light 30p"
    val installedIds = installedPacks.map { it.packId }.toSet()

    val activeStage = when {
        currentBand < 4.0 -> 1
        currentBand < 5.5 -> 2
        currentBand < 6.5 -> 3
        currentBand < 7.5 -> 4
        else -> 5
    }
    var expandedStage by remember(activeStage) { mutableIntStateOf(activeStage) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Editorial Page Header
        Text(
            text = "Lộ trình học IELTS",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Đi tuần tự từ nền tảng 0.0 đến mục tiêu Band ${String.format(Locale.US, "%.1f", targetBand)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Clean Goal & Daily Pace Selector Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                .padding(18.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mục tiêu cá nhân",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val goalText = String.format(Locale.US, "Band %.1f → %.1f", currentBand, targetBand)
                        Text(
                            text = goalText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BandStepChip(label = "−0.5", borderColor = borderColor, darkTheme = darkTheme) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onUpdateGoal(currentBand, (targetBand - 0.5).coerceAtLeast(4.5), effortTier)
                        }
                        BandStepChip(label = "+0.5", borderColor = borderColor, darkTheme = darkTheme) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onUpdateGoal(currentBand, (targetBand + 0.5).coerceAtMost(9.0), effortTier)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EFFORT_TIERS.forEach { (tierKey, tierLabel) ->
                        val active = tierKey == effortTier
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        AcademicPalette.subtleSurface(darkTheme)
                                    },
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onUpdateGoal(currentBand, targetBand, tierKey)
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tierLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onStartPlacementTest()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Làm bài kiểm tra trình độ đầu vào (8 câu)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // 3. Interactive 5-Stage Learning Path
        Text(
            text = "5 Chặng học thuật",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Chạm vào từng chặng để xem nội dung học chi tiết",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))

        ROADMAP_STAGES.forEach { spec ->
            val eta = when (effortTier) {
                "Light 30p" -> spec.etaLight
                "Intense 3h+" -> spec.etaIntense
                else -> spec.etaStandard
            }
            val isCompleted = spec.stage < activeStage
            val isActive = spec.stage == activeStage
            val isExpanded = expandedStage == spec.stage

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) MaterialTheme.colorScheme.primary else borderColor,
                        shape = RoundedCornerShape(20.dp),
                    )
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        expandedStage = if (isExpanded) -1 else spec.stage
                    }
                    .padding(16.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCompleted -> AcademicPalette.Correct
                                        isActive -> MaterialTheme.colorScheme.primary
                                        else -> AcademicPalette.subtleSurface(darkTheme)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Text(
                                    text = "${spec.stage}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isActive) {
                                        Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = spec.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            val statusText = when {
                                isActive -> "Đang học · ${spec.bandRange} · Dự kiến $eta"
                                isCompleted -> "Đã vượt qua · ${spec.bandRange}"
                                else -> "${spec.bandRange} · Dự kiến $eta"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Text(
                                text = spec.focus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            spec.modules.forEach { mod ->
                                Row(
                                    modifier = Modifier.padding(bottom = 6.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp),
                                    )
                                    Text(
                                        text = mod,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    if (spec.stage == 1) onOpenFoundation() else onOpenPractice()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val ctaLabel = if (spec.stage == 1) {
                                    val pct = foundationSummary?.overallProgressPct ?: 0
                                    "Vào học Chặng 1 ($pct% đã xong) →"
                                } else {
                                    "Mở bài luyện phù hợp Chặng ${spec.stage}"
                                }
                                Text(
                                    text = ctaLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Clean Offline Learning Packs (Zero SHA-256 / Rust QA jargon!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Gói học liệu Offline",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Tải về máy để học mọi lúc không cần mạng",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onRefreshCatalog,
                enabled = !isLoadingCatalog,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = if (isLoadingCatalog) "Đang tải..." else "Cập nhật",
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (!packStatusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = packStatusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        catalog.forEach { entry ->
            val isInstalled = entry.packId in installedIds
            val isDownloading = downloadingPackId == entry.packId
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = if (isInstalled) AcademicPalette.Correct.copy(alpha = 0.5f) else borderColor,
                        shape = RoundedCornerShape(20.dp),
                    )
                    .padding(16.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(entry.sizeBytes + 1023) / 1024} KB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entry.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onInstallPack(entry) },
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isInstalled) {
                                AcademicPalette.Correct
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = if (isInstalled) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        val label = when {
                            isDownloading -> "  Đang tải gói học liệu..."
                            isInstalled -> "  Đã lưu sẵn trên máy"
                            else -> "  Tải về học Offline"
                        }
                        Text(text = label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun BandStepChip(
    label: String,
    borderColor: Color,
    darkTheme: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AcademicPalette.subtleSurface(darkTheme))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
        )
    }
}
