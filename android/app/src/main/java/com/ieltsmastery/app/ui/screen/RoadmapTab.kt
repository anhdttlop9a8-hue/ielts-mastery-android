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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.PackCatalogEntry
import uniffi.ielts_core.UserProfileRecord
import java.util.Locale

private data class RoadmapStageSpec(
    val stage: Int,
    val title: String,
    val bandRange: String,
    val focus: String,
    val etaLight: String,
    val etaStandard: String,
    val etaIntense: String,
)

private val ROADMAP_STAGES = listOf(
    RoadmapStageSpec(
        1,
        "Foundation",
        "0.0 → 4.0",
        "IPA, 2.800 từ NGSL, ngữ pháp nền tảng A1–A2, nghe chép câu ngắn",
        "6 tháng",
        "2.5 tháng",
        "1.5 tháng",
    ),
    RoadmapStageSpec(
        2,
        "Pre-IELTS",
        "4.0 → 5.5",
        "Cấu trúc 4 kỹ năng, đọc đoạn ngắn, viết đoạn chuẩn, Speaking Part 1",
        "6 tháng",
        "3 tháng",
        "1.5 tháng",
    ),
    RoadmapStageSpec(
        3,
        "Intermediate",
        "5.5 → 6.5",
        "Chiến thuật Reading/Listening, dàn ý Task 1 & 2, Speaking Part 2",
        "8 tháng",
        "3.5 tháng",
        "2 tháng",
    ),
    RoadmapStageSpec(
        4,
        "Advanced",
        "6.5 → 7.5",
        "Paraphrasing sâu, AWL/ACL Collocations, phản biện Task 2 & Part 3",
        "9 tháng",
        "4 tháng",
        "2.5 tháng",
    ),
    RoadmapStageSpec(
        5,
        "Mastery",
        "7.5 → 8.0+",
        "Triệt tiêu lỗi tinh vi, luyện full-test áp lực thời gian",
        "Duy trì",
        "Tối ưu",
        "Đỉnh cao",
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
    catalog: List<PackCatalogEntry>,
    installedPacks: List<InstalledPackRecord>,
    isLoadingCatalog: Boolean,
    downloadingPackId: String?,
    packStatusMessage: String?,
    darkTheme: Boolean,
    onUpdateGoal: (Double, Double, String) -> Unit,
    onStartPlacementTest: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onInstallPack: (PackCatalogEntry) -> Unit,
) {
    val view = LocalView.current
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight
    val currentBand = profile?.currentBand ?: 4.0
    val targetBand = profile?.targetBand ?: 8.0
    val effortTier = profile?.effortTier ?: "Standard 1.5h"
    val installedIds = installedPacks.map { it.packId }.toSet()

    Column(modifier = Modifier.fillMaxWidth()) {
        // Goal & Effort Tier Selector (persisted in Rust SQLite)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MỤC TIÊU LỘ TRÌNH",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val goalText = String.format(Locale.US, "Band %.1f → %.1f", currentBand, targetBand)
                        Text(
                            text = goalText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(label = "−0.5", borderColor = dividerColor) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onUpdateGoal(currentBand, (targetBand - 0.5).coerceAtLeast(4.5), effortTier)
                        }
                        SmallActionPill(label = "+0.5", borderColor = dividerColor) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onUpdateGoal(currentBand, (targetBand + 0.5).coerceAtMost(9.0), effortTier)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Mức độ cố gắng (chia League chống áp lực):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EFFORT_TIERS.forEach { (tierKey, tierLabel) ->
                        val active = tierKey == effortTier
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.background
                                    },
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else dividerColor,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onUpdateGoal(currentBand, targetBand, tierKey)
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Kiểm tra trình độ đầu vào (Placement Test 0.0 → 8.0)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Modular Offline Content Pack Manager
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GÓI NỘI DUNG OFFLINE (CONTENT PACKS)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Tải theo chặng · Xác thực SHA-256 & QA trong Rust",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onRefreshCatalog,
                enabled = !isLoadingCatalog,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = if (isLoadingCatalog) "Đang tải..." else "Làm mới",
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

        if (catalog.isEmpty() && !isLoadingCatalog) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Text(
                    text = "Bấm \"Làm mới\" để tải danh mục Content Pack từ GitHub Releases.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            catalog.forEach { entry ->
                val isInstalled = entry.packId in installedIds
                val isDownloading = downloadingPackId == entry.packId
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            width = 1.dp,
                            color = if (isInstalled) AcademicPalette.Correct else dividerColor,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(14.dp),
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
                                text = "v${entry.version} · ${(entry.sizeBytes + 1023) / 1024} KB",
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
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "SHA-256: ${entry.sha256.take(14)}…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onInstallPack(entry) },
                            enabled = !isDownloading,
                            shape = RoundedCornerShape(12.dp),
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
                            val label = when {
                                isDownloading -> "Đang tải & kiểm định SHA-256 + QA..."
                                isInstalled -> "Đã cài Offline (Xác thực lại)"
                                else -> "Tải gói Offline (SHA-256 + Rust QA)"
                            }
                            Text(text = label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(modifier = Modifier.height(14.dp))

        // 5-Stage Roadmap (0.0 -> 8.0+)
        Text(
            text = "LỘ TRÌNH 5 CHẶNG (0.0 → 8.0 OVERALL)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        val activeStage = when {
            currentBand < 4.0 -> 1
            currentBand < 5.5 -> 2
            currentBand < 6.5 -> 3
            currentBand < 7.5 -> 4
            else -> 5
        }

        ROADMAP_STAGES.forEach { spec ->
            val eta = when (effortTier) {
                "Light 30p" -> spec.etaLight
                "Intense 3h+" -> spec.etaIntense
                else -> spec.etaStandard
            }
            val isActive = spec.stage == activeStage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) MaterialTheme.colorScheme.primary else dividerColor,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(14.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Chặng ${spec.stage} · ${spec.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${spec.bandRange} · $eta",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = spec.focus,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallActionPill(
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
            maxLines = 1,
            softWrap = false,
        )
    }
}
