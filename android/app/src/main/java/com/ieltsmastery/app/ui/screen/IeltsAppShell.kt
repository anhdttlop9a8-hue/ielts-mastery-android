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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import com.ieltsmastery.app.data.AppPreferences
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
import kotlinx.coroutines.launch
import uniffi.ielts_core.BilingualReadingRecord
import uniffi.ielts_core.DailyStepRecord
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.FoundationSummaryRecord
import uniffi.ielts_core.FsrsCardRecord
import uniffi.ielts_core.GrammarLessonRecord
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.IpaSoundRecord
import uniffi.ielts_core.LeaderboardRowRecord
import uniffi.ielts_core.ListeningSessionRecord
import uniffi.ielts_core.MinimalPairRecord
import uniffi.ielts_core.MistakeLogRecord
import uniffi.ielts_core.PackCatalogEntry
import uniffi.ielts_core.PlacementQuestionRecord
import uniffi.ielts_core.PracticeItemSummary
import uniffi.ielts_core.ReadingHighlightRecord
import uniffi.ielts_core.ReadingPassageDetail
import uniffi.ielts_core.SpeakingCueCardRecord
import uniffi.ielts_core.UpdateCheckResult
import uniffi.ielts_core.UserProfileRecord
import uniffi.ielts_core.VocabTopicRecord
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

    val prefs = remember { AppPreferences(context) }
    val repository = remember { CoreRepository(context) }
    val vault = remember { KeystoreVault(context) }
    val authManager = remember { GoogleAuthManager(context, vault) }
    val writingGrader = remember { ByokWritingGrader(vault) }
    val workManager = remember { WorkManager.getInstance(context) }

    val detectedTier = remember { GlassTierResolver.detect(context) }
    var tierOverride by remember { mutableStateOf<GlassTier?>(null) }
    val activeTier = tierOverride ?: detectedTier

    var showOnboarding by remember { mutableStateOf(!prefs.isOnboardingDone()) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(AppTab.TODAY) }
    var selectedPracticeSection by remember { mutableStateOf(PracticeSection.READING) }

    var showPlacementTest by remember { mutableStateOf(false) }
    var showFoundationHub by remember { mutableStateOf(false) }
    var showIpaStudio by remember { mutableStateOf(false) }
    var ipaInitialQuizMode by remember { mutableStateOf(false) }
    var ipaInitialCategory by remember { mutableStateOf("monophthong") }
    var activeGrammarLesson by remember { mutableStateOf<GrammarLessonRecord?>(null) }
    var activeVocabTopic by remember { mutableStateOf<VocabTopicRecord?>(null) }
    var activeBilingualStory by remember { mutableStateOf<BilingualReadingRecord?>(null) }
    var activeReadingDetail by remember { mutableStateOf<ReadingPassageDetail?>(null) }
    var activeReadingHighlights by remember { mutableStateOf<List<ReadingHighlightRecord>>(emptyList()) }
    var activeListeningSession by remember { mutableStateOf<ListeningSessionRecord?>(null) }
    var activeWritingPrompt by remember { mutableStateOf<WritingPromptRecord?>(null) }
    var activeSpeakingTopic by remember { mutableStateOf<SpeakingCueCardRecord?>(null) }

    var profile by remember { mutableStateOf<UserProfileRecord?>(null) }
    var stats by remember { mutableStateOf<DashboardStats?>(null) }
    var foundationSummary by remember { mutableStateOf<FoundationSummaryRecord?>(null) }
    var ipaSounds by remember { mutableStateOf<List<IpaSoundRecord>>(emptyList()) }
    var minimalPairs by remember { mutableStateOf<List<MinimalPairRecord>>(emptyList()) }
    var grammarLessons by remember { mutableStateOf<List<GrammarLessonRecord>>(emptyList()) }
    var vocabTopics by remember { mutableStateOf<List<VocabTopicRecord>>(emptyList()) }
    var bilingualReadings by remember { mutableStateOf<List<BilingualReadingRecord>>(emptyList()) }
    var dailyPlan by remember { mutableStateOf<List<DailyStepRecord>>(emptyList()) }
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
            foundationSummary = repository.getFoundationSummary()
            ipaSounds = repository.getIpaSounds()
            minimalPairs = repository.getMinimalPairs()
            grammarLessons = repository.getGrammarLessons()
            vocabTopics = repository.getVocabTopics()
            bilingualReadings = repository.getBilingualReadings()
            dailyPlan = repository.getBeginnerDailyPlan()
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
                    packStatusMessage = "Đã tìm thấy ${entries.size} gói học liệu mới nhất."
                }
                .onFailure {
                    packStatusMessage = "Chưa kết nối được máy chủ học liệu. Bạn vẫn có thể học các bài đã lưu."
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
                    verifiedApkPath = path
                    dialogStatusMessage = "Đã tải và xác thực bản cập nhật an toàn — sẵn sàng cài đặt."
                }
                WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                    downloadProgress = null
                    verifiedApkPath = null
                    dialogStatusMessage = info.outputData.getString(ApkDownloadWorker.KEY_ERROR)
                        ?: "Tải bản cập nhật không thành công."
                }
                WorkInfo.State.BLOCKED -> Unit
            }
        }
    }

    fun launchDailyStep(step: DailyStepRecord) {
        when (step.actionType) {
            "ipa_mono" -> {
                ipaInitialQuizMode = false
                ipaInitialCategory = "monophthong"
                showIpaStudio = true
            }
            "ipa_diph" -> {
                ipaInitialQuizMode = false
                ipaInitialCategory = "diphthong"
                showIpaStudio = true
            }
            "ipa_cons" -> {
                ipaInitialQuizMode = false
                ipaInitialCategory = "consonant"
                showIpaStudio = true
            }
            "ipa_quiz" -> {
                ipaInitialQuizMode = true
                ipaInitialCategory = "monophthong"
                showIpaStudio = true
            }
            "grammar" -> {
                activeGrammarLesson = grammarLessons.firstOrNull { it.lessonId == step.targetId }
                    ?: grammarLessons.firstOrNull()
            }
            "vocab" -> {
                activeVocabTopic = vocabTopics.firstOrNull { it.topicId == step.targetId }
                    ?: vocabTopics.firstOrNull()
            }
            "bilingual_read" -> {
                activeBilingualStory = bilingualReadings.firstOrNull { it.storyId == step.targetId }
                    ?: bilingualReadings.firstOrNull()
            }
            "listening_beginner" -> {
                activeListeningSession = listeningSessions.firstOrNull { it.itemId == step.targetId }
                    ?: listeningSessions.firstOrNull()
            }
            else -> showFoundationHub = true
        }
    }

    // 1. Friendly First-Launch Onboarding for Beginners (0.0 -> 8.0)
    if (showOnboarding) {
        OnboardingScreen(
            darkTheme = darkTheme,
            onComplete = { curBand, tgtBand, effort, openPlacement ->
                scope.launch {
                    runCatching { repository.updateGoal(curBand, tgtBand, effort) }
                    prefs.setOnboardingDone(true)
                    reloadLocalState()
                    showOnboarding = false
                    selectedTab = AppTab.TODAY
                    if (openPlacement) {
                        showPlacementTest = true
                    }
                }
            },
        )
        return
    }

    // 2. Dedicated Clean Settings Page
    if (showSettings) {
        SettingsScreen(
            darkTheme = darkTheme,
            activeTier = activeTier,
            byokMaskedKey = byokMaskedKey,
            byokProvider = byokProvider,
            isCheckingUpdate = isCheckingUpdate,
            updateStatusMessage = updateStatusMessage,
            onToggleTheme = onToggleTheme,
            onCycleGlassTier = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                tierOverride = when (tierOverride) {
                    null -> GlassTier.TIER_1_FULL_AGSL
                    GlassTier.TIER_1_FULL_AGSL -> GlassTier.TIER_2_LIGHT_GLASS
                    GlassTier.TIER_2_LIGHT_GLASS -> GlassTier.TIER_3_CRISP_FROST
                    GlassTier.TIER_3_CRISP_FROST -> null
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
                                "Đã có bản mới ${res.latestVersionName}"
                            } else {
                                "Bạn đang dùng phiên bản mới nhất."
                            }
                        }
                        .onFailure {
                            updateStatusMessage = "Chưa kiểm tra được bản cập nhật lúc này."
                        }
                    isCheckingUpdate = false
                }
            },
            onRestartOnboarding = {
                showSettings = false
                showOnboarding = true
            },
            onExit = { showSettings = false },
        )
        return
    }

    // 3. Full-Screen Focus Mode Rooms (Stage 1 Foundation lessons + 4 Skills)
    if (showIpaStudio) {
        IpaStudioScreen(
            sounds = ipaSounds,
            minimalPairs = minimalPairs,
            completedIds = foundationSummary?.completedLessonIds?.toSet().orEmpty(),
            darkTheme = darkTheme,
            initialQuizMode = ipaInitialQuizMode,
            initialCategory = ipaInitialCategory,
            onMarkSoundMastered = { soundId ->
                scope.launch {
                    runCatching { repository.completeFoundationLesson(soundId, "ipa", 100) }
                        .onSuccess { foundationSummary = it }
                }
            },
            onCompleteMinimalPairs = { scorePct ->
                scope.launch {
                    runCatching { repository.completeFoundationLesson("ipa-minimal-pairs", "minimal_pair", scorePct) }
                        .onSuccess {
                            foundationSummary = it
                            reloadLocalState()
                        }
                }
            },
            onExit = { showIpaStudio = false },
        )
        return
    }

    val openGrammar = activeGrammarLesson
    if (openGrammar != null) {
        GrammarLessonScreen(
            lesson = openGrammar,
            darkTheme = darkTheme,
            onCompleteLesson = { scorePct ->
                scope.launch {
                    runCatching { repository.completeFoundationLesson(openGrammar.lessonId, "grammar", scorePct) }
                        .onSuccess {
                            foundationSummary = it
                            reloadLocalState()
                        }
                }
            },
            onExit = { activeGrammarLesson = null },
        )
        return
    }

    val openVocab = activeVocabTopic
    if (openVocab != null) {
        VocabLessonScreen(
            topic = openVocab,
            darkTheme = darkTheme,
            onFinishAndSaveToFsrs = { scorePct, cb ->
                scope.launch {
                    val saved = runCatching { repository.importVocabTopicToFsrs(openVocab.topicId) }
                        .getOrDefault(0)
                    runCatching { repository.completeFoundationLesson(openVocab.topicId, "vocab", scorePct) }
                        .onSuccess { foundationSummary = it }
                    reloadLocalState()
                    cb(saved)
                }
            },
            onExit = { activeVocabTopic = null },
        )
        return
    }

    val openBilingual = activeBilingualStory
    if (openBilingual != null) {
        BilingualReadingScreen(
            story = openBilingual,
            darkTheme = darkTheme,
            onSaveVocabToFsrs = { term, sentence, cb ->
                scope.launch {
                    runCatching { repository.addVocabToFsrs(term, sentence) }
                        .onSuccess {
                            reloadLocalState()
                            cb("Đã lưu vào sổ ôn tập từ vựng!")
                        }
                        .onFailure { cb("Chưa lưu được từ này.") }
                }
            },
            onCompleteStory = { scorePct ->
                scope.launch {
                    runCatching {
                        repository.completeFoundationLesson(openBilingual.storyId, "bilingual_read", scorePct)
                    }.onSuccess {
                        foundationSummary = it
                        reloadLocalState()
                    }
                }
            },
            onExit = { activeBilingualStory = null },
        )
        return
    }

    if (showFoundationHub) {
        FoundationHubScreen(
            summary = foundationSummary,
            grammarLessons = grammarLessons,
            vocabTopics = vocabTopics,
            bilingualReadings = bilingualReadings,
            darkTheme = darkTheme,
            onOpenIpaStudio = {
                ipaInitialQuizMode = false
                ipaInitialCategory = "monophthong"
                showIpaStudio = true
            },
            onOpenGrammarLesson = { lesson -> activeGrammarLesson = lesson },
            onOpenVocabTopic = { topic -> activeVocabTopic = topic },
            onOpenBilingualReading = { story -> activeBilingualStory = story },
            onExit = {
                showFoundationHub = false
                scope.launch { reloadLocalState() }
            },
        )
        return
    }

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
                            cb("Đã lưu \"$term\" vào sổ ôn tập!")
                        }
                        .onFailure { cb("Chưa lưu được từ này.") }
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
            onCompleted = {
                if (openListening.itemId == "list-s0-beginner-cafe-uk-us") {
                    scope.launch {
                        runCatching {
                            repository.completeFoundationLesson(openListening.itemId, "listening_beginner", 100)
                        }.onSuccess {
                            foundationSummary = it
                            reloadLocalState()
                        }
                    }
                }
            },
            onExit = {
                activeListeningSession = null
                scope.launch { reloadLocalState() }
            },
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

    // 4. Main 4-Tab Shell (Clean editorial layout — zero global debug header!)
    var navBarBounds by remember { mutableStateOf(Rect.Zero) }
    val scrollState = rememberScrollState()

    val dynamicLightPos = Offset(
        x = if (navBarBounds.width > 0f) {
            navBarBounds.left + navBarBounds.width * (0.15f + 0.23f * selectedTab.ordinal)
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
                    cornerRadius = 30.dp,
                    lightPosition = dynamicLightPos,
                    darkTheme = darkTheme,
                )
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            when (selectedTab) {
                AppTab.TODAY -> TodayTab(
                    profile = profile,
                    stats = stats,
                    foundationSummary = foundationSummary,
                    dailyPlan = dailyPlan,
                    darkTheme = darkTheme,
                    onStartDailyStep = { step -> launchDailyStep(step) },
                    onResetToBeginnerDay1 = {
                        scope.launch {
                            val target = (profile?.targetBand ?: 6.5).coerceAtLeast(5.5)
                            runCatching { repository.updateGoal(2.0, target, "Light 30p") }
                                .onSuccess {
                                    profile = it
                                    reloadLocalState()
                                }
                        }
                    },
                    onOpenReview = {
                        selectedPracticeSection = PracticeSection.VOCAB_FSRS
                        selectedTab = AppTab.PRACTICE
                        scope.launch { scrollState.animateScrollTo(0) }
                    },
                    onOpenPractice = {
                        selectedTab = AppTab.PRACTICE
                        scope.launch { scrollState.animateScrollTo(0) }
                    },
                    onStartPlacementTest = { showPlacementTest = true },
                )

                AppTab.ROADMAP -> RoadmapTab(
                    profile = profile,
                    foundationSummary = foundationSummary,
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
                    onOpenFoundation = { showFoundationHub = true },
                    onOpenPractice = {
                        selectedTab = AppTab.PRACTICE
                        scope.launch { scrollState.animateScrollTo(0) }
                    },
                    onRefreshCatalog = { refreshCatalog() },
                    onInstallPack = { entry ->
                        scope.launch {
                            downloadingPackId = entry.packId
                            packStatusMessage = "Đang tải ${entry.title}..."
                            runCatching { repository.downloadAndInstallPack(entry) }
                                .onSuccess { installed ->
                                    reloadLocalState()
                                    packStatusMessage = "Đã lưu ${installed.title} (${installed.itemCount} bài học)."
                                }
                                .onFailure {
                                    packStatusMessage = "Tải gói chưa thành công, bạn vui lòng thử lại."
                                }
                            downloadingPackId = null
                        }
                    },
                )

                AppTab.PRACTICE -> PracticeTab(
                    selectedSection = selectedPracticeSection,
                    onSelectSection = { selectedPracticeSection = it },
                    bilingualReadings = bilingualReadings,
                    practiceItems = practiceItems,
                    listeningSessions = listeningSessions,
                    writingPrompts = writingPrompts,
                    speakingTopics = speakingTopics,
                    stats = stats,
                    dueCards = dueFsrsCards,
                    mistakes = mistakes,
                    installedPacks = installedPacks,
                    darkTheme = darkTheme,
                    onOpenBilingualReading = { story -> activeBilingualStory = story },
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
                    onReviewCard = { cardId, rating, cb ->
                        scope.launch {
                            runCatching { repository.reviewFsrsCard(cardId, rating) }
                                .onSuccess { out ->
                                    reloadLocalState()
                                    cb(out)
                                }
                        }
                    },
                    onJumpToRoadmap = {
                        selectedTab = AppTab.ROADMAP
                        scope.launch { scrollState.animateScrollTo(0) }
                    },
                    onComputeBand = { l, r, w, s, callback ->
                        scope.launch {
                            callback(runCatching { repository.computeBand(l, r, w, s) })
                        }
                    },
                )

                AppTab.PROFILE -> ProfileTab(
                    profile = profile,
                    stats = stats,
                    leaderboard = leaderboardRows,
                    isOAuthConfigured = authManager.isOAuthConfigured(),
                    authStatusMessage = authStatusMessage,
                    darkTheme = darkTheme,
                    onGoogleSignIn = {
                        scope.launch {
                            authStatusMessage = "Đang kết nối Google..."
                            when (val outcome = authManager.signInWithGoogle(context)) {
                                is GoogleAuthOutcome.Success -> {
                                    profile = repository.linkGoogleAccount(
                                        outcome.googleSub,
                                        outcome.displayName,
                                        outcome.email,
                                    )
                                    authStatusMessage = "Đã đăng nhập (${outcome.displayName})."
                                }
                                is GoogleAuthOutcome.NotConfigured -> authStatusMessage = outcome.message
                                GoogleAuthOutcome.Cancelled -> authStatusMessage = "Đã hủy đăng nhập."
                                is GoogleAuthOutcome.Failed -> authStatusMessage = "Đăng nhập chưa thành công."
                            }
                        }
                    },
                    onSignOut = {
                        scope.launch {
                            authManager.signOut()
                            profile = repository.signOutToGuest()
                            authStatusMessage = "Đã đăng xuất."
                        }
                    },
                    onOpenSettings = { showSettings = true },
                )
            }

            // Generous bottom clearance so scrolling never collides behind the Floating Glass Dock
            Spacer(modifier = Modifier.height(140.dp))
        }

        // Top subtle status bar fade
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.0f),
                        ),
                    ),
                ),
        )

        // Bottom subtle atmospheric veil so content fades softly behind the Floating Liquid Glass Bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.0f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.82f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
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
                .padding(horizontal = 18.dp, vertical = 14.dp),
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
                            dialogStatusMessage = "Đang mở trình cài đặt bản cập nhật..."
                        }
                        ApkInstallLaunchResult.PermissionRequired -> {
                            dialogStatusMessage = "Vui lòng cho phép cài ứng dụng từ nguồn này rồi bấm lại."
                        }
                        is ApkInstallLaunchResult.Failed -> {
                            dialogStatusMessage = "Cài đặt chưa thành công: ${res.message}"
                        }
                    }
                },
                onDismiss = { showUpdateDialog = false },
            )
        }
    }
}
