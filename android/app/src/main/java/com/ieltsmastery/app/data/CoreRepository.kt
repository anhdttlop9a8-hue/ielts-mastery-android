package com.ieltsmastery.app.data

import android.content.Context
import android.os.Build
import com.ieltsmastery.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.ielts_core.BandCalculationResult
import uniffi.ielts_core.BilingualReadingRecord
import uniffi.ielts_core.CoreDiagnostics
import uniffi.ielts_core.DailyStepRecord
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.FoundationSummaryRecord
import uniffi.ielts_core.FsrsCardRecord
import uniffi.ielts_core.FsrsReviewOutcome
import uniffi.ielts_core.GrammarLessonRecord
import uniffi.ielts_core.IeltsCoreEngine
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.IpaSoundRecord
import uniffi.ielts_core.LeaderboardRowRecord
import uniffi.ielts_core.ListeningSessionRecord
import uniffi.ielts_core.MinimalPairRecord
import uniffi.ielts_core.MistakeLogRecord
import uniffi.ielts_core.PackCatalogEntry
import uniffi.ielts_core.PlacementAnswerInput
import uniffi.ielts_core.PlacementQuestionRecord
import uniffi.ielts_core.PlacementResultRecord
import uniffi.ielts_core.PracticeItemSummary
import uniffi.ielts_core.ReadingAnswerInput
import uniffi.ielts_core.ReadingHighlightRecord
import uniffi.ielts_core.ReadingPassageDetail
import uniffi.ielts_core.ReadingSubmissionResult
import uniffi.ielts_core.SessionXpClaimResult
import uniffi.ielts_core.SpeakingCueCardRecord
import uniffi.ielts_core.UpdateCheckResult
import uniffi.ielts_core.UserProfileRecord
import uniffi.ielts_core.VocabTopicRecord
import uniffi.ielts_core.WordLookupRecord
import uniffi.ielts_core.WritingPromptRecord
import uniffi.ielts_core.calculateOverallBand
import uniffi.ielts_core.checkUpdateManifest
import uniffi.ielts_core.coreDiagnostics
import uniffi.ielts_core.listBeginnerDailyPlan
import uniffi.ielts_core.listBilingualReadings
import uniffi.ielts_core.listGrammarLessons
import uniffi.ielts_core.listIpaSounds
import uniffi.ielts_core.listListeningSessions
import uniffi.ielts_core.listMinimalPairs
import uniffi.ielts_core.listPlacementQuestions
import uniffi.ielts_core.listSpeakingTopics
import uniffi.ielts_core.listVocabTopics
import uniffi.ielts_core.listWritingPrompts
import uniffi.ielts_core.lookupEnglishWord
import uniffi.ielts_core.parsePackCatalog
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class CoreRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "ielts_core.db")
    private val packsDir = File(appContext.filesDir, "packs").apply { mkdirs() }
    private val engine: IeltsCoreEngine by lazy {
        IeltsCoreEngine.open(dbFile.absolutePath)
    }

    suspend fun getProfile(): UserProfileRecord = withContext(Dispatchers.IO) {
        engine.getProfile()
    }

    suspend fun linkGoogleAccount(
        googleSub: String,
        displayName: String,
        email: String?,
    ): UserProfileRecord = withContext(Dispatchers.IO) {
        engine.linkGoogleAccount(googleSub, displayName, email)
    }

    suspend fun signOutToGuest(): UserProfileRecord = withContext(Dispatchers.IO) {
        engine.signOutToGuest()
    }

    suspend fun updateGoal(
        currentBand: Double,
        targetBand: Double,
        effortTier: String,
    ): UserProfileRecord = withContext(Dispatchers.IO) {
        engine.updateGoal(currentBand, targetBand, effortTier)
    }

    suspend fun listInstalledPacks(): List<InstalledPackRecord> = withContext(Dispatchers.IO) {
        engine.listInstalledPacks()
    }

    suspend fun listPracticeItems(): List<PracticeItemSummary> = withContext(Dispatchers.IO) {
        engine.listPracticeItems()
    }

    suspend fun getDashboardStats(): DashboardStats = withContext(Dispatchers.IO) {
        engine.getDashboardStats()
    }

    suspend fun getReadingPassage(itemId: String): ReadingPassageDetail = withContext(Dispatchers.IO) {
        engine.getReadingPassage(itemId)
    }

    suspend fun submitReadingAnswers(
        itemId: String,
        answers: List<ReadingAnswerInput>,
    ): ReadingSubmissionResult = withContext(Dispatchers.IO) {
        engine.submitReadingAnswers(itemId, answers)
    }

    suspend fun saveReadingHighlight(
        itemId: String,
        startUtf16: Int,
        endUtf16: Int,
        colorKey: String,
        note: String,
    ): ReadingHighlightRecord = withContext(Dispatchers.IO) {
        engine.saveReadingHighlight(itemId, startUtf16, endUtf16, colorKey, note)
    }

    suspend fun listReadingHighlights(itemId: String): List<ReadingHighlightRecord> = withContext(Dispatchers.IO) {
        engine.listReadingHighlights(itemId)
    }

    suspend fun deleteReadingHighlight(highlightId: String) = withContext(Dispatchers.IO) {
        engine.deleteReadingHighlight(highlightId)
    }

    suspend fun addVocabToFsrs(term: String, contextSentence: String): FsrsCardRecord = withContext(Dispatchers.IO) {
        engine.addVocabToFsrs(term, contextSentence)
    }

    suspend fun listFsrsCards(onlyDue: Boolean, limit: Int = 40): List<FsrsCardRecord> = withContext(Dispatchers.IO) {
        engine.listFsrsCards(onlyDue, limit)
    }

    suspend fun reviewFsrsCard(cardId: String, rating: Int): FsrsReviewOutcome = withContext(Dispatchers.IO) {
        engine.reviewFsrsCard(cardId, rating)
    }

    suspend fun listMistakeLogs(limit: Int = 30): List<MistakeLogRecord> = withContext(Dispatchers.IO) {
        engine.listMistakeLogs(limit)
    }

    suspend fun exportReadingExamHtml(
        itemId: String,
        includeAnswerKey: Boolean = true,
    ): String = withContext(Dispatchers.IO) {
        engine.exportReadingExamHtml(itemId, includeAnswerKey)
    }

    suspend fun getListeningSessions(): List<ListeningSessionRecord> = withContext(Dispatchers.IO) {
        listListeningSessions()
    }

    suspend fun getWritingPrompts(): List<WritingPromptRecord> = withContext(Dispatchers.IO) {
        listWritingPrompts()
    }

    suspend fun getSpeakingTopics(): List<SpeakingCueCardRecord> = withContext(Dispatchers.IO) {
        listSpeakingTopics()
    }

    suspend fun getPlacementQuestions(): List<PlacementQuestionRecord> = withContext(Dispatchers.IO) {
        listPlacementQuestions()
    }

    suspend fun submitPlacementTest(
        answers: List<PlacementAnswerInput>,
    ): PlacementResultRecord = withContext(Dispatchers.IO) {
        engine.submitPlacementTest(answers)
    }

    suspend fun recordVerifiedSessionXp(
        sessionKey: String,
        skill: String,
        durationSecs: Int,
        accuracyPct: Int,
    ): SessionXpClaimResult = withContext(Dispatchers.IO) {
        engine.recordVerifiedSessionXp(sessionKey, skill, durationSecs, accuracyPct)
    }

    suspend fun listLeaderboard(): List<LeaderboardRowRecord> = withContext(Dispatchers.IO) {
        engine.listLeaderboard()
    }

    suspend fun getIpaSounds(): List<IpaSoundRecord> = withContext(Dispatchers.IO) {
        listIpaSounds()
    }

    suspend fun getMinimalPairs(): List<MinimalPairRecord> = withContext(Dispatchers.IO) {
        listMinimalPairs()
    }

    suspend fun getGrammarLessons(): List<GrammarLessonRecord> = withContext(Dispatchers.IO) {
        listGrammarLessons()
    }

    suspend fun getVocabTopics(): List<VocabTopicRecord> = withContext(Dispatchers.IO) {
        listVocabTopics()
    }

    suspend fun getFoundationSummary(): FoundationSummaryRecord = withContext(Dispatchers.IO) {
        engine.getFoundationSummary()
    }

    suspend fun completeFoundationLesson(
        lessonId: String,
        category: String,
        scorePct: Int = 100,
    ): FoundationSummaryRecord = withContext(Dispatchers.IO) {
        engine.completeFoundationLesson(lessonId, category, scorePct)
    }

    suspend fun importVocabTopicToFsrs(topicId: String): Int = withContext(Dispatchers.IO) {
        engine.importVocabTopicToFsrs(topicId)
    }

    suspend fun getBilingualReadings(): List<BilingualReadingRecord> = withContext(Dispatchers.IO) {
        listBilingualReadings()
    }

    suspend fun lookupWord(word: String): WordLookupRecord? = withContext(Dispatchers.IO) {
        lookupEnglishWord(word)
    }

    suspend fun getBeginnerDailyPlan(): List<DailyStepRecord> = withContext(Dispatchers.IO) {
        listBeginnerDailyPlan()
    }

    suspend fun computeBand(
        listening: Double,
        reading: Double,
        writing: Double,
        speaking: Double,
    ): Pair<BandCalculationResult, CoreDiagnostics> = withContext(Dispatchers.IO) {
        calculateOverallBand(listening, reading, writing, speaking) to coreDiagnostics()
    }

    suspend fun fetchPackCatalog(): List<PackCatalogEntry> = withContext(Dispatchers.IO) {
        val releaseUrl = "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest/download/pack-catalog.json"
        val fallbackUrl = "https://raw.githubusercontent.com/${BuildConfig.GITHUB_REPO}" +
            "/main/content-packs/pack-catalog.json"
        val json = runCatching { httpGetString(releaseUrl) }
            .recoverCatching { httpGetString(fallbackUrl) }
            .getOrThrow()
        parsePackCatalog(json)
    }

    suspend fun downloadAndInstallPack(entry: PackCatalogEntry): InstalledPackRecord = withContext(Dispatchers.IO) {
        val targetFile = File(packsDir, "${entry.packId}.pack")
        val tempFile = File(packsDir, "${entry.packId}.pack.tmp")
        try {
            httpDownloadFile(entry.downloadUrl, tempFile)
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            engine.verifyAndInstallPack(targetFile.absolutePath, entry.sha256)
        } catch (err: Exception) {
            tempFile.delete()
            targetFile.delete()
            throw err
        }
    }

    suspend fun checkForAppUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val url = "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest/download/latest.json"
        val json = httpGetString(url)
        checkUpdateManifest(
            latestJson = json,
            currentVersionCode = BuildConfig.VERSION_CODE,
            deviceSdk = Build.VERSION.SDK_INT,
        )
    }

    private fun httpGetString(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 20_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "IeltsMasteryAndroid/${BuildConfig.VERSION_NAME}")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from $urlString")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpDownloadFile(urlString: String, outFile: File) {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "IeltsMasteryAndroid/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code downloading $urlString")
            }
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}
