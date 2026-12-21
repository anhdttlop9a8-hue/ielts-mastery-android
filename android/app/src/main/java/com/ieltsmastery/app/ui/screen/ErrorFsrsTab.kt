package com.ieltsmastery.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.InstalledPackRecord

@Composable
fun ErrorFsrsTab(
    stats: DashboardStats?,
    installedPacks: List<InstalledPackRecord>,
    darkTheme: Boolean,
    onJumpToRoadmap: () -> Unit,
) {
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "KHO DỮ LIỆU SQLITE OFFLINE (FSRS & SỔ LỖI)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                title = "Thẻ FSRS",
                value = "${stats?.fsrsCardCount ?: 0}",
                subtitle = "Từ vựng NGSL/AWL",
                borderColor = dividerColor,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                title = "Sổ lỗi sai",
                value = "${stats?.mistakeLogCount ?: 0}",
                subtitle = "Smart Error Log",
                borderColor = dividerColor,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                title = "Gói Offline",
                value = "${stats?.installedPackCount ?: 0}",
                subtitle = "SHA-256 Verified",
                borderColor = dividerColor,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                title = "Bài luyện",
                value = "${stats?.practiceItemCount ?: 0}",
                subtitle = "QA Verified",
                borderColor = dividerColor,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "GÓI ĐÃ CÀI & KIỂM ĐỊNH SHA-256",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (installedPacks.isEmpty()) {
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
                        text = "Chưa có dữ liệu từ vựng FSRS nào trong SQLite cục bộ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tải Stage 1 Foundation Starter Pack để nạp ngay 6 thẻ từ vựng " +
                            "NGSL/AWL và đề đọc chuẩn QA vào cơ sở dữ liệu offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onJumpToRoadmap,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("Đi tới kho Content Packs")
                    }
                }
            }
        } else {
            installedPacks.forEach { pack ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, AcademicPalette.Correct, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Text(
                            text = "${pack.title} (v${pack.version})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${pack.itemCount} bài luyện · ${pack.vocabCount} thẻ FSRS đã nạp vào SQLite",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AcademicPalette.Correct,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "SHA-256 OK: ${pack.sha256.take(20)}…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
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
