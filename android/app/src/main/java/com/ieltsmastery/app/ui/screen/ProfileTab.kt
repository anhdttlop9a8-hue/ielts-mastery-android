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
import uniffi.ielts_core.LeaderboardRowRecord
import uniffi.ielts_core.UserProfileRecord

@Composable
fun ProfileTab(
    profile: UserProfileRecord?,
    leaderboard: List<LeaderboardRowRecord>,
    isOAuthConfigured: Boolean,
    authStatusMessage: String?,
    byokMaskedKey: String?,
    byokProvider: String,
    activeTier: GlassTier,
    detectedTier: GlassTier,
    darkTheme: Boolean,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSaveByokKey: (String, String) -> Unit,
    onClearByokKey: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onCycleGlassTier: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val view = LocalView.current
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight
    var keyInput by remember { mutableStateOf("") }
    var selectedProvider by remember(byokProvider) { mutableStateOf(byokProvider) }
    val providers = listOf("Gemini", "OpenAI", "Anthropic")

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Account & Google Credential Manager OAuth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column {
                Text(
                    text = "TÀI KHOẢN & ĐĂNG NHẬP GOOGLE (CREDENTIAL MANAGER)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = profile?.displayName ?: "Guest Learner",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (profile?.isGuest != false) {
                        "Chế độ Guest Offline · League: ${profile?.leagueId ?: "standard-bronze"}"
                    } else {
                        "${profile.email ?: profile.googleSub} · League: ${profile.leagueId}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (profile?.isGuest != false) {
                    Button(
                        onClick = onGoogleSignIn,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isOAuthConfigured) {
                                "Đăng nhập Google (One-Tap)"
                            } else {
                                "Đăng nhập Google (Chưa gắn Web Client ID)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Đăng xuất về Guest Offline")
                    }
                }

                if (!authStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = authStatusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Anti-Cheat Effort-Segmented League Leaderboard
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column {
                val myRow = leaderboard.firstOrNull { it.isCurrentUser }
                Text(
                    text = "BẢNG XẾP HẠNG LEAGUE CHỐNG GIAN LẬN (EFFORT TIER)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val tierDesc = profile?.effortTier ?: "Standard 1.5h"
                val leagueDesc = myRow?.leagueTier ?: profile?.leagueId ?: "standard-bronze"
                Text(
                    text = "Nhóm $tierDesc · Hạng $leagueDesc · Chỉ ghép đối thủ cùng quỹ thời gian",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                leaderboard.forEach { row ->
                    val highlight = row.isCurrentUser
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (highlight) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.background
                                },
                            )
                            .border(
                                width = if (highlight) 1.dp else 0.5.dp,
                                color = if (highlight) MaterialTheme.colorScheme.primary else dividerColor,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "#${row.rank}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = if (row.rank <= 3) {
                                    AcademicPalette.Correct
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (highlight) "${row.displayName} (Bạn)" else row.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${row.leagueTier} · SHA ${row.antiCheatHash.take(8)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        Text(
                            text = "${row.weeklyVerifiedXp} XP",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. BYOK Vault (Android Keystore AES-256-GCM)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column {
                Text(
                    text = "BYOK API KEY VAULT (ANDROID KEYSTORE AES-256-GCM)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (byokMaskedKey != null) {
                        "Đã mã hóa phần cứng ($byokProvider): $byokMaskedKey"
                    } else {
                        "Chế độ Offline miễn phí · Tùy chọn nhập API key cá nhân để chấm Writing/Speaking"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (byokMaskedKey != null) {
                        AcademicPalette.Correct
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    providers.forEach { p ->
                        val active = p == selectedProvider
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
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else dividerColor,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedProvider = p
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = p,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("Nhập API key ($selectedProvider)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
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
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.weight(1.4f),
                    ) {
                        Text("Lưu mã hóa Keystore")
                    }
                    if (byokMaskedKey != null) {
                        OutlinedButton(
                            onClick = onClearByokKey,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.8f),
                        ) {
                            Text("Xóa")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. GitHub Releases In-App Auto-Updater
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column {
                Text(
                    text = "CẬP NHẬT TRONG APP (GITHUB RELEASES + SHA-256)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Nguồn: github.com/${BuildConfig.GITHUB_REPO}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isCheckingUpdate) {
                            "Đang kiểm tra latest.json..."
                        } else {
                            "Kiểm tra bản cập nhật GitHub Releases"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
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
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Graphics Tier & Theme Settings
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column {
                Text(
                    text = "HIỂN THỊ & LIQUID GLASS TIERING",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Thiết bị tự nhận diện: ${detectedTier.shortLabel} · Đang chạy: ${activeTier.shortLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onCycleGlassTier,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = activeTier.shortLabel,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onToggleTheme,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (darkTheme) "Paper Light" else "Paper Dark",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
