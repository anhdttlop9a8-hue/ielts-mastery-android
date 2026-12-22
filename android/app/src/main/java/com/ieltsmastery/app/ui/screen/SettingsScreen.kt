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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.BuildConfig
import com.ieltsmastery.app.ui.glass.GlassTier
import com.ieltsmastery.app.ui.theme.AcademicPalette

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    activeTier: GlassTier,
    byokMaskedKey: String?,
    byokProvider: String,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    onToggleTheme: () -> Unit,
    onCycleGlassTier: () -> Unit,
    onSaveByokKey: (String, String) -> Unit,
    onClearByokKey: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onRestartOnboarding: () -> Unit,
    onExit: () -> Unit,
) {
    val view = LocalView.current
    val borderColor = AcademicPalette.border(darkTheme)
    var keyInput by remember { mutableStateOf("") }
    var selectedProvider by remember(byokProvider) { mutableStateOf(byokProvider) }
    val providers = listOf("Gemini", "OpenAI", "Anthropic")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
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
                    .clickable(onClick = onExit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = "Cài đặt",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        HorizontalDivider(color = borderColor)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Display & Theme
            SettingsSectionCard(
                title = "Giao diện & Hiển thị",
                subtitle = "Chuyển đổi nền giấy sáng ấm hoặc nền tối dịu mắt ban đêm",
                borderColor = borderColor,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onToggleTheme()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (darkTheme) "Đang dùng: Tối" else "Đang dùng: Sáng",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onCycleGlassTier()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        val label = when (activeTier) {
                            GlassTier.TIER_1_FULL_AGSL -> "Kính: Đầy đủ"
                            GlassTier.TIER_2_LIGHT_GLASS -> "Kính: Nhẹ"
                            GlassTier.TIER_3_CRISP_FROST -> "Kính: Tiết kiệm pin"
                        }
                        Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // 2. Onboarding / Goal reset
            SettingsSectionCard(
                title = "Khảo sát trình độ & Lộ trình",
                subtitle = "Chọn lại xuất phát điểm (mất gốc / cơ bản), mục tiêu Band và thời gian học",
                borderColor = borderColor,
            ) {
                OutlinedButton(
                    onClick = onRestartOnboarding,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Thiết lập lại lộ trình ban đầu")
                }
            }

            // 3. Optional BYOK AI Key (Clean user-friendly wording)
            SettingsSectionCard(
                title = "Trợ lý AI chấm bài cá nhân (Tùy chọn)",
                subtitle = if (byokMaskedKey != null) {
                    "Đã lưu khóa $byokProvider an toàn trên thiết bị ($byokMaskedKey)"
                } else {
                    "Mặc định chấm bài miễn phí offline. Bạn có thể thêm API key cá nhân " +
                        "nếu muốn AI chấm Writing sâu hơn."
                },
                borderColor = borderColor,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    providers.forEach { p ->
                        val active = p == selectedProvider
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
                                .clickable { selectedProvider = p }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = p,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("Khóa API ($selectedProvider)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            onSaveByokKey(selectedProvider, keyInput)
                            keyInput = ""
                        },
                        enabled = keyInput.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.weight(1.3f),
                    ) {
                        Text("Lưu khóa")
                    }
                    if (byokMaskedKey != null) {
                        OutlinedButton(
                            onClick = onClearByokKey,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.7f),
                        ) {
                            Text("Xóa")
                        }
                    }
                }
            }

            // 4. App Update
            SettingsSectionCard(
                title = "Phiên bản & Cập nhật",
                subtitle = "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME}",
                borderColor = borderColor,
            ) {
                Button(
                    onClick = onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isCheckingUpdate) "Đang kiểm tra..." else "Kiểm tra bản cập nhật mới")
                }
                if (!updateStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = updateStatusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    borderColor: Color,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        content()
    }
}
