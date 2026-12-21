package com.ieltsmastery.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.glass.GlassTier
import com.ieltsmastery.app.ui.glass.LiquidGlassSurface
import com.ieltsmastery.app.ui.theme.AcademicPalette
import uniffi.ielts_core.UpdateCheckResult

@Composable
fun GlassUpdateDialog(
    update: UpdateCheckResult,
    tier: GlassTier,
    darkTheme: Boolean,
    downloadProgress: Int?,
    verifiedApkPath: String?,
    statusMessage: String?,
    onDownloadAndVerify: () -> Unit,
    onInstallApk: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            tier = tier,
            darkTheme = darkTheme,
            cornerRadius = 24.dp,
            usesBackdropShader = false,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Text(
                    text = if (update.updateAvailable) {
                        "Bản cập nhật mới: ${update.tag}"
                    } else {
                        "Bản phát hành mới nhất: ${update.tag}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Version ${update.latestVersionName} (code ${update.latestVersionCode}) · " +
                        "Hiện tại code ${update.currentVersionCode}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = update.changelog,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "SHA-256: ${update.sha256.take(16)}…${update.sha256.takeLast(8)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                if (downloadProgress != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Đang tải APK qua WorkManager & kiểm chứng SHA-256: $downloadProgress%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                if (!statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (verifiedApkPath != null) {
                            AcademicPalette.Correct
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Đóng")
                    }
                    if (verifiedApkPath != null) {
                        Button(
                            onClick = { onInstallApk(verifiedApkPath) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AcademicPalette.Correct,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.weight(1.4f),
                        ) {
                            Text("Cài đặt ngay")
                        }
                    } else {
                        Button(
                            onClick = onDownloadAndVerify,
                            enabled = downloadProgress == null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.weight(1.4f),
                        ) {
                            Text("Tải & xác thực SHA-256")
                        }
                    }
                }
            }
        }
    }
}
