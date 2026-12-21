package com.ieltsmastery.app.data

import android.content.Context
import android.os.Build
import com.ieltsmastery.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.ielts_core.BandCalculationResult
import uniffi.ielts_core.CoreDiagnostics
import uniffi.ielts_core.DashboardStats
import uniffi.ielts_core.IeltsCoreEngine
import uniffi.ielts_core.InstalledPackRecord
import uniffi.ielts_core.PackCatalogEntry
import uniffi.ielts_core.PracticeItemSummary
import uniffi.ielts_core.UpdateCheckResult
import uniffi.ielts_core.UserProfileRecord
import uniffi.ielts_core.calculateOverallBand
import uniffi.ielts_core.checkUpdateManifest
import uniffi.ielts_core.coreDiagnostics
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
