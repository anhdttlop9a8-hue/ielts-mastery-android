package com.ieltsmastery.app.ui.screen

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.ieltsmastery.app.auth.GoogleAuthManager
import com.ieltsmastery.app.auth.GoogleAuthOutcome
import com.ieltsmastery.app.data.ApkDownloadWorker
import com.ieltsmastery.app.data.ApkInstallLaunchResult
import com.ieltsmastery.app.data.ApkInstaller
import com.ieltsmastery.app.data.CoreRepository
import com.ieltsmastery.app.data.InstallResultReceiver
import com.ieltsmastery.app.security.KeystoreVault
import com.ieltsmastery.app.ui.components.AppTab
import com.ieltsmastery.app.ui.components.FloatingGlassBottomBar
import com.ieltsmastery.app.ui.components.GlassUpdateDialog
import com.ieltsmastery.app.ui.glass.GlassTier
import com.ieltsmastery.app.ui.glass.GlassTierResolver
import com.ieltsmastery.app.ui.glass.liquidGlassBackdrop
import com.ieltsmastery.app.ui.theme.AcademicPalette
import kotlinx.coroutines.launch
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.PackCatalogEntry
import uniffi.ielts_core.PracticeItemSummary
import uniffi.ielts_core.UpdateCheckResult
import uniffi.ielts_core.UserProfileRecord
import java.io.File
import java.util.UUID

@Composable
fun IeltsAppShell(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val repository = remember { CoreRepository(context) }
    val vault = remember { KeystoreVault(context) }
    val authManager = remember { GoogleAuthManager(context, vault) }
    val workManager = remember { WorkManager.getInstance(context) }

    val detectedTier = remember { GlassTierResolver.detect(context) }
    var tierOverride by remember { mutableStateOf<GlassTier?>(null) }
    val activeTier = tierOverride ?: detectedTier

    var selectedTab by remember { mutableStateOf(AppTab.ROADMAP) }
    var isFocusMode by remember { mutableStateOf(false) }

    var profile by remember { mutableStateOf<UserProfileRecord?>(null) }
    var stats by remember { mutableStateOf<DashboardStats?>(null) }
    var installedPacks by remember { mutableStateOf<List<InstalledPackRecord>>(emptyList()) }
    var practiceItems by remember { mutableStateOf<List<PracticeItemSummary>>(emptyList()) }
    var catalog by remember { mutableStateOf<List<PackCatalogEntry>>(emptyList()) }

    var isLoadingCatalog by remember { mutableStateOf(false) }
    var downloadingPackId by remember { mutableStateOf<String?>(null) }
    var packStatusMessage by remember { mutableStateOf<String?>(null) }

    var authStatusMessage by remember { mutableStateOf<String?>(null) }
    var byokMaskedKey by remember { mutableStateOf(vault.maskedPreview(KeystoreVault.KEY_BYOK_API)) }
    var byokProvider by remember { mutableStateOf(vault.readSecret(KeystoreVault.KEY_BYOK_PROVIDER) ?: "Gemini") }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var activeDownloadWorkId by remember { mutableStateOf<UUID?>(null) }
    var downloadProgress by remember { mutableStateOf<Int?>(null) }
    var verifiedApkPath by remember { mutableStateOf<String?>(null) }
    var dialogStatusMessage by remember { mutableStateOf<String?>(null) }

    val installerReceiverStatus by InstallResultReceiver.lastStatus.collectAsState()
    LaunchedEffect(installerReceiverStatus) {
        if (!installerReceiverStatus.isNullOrBlank()) {
            dialogStatusMessage = installerReceiverStatus
        }
    }

    suspend fun reloadLocalState() {
        runCatching {
            profile = repository.getProfile()
            stats = repository.getDashboardStats()
            installedPacks = repository.listInstalledPacks()
            practiceItems = repository.listPracticeItems()
        }
    }

    fun refreshCatalog() {
        scope.launch {
            isLoadingCatalog = true
            packStatusMessage = null
            runCatching { repository.fetchPackCatalog() }
                .onSuccess { entries ->
                    catalog = entries
                    packStatusMessage = "Đã đồng bộ ${entries.size} gói từ GitHub Releases."
                }
                .onFailure { err ->
                    packStatusMessage = "Chưa tải được danh mục: ${err.message}"
                }
            isLoadingCatalog = false
        }
    }

    LaunchedEffect(Unit) {
        reloadLocalState()
        refreshCatalog()
    }

    // Observe WorkManager APK download + Rust SHA-256 verification progress
    LaunchedEffect(activeDownloadWorkId) {
        val id = activeDownloadWorkId ?: return@LaunchedEffect
        workManager.getWorkInfoByIdFlow(id).collect { info ->
            if (info == null) return@collect
            when (info.state) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING -> {
                    downloadProgress = info.progress.getInt(ApkDownloadWorker.KEY_PROGRESS, 0)
                }
                WorkInfo.State.SUCCEEDED -> {
                    downloadProgress = null
                    val path = info.outputData.getString(ApkDownloadWorker.KEY_APK_PATH)
                    val digest = info.outputData.getString(ApkDownloadWorker.KEY_VERIFIED_SHA256)
                    verifiedApkPath = path
                    dialogStatusMessage = "SHA-256 khớp 100% (${digest?.take(14)}…) — sẵn sàng cài đè!"
                }
                WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                    downloadProgress = null
                    verifiedApkPath = null
                    dialogStatusMessage = info.outputData.getString(ApkDownloadWorker.KEY_ERROR)
                        ?: "Tải hoặc xác thực SHA-256 thất bại."
                }
                WorkInfo.State.BLOCKED -> Unit
            }
        }
    }

    var navBarBounds by remember { mutableStateOf(Rect.Zero) }
    val scrollState = rememberScrollState()
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    val effectiveGlassRect = if (isFocusMode) Rect.Zero else navBarBounds
    val dynamicLightPos = Offset(
        x = if (navBarBounds.width > 0f) {
            navBarBounds.left + navBarBounds.width * (0.2f + 0.2f * selectedTab.ordinal)
        } else {
            300f
        },
        y = navBarBounds.top,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Layer 2: Academic Paper Canvas (refracts through the floating Liquid Glass Bottom Bar)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackdrop(
                    tier = activeTier,
                    glassRect = effectiveGlassRect,
                    cornerRadius = 28.dp,
                    lightPosition = dynamicLightPos,
                    darkTheme = darkTheme,
                )
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Clean non-wrapping editorial header (fixes M0 polish)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IELTS MASTERY",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = selectedTab.label + if (isFocusMode) " · Focus Mode" else " · Offline-First",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderPill(
                        label = activeTier.shortLabel,
                        borderColor = dividerColor,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            tierOverride = when (tierOverride) {
                                null -> GlassTier.TIER_1_FULL_AGSL
                                GlassTier.TIER_1_FULL_AGSL -> GlassTier.TIER_2_LIGHT_GLASS
                                GlassTier.TIER_2_LIGHT_GLASS -> GlassTier.TIER_3_CRISP_FROST
                                GlassTier.TIER_3_CRISP_FROST -> null
                            }
                        },
                    )
                    HeaderPill(
                        label = if (darkTheme) "Light" else "Dark",
                        borderColor = dividerColor,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onToggleTheme()
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = dividerColor)
            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                AppTab.ROADMAP -> RoadmapTab(
                    profile = profile,
                    catalog = catalog,
                    installedPacks = installedPacks,
                    isLoadingCatalog = isLoadingCatalog,
                    downloadingPackId = downloadingPackId,
                    packStatusMessage = packStatusMessage,
                    darkTheme = darkTheme,
                    onUpdateGoal = { cur, target, effort ->
                        scope.launch {
                            runCatching { repository.updateGoal(cur, target, effort) }
                                .onSuccess { profile = it }
                        }
                    },
                    onRefreshCatalog = { refreshCatalog() },
                    onInstallPack = { entry ->
                        scope.launch {
                            downloadingPackId = entry.packId
                            packStatusMessage = "Đang tải ${entry.title}..."
                            runCatching { repository.downloadAndInstallPack(entry) }
                                .onSuccess { installed ->
                                    reloadLocalState()
                                    packStatusMessage = "Cài thành công ${installed.title}: " +
                                        "${installed.itemCount} bài đọc QA + " +
                                        "${installed.vocabCount} thẻ FSRS (SHA-256 OK)."
                                }
                                .onFailure { err ->
                                    packStatusMessage = "Lỗi cài gói: ${err.message}"
                                }
                            downloadingPackId = null
                        }
                    },
                )
                AppTab.PRACTICE -> PracticeTab(
                    practiceItems = practiceItems,
                    isFocusMode = isFocusMode,
                    darkTheme = darkTheme,
                    onToggleFocusMode = { enabled -> isFocusMode = enabled },
                    onComputeBand = { l, r, w, s, callback ->
                        scope.launch {
                            callback(runCatching { repository.computeBand(l, r, w, s) })
                        }
                    },
                )
                AppTab.ERROR_FSRS -> ErrorFsrsTab(
                    stats = stats,
                    installedPacks = installedPacks,
                    darkTheme = darkTheme,
                    onJumpToRoadmap = { selectedTab = AppTab.ROADMAP },
                )
                AppTab.PROFILE -> ProfileTab(
                    profile = profile,
                    isOAuthConfigured = authManager.isOAuthConfigured(),
                    authStatusMessage = authStatusMessage,
                    byokMaskedKey = byokMaskedKey,
                    byokProvider = byokProvider,
                    activeTier = activeTier,
                    detectedTier = detectedTier,
                    darkTheme = darkTheme,
                    isCheckingUpdate = isCheckingUpdate,
                    updateStatusMessage = updateStatusMessage,
                    onGoogleSignIn = {
                        scope.launch {
                            authStatusMessage = "Đang mở Credential Manager..."
                            when (val outcome = authManager.signInWithGoogle(context)) {
                                is GoogleAuthOutcome.Success -> {
                                    profile = repository.linkGoogleAccount(
                                        outcome.googleSub,
                                        outcome.displayName,
                                        outcome.email,
                                    )
                                    authStatusMessage = "Đăng nhập Google thành công (${outcome.displayName})."
                                }
                                is GoogleAuthOutcome.NotConfigured -> {
                                    authStatusMessage = outcome.message
                                }
                                GoogleAuthOutcome.Cancelled -> {
                                    authStatusMessage = "Đã hủy đăng nhập Google."
                                }
                                is GoogleAuthOutcome.Failed -> {
                                    authStatusMessage = "Lỗi Google Sign-In: ${outcome.message}"
                                }
                            }
                        }
                    },
                    onSignOut = {
                        scope.launch {
                            authManager.signOut()
                            profile = repository.signOutToGuest()
                            authStatusMessage = "Đã chuyển về chế độ Guest Offline."
                        }
                    },
                    onSaveByokKey = { provider, key ->
                        vault.saveSecret(KeystoreVault.KEY_BYOK_PROVIDER, provider)
                        vault.saveSecret(KeystoreVault.KEY_BYOK_API, key)
                        byokProvider = provider
                        byokMaskedKey = vault.maskedPreview(KeystoreVault.KEY_BYOK_API)
                    },
                    onClearByokKey = {
                        vault.clearSecret(KeystoreVault.KEY_BYOK_API)
                        byokMaskedKey = null
                    },
                    onCheckForUpdate = {
                        scope.launch {
                            isCheckingUpdate = true
                            updateStatusMessage = null
                            runCatching { repository.checkForAppUpdate() }
                                .onSuccess { res ->
                                    updateResult = res
                                    verifiedApkPath = null
                                    downloadProgress = null
                                    dialogStatusMessage = null
                                    showUpdateDialog = true
                                    updateStatusMessage = if (res.updateAvailable) {
                                        "Có bản mới ${res.tag} (${res.latestVersionName})"
                                    } else {
                                        "Đang ở bản mới nhất (${res.tag}). Bạn vẫn có thể kiểm chứng tải + SHA-256."
                                    }
                                }
                                .onFailure { err ->
                                    updateStatusMessage = "Chưa lấy được latest.json: ${err.message}"
                                }
                            isCheckingUpdate = false
                        }
                    },
                    onCycleGlassTier = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        tierOverride = when (tierOverride) {
                            null -> GlassTier.TIER_1_FULL_AGSL
                            GlassTier.TIER_1_FULL_AGSL -> GlassTier.TIER_2_LIGHT_GLASS
                            GlassTier.TIER_2_LIGHT_GLASS -> GlassTier.TIER_3_CRISP_FROST
                            GlassTier.TIER_3_CRISP_FROST -> null
                        }
                    },
                    onToggleTheme = onToggleTheme,
                )
            }

            // Clearance for floating glass navigation bar
            Spacer(modifier = Modifier.height(120.dp))
        }

        // Subtle paper scrim beneath status bar so scrolled text stays crisp (fixes M0 polish)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.0f),
                        ),
                    ),
                ),
        )

        // Layer 1: Floating Liquid Glass Bottom Bar (hidden automatically in Focus Mode)
        AnimatedVisibility(
            visible = !isFocusMode,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
            ) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            FloatingGlassBottomBar(
                selectedTab = selectedTab,
                tier = activeTier,
                darkTheme = darkTheme,
                onSelectTab = { tab ->
                    selectedTab = tab
                    scope.launch { scrollState.animateScrollTo(0) }
                },
                modifier = Modifier.onGloballyPositioned { coords ->
                    navBarBounds = coords.boundsInRoot()
                },
            )
        }

        // Liquid Glass Update Dialog (WorkManager + Rust SHA-256 + PackageInstaller)
        val pendingUpdate = updateResult
        if (showUpdateDialog && pendingUpdate != null) {
            GlassUpdateDialog(
                update = pendingUpdate,
                tier = activeTier,
                darkTheme = darkTheme,
                downloadProgress = downloadProgress,
                verifiedApkPath = verifiedApkPath,
                statusMessage = dialogStatusMessage,
                onDownloadAndVerify = {
                    val req = OneTimeWorkRequestBuilder<ApkDownloadWorker>()
                        .setInputData(
                            ApkDownloadWorker.buildInput(
                                apkUrl = pendingUpdate.apkUrl,
                                expectedSha256 = pendingUpdate.sha256,
                                tag = pendingUpdate.tag,
                            ),
                        )
                        .build()
                    verifiedApkPath = null
                    downloadProgress = 0
                    dialogStatusMessage = null
                    activeDownloadWorkId = req.id
                    workManager.enqueueUniqueWork(
                        "ielts_apk_update",
                        ExistingWorkPolicy.REPLACE,
                        req,
                    )
                },
                onInstallApk = { path ->
                    when (val res = ApkInstaller.installVerifiedApk(context, File(path))) {
                        ApkInstallLaunchResult.SessionCommitted -> {
                            dialogStatusMessage = "Đã gửi APK xác thực tới Android PackageInstaller..."
                        }
                        ApkInstallLaunchResult.PermissionRequired -> {
                            dialogStatusMessage = "Hãy bật quyền \"Cài đặt ứng dụng không xác định\" rồi bấm lại."
                        }
                        is ApkInstallLaunchResult.Failed -> {
                            dialogStatusMessage = "Lỗi PackageInstaller: ${res.message}"
                        }
                    }
                },
                onDismiss = { showUpdateDialog = false },
            )
        }
    }
}

@Composable
private fun HeaderPill(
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
