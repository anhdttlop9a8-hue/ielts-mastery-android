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
import com.ieltsmastery.app.ai.ByokWritingGrader
import com.ieltsmastery.app.auth.GoogleAuthManager
import com.ieltsmastery.app.auth.GoogleAuthOutcome
import com.ieltsmastery.app.data.ApkDownloadWorker
import com.ieltsmastery.app.data.ApkInstallLaunchResult
import com.ieltsmastery.app.data.ApkInstaller
import com.ieltsmastery.app.data.CoreRepository
import com.ieltsmastery.app.data.InstallResultReceiver
import com.ieltsmastery.app.print.AndroidExamPrinter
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
import uniffi.ielts_core.FsrsCardRecord
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.LeaderboardRowRecord
import uniffi.ielts_core.ListeningSessionRecord
import uniffi.ielts_core.MistakeLogRecord
import uniffi.ielts_core.PackCatalogEntry
import uniffi.ielts_core.PlacementQuestionRecord
import uniffi.ielts_core.PracticeItemSummary
import uniffi.ielts_core.ReadingHighlightRecord
import uniffi.ielts_core.ReadingPassageDetail
import uniffi.ielts_core.SpeakingCueCardRecord
import uniffi.ielts_core.UpdateCheckResult
import uniffi.ielts_core.UserProfileRecord
import uniffi.ielts_core.WritingPromptRecord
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
    val writingGrader = remember { ByokWritingGrader(vault) }
    val workManager = remember { WorkManager.getInstance(context) }

    val detectedTier = remember { GlassTierResolver.detect(context) }
    var tierOverride by remember { mutableStateOf<GlassTier?>(null) }
    val activeTier = tierOverride ?: detectedTier

    var selectedTab by remember { mutableStateOf(AppTab.ROADMAP) }
    var showPlacementTest by remember { mutableStateOf(false) }
    var activeReadingDetail by remember { mutableStateOf<ReadingPassageDetail?>(null) }
    var activeReadingHighlights by remember { mutableStateOf<List<ReadingHighlightRecord>>(emptyList()) }
    var activeListeningSession by remember { mutableStateOf<ListeningSessionRecord?>(null) }
    var activeWritingPrompt by remember { mutableStateOf<WritingPromptRecord?>(null) }
    var activeSpeakingTopic by remember { mutableStateOf<SpeakingCueCardRecord?>(null) }

    var profile by remember { mutableStateOf<UserProfileRecord?>(null) }
    var stats by remember { mutableStateOf<DashboardStats?>(null) }
    var installedPacks by remember { mutableStateOf<List<InstalledPackRecord>>(emptyList()) }
    var practiceItems by remember { mutableStateOf<List<PracticeItemSummary>>(emptyList()) }
    var listeningSessions by remember { mutableStateOf<List<ListeningSessionRecord>>(emptyList()) }
    var writingPrompts by remember { mutableStateOf<List<WritingPromptRecord>>(emptyList()) }
    var speakingTopics by remember { mutableStateOf<List<SpeakingCueCardRecord>>(emptyList()) }
    var placementQuestions by remember { mutableStateOf<List<PlacementQuestionRecord>>(emptyList()) }
    var leaderboardRows by remember { mutableStateOf<List<LeaderboardRowRecord>>(emptyList()) }
    var dueFsrsCards by remember { mutableStateOf<List<FsrsCardRecord>>(emptyList()) }
    var mistakes by remember { mutableStateOf<List<MistakeLogRecord>>(emptyList()) }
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
            listeningSessions = repository.getListeningSessions()
            writingPrompts = repository.getWritingPrompts()
            speakingTopics = repository.getSpeakingTopics()
            placementQuestions = repository.getPlacementQuestions()
            leaderboardRows = repository.listLeaderboard()
            dueFsrsCards = repository.listFsrsCards(onlyDue = true, limit = 50)
            mistakes = repository.listMistakeLogs(limit = 30)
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

    fun triggerReadingPrint(itemId: String, title: String) {
        scope.launch {
            runCatching { repository.exportReadingExamHtml(itemId, includeAnswerKey = true) }
                .onSuccess { html ->
                    AndroidExamPrinter.printA4Html(
                        activityContext = context,
                        jobName = "IELTS_Reading_${title.replace(" ", "_")}",
                        htmlContent = html,
                    )
                }
        }
    }

    LaunchedEffect(Unit) {
        reloadLocalState()
        refreshCatalog()
    }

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

    // Full-screen Focus Mode Reading Room (automatically hides Floating Bottom Bar)
    val openReading = activeReadingDetail
    if (openReading != null) {
        ReadingRoomScreen(
            detail = openReading,
            initialHighlights = activeReadingHighlights,
            tier = activeTier,
            darkTheme = darkTheme,
            onSaveHighlight = { s, e, colorKey, note, cb ->
                scope.launch {
                    runCatching { repository.saveReadingHighlight(openReading.itemId, s, e, colorKey, note) }
                        .onSuccess { saved ->
                            activeReadingHighlights =
                                activeReadingHighlights.filterNot { it.highlightId == saved.highlightId } + saved
                            cb(saved)
                        }
                }
            },
            onSaveVocabToFsrs = { term, sentence, cb ->
                scope.launch {
                    runCatching { repository.addVocabToFsrs(term, sentence) }
                        .onSuccess {
                            reloadLocalState()
                            cb("Đã lưu \"$term\" vào hàng đợi ôn tập FSRS-5!")
                        }
                        .onFailure { err -> cb("Lỗi lưu FSRS: ${err.message}") }
                }
            },
            onSubmitAnswers = { answers, cb ->
                scope.launch {
                    runCatching { repository.submitReadingAnswers(openReading.itemId, answers) }
                        .onSuccess { res ->
                            val acc = if (res.totalCount > 0) (res.correctCount * 100) / res.totalCount else 0
                            runCatching {
                                repository.recordVerifiedSessionXp(
                                    sessionKey = "read:${openReading.itemId}:${System.currentTimeMillis() / 60_000}",
                                    skill = "reading",
                                    durationSecs = 45,
                                    accuracyPct = acc,
                                )
                            }
                            reloadLocalState()
                            cb(res)
                        }
                }
            },
            onPrintPdf = { triggerReadingPrint(openReading.itemId, openReading.title) },
            onExit = {
                activeReadingDetail = null
                scope.launch { reloadLocalState() }
            },
        )
        return
    }

    val openListening = activeListeningSession
    if (openListening != null) {
        ListeningRoomScreen(
            session = openListening,
            tier = activeTier,
            darkTheme = darkTheme,
            onExit = { activeListeningSession = null },
        )
        return
    }

    val openWriting = activeWritingPrompt
    if (openWriting != null) {
        WritingRoomScreen(
            prompt = openWriting,
            grader = writingGrader,
            darkTheme = darkTheme,
            onExit = { activeWritingPrompt = null },
        )
        return
    }

    val openSpeaking = activeSpeakingTopic
    if (openSpeaking != null) {
        SpeakingRoomScreen(
            topic = openSpeaking,
            darkTheme = darkTheme,
            onSessionCompleted = { durationSecs, accuracyPct ->
                scope.launch {
                    runCatching {
                        repository.recordVerifiedSessionXp(
                            sessionKey = "spk:${openSpeaking.topicId}:${System.currentTimeMillis() / 60_000}",
                            skill = "speaking",
                            durationSecs = durationSecs,
                            accuracyPct = accuracyPct,
                        )
                    }.onSuccess { reloadLocalState() }
                }
            },
            onExit = {
                activeSpeakingTopic = null
                scope.launch { reloadLocalState() }
            },
        )
        return
    }

    if (showPlacementTest) {
        PlacementTestScreen(
            questions = placementQuestions,
            darkTheme = darkTheme,
            onSubmitPlacement = { answers, cb ->
                scope.launch {
                    runCatching { repository.submitPlacementTest(answers) }
                        .onSuccess { res ->
                            reloadLocalState()
                            cb(res)
                        }
                }
            },
            onExit = {
                showPlacementTest = false
                scope.launch { reloadLocalState() }
            },
        )
        return
    }

    var navBarBounds by remember { mutableStateOf(Rect.Zero) }
    val scrollState = rememberScrollState()
    val dividerColor = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackdrop(
                    tier = activeTier,
                    glassRect = navBarBounds,
                    cornerRadius = 28.dp,
                    lightPosition = dynamicLightPos,
                    darkTheme = darkTheme,
                )
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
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
                        text = "${selectedTab.label} · Offline-First",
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
                                .onSuccess {
                                    profile = it
                                    leaderboardRows = runCatching { repository.listLeaderboard() }
                                        .getOrDefault(leaderboardRows)
                                }
                        }
                    },
                    onStartPlacementTest = { showPlacementTest = true },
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
                    listeningSessions = listeningSessions,
                    writingPrompts = writingPrompts,
                    speakingTopics = speakingTopics,
                    darkTheme = darkTheme,
                    onOpenReadingItem = { itemId ->
                        scope.launch {
                            runCatching {
                                val detail = repository.getReadingPassage(itemId)
                                val hl = repository.listReadingHighlights(itemId)
                                detail to hl
                            }.onSuccess { (detail, hl) ->
                                activeReadingHighlights = hl
                                activeReadingDetail = detail
                            }
                        }
                    },
                    onPrintReadingPdf = { itemId, title -> triggerReadingPrint(itemId, title) },
                    onOpenListeningSession = { session -> activeListeningSession = session },
                    onOpenWritingPrompt = { prompt -> activeWritingPrompt = prompt },
                    onOpenSpeakingTopic = { topic -> activeSpeakingTopic = topic },
                    onJumpToRoadmap = { selectedTab = AppTab.ROADMAP },
                    onComputeBand = { l, r, w, s, callback ->
                        scope.launch {
                            callback(runCatching { repository.computeBand(l, r, w, s) })
                        }
                    },
                )
                AppTab.ERROR_FSRS -> ErrorFsrsTab(
                    stats = stats,
                    dueCards = dueFsrsCards,
                    mistakes = mistakes,
                    installedPacks = installedPacks,
                    darkTheme = darkTheme,
                    onReviewCard = { cardId, rating, cb ->
                        scope.launch {
                            runCatching { repository.reviewFsrsCard(cardId, rating) }
                                .onSuccess { out ->
                                    reloadLocalState()
                                    cb(out)
                                }
                        }
                    },
                    onJumpToRoadmap = { selectedTab = AppTab.ROADMAP },
                )
                AppTab.PROFILE -> ProfileTab(
                    profile = profile,
                    leaderboard = leaderboardRows,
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
                                        "Đang ở bản mới nhất (${res.tag})."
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

            Spacer(modifier = Modifier.height(120.dp))
        }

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

        AnimatedVisibility(
            visible = true,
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
