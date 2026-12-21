package com.ieltsmastery.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ieltsmastery.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.ielts_core.verifyFileSha256
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads a release APK in the background via WorkManager and enforces a 100% SHA-256
 * verification inside Rust (`ielts_core::verify_file_sha256`) before exposing the APK path.
 */
class ApkDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val apkUrl = inputData.getString(KEY_APK_URL)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Missing APK URL"))
        val expectedSha = inputData.getString(KEY_EXPECTED_SHA256)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Missing SHA-256"))
        val tag = inputData.getString(KEY_TAG) ?: "latest"

        val updatesDir = File(applicationContext.cacheDir, "apk-updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "ielts-mastery-$tag.apk")

        try {
            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 45_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "IeltsMasteryAndroid/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(workDataOf(KEY_ERROR to "HTTP $code"))
                }
                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                val buffer = ByteArray(32 * 1024)
                conn.inputStream.use { input ->
                    FileOutputStream(apkFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                setProgress(workDataOf(KEY_PROGRESS to pct))
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            // Mandatory 100% SHA-256 digest match inside Rust Core before installation is allowed
            val verifiedDigest = verifyFileSha256(apkFile.absolutePath, expectedSha)
            setProgress(workDataOf(KEY_PROGRESS to 100))

            Result.success(
                workDataOf(
                    KEY_APK_PATH to apkFile.absolutePath,
                    KEY_VERIFIED_SHA256 to verifiedDigest,
                ),
            )
        } catch (err: Exception) {
            apkFile.delete()
            Result.failure(workDataOf(KEY_ERROR to (err.message ?: "Download or SHA-256 verification failed")))
        }
    }

    companion object {
        const val KEY_APK_URL = "apk_url"
        const val KEY_EXPECTED_SHA256 = "expected_sha256"
        const val KEY_TAG = "tag"
        const val KEY_PROGRESS = "progress"
        const val KEY_APK_PATH = "apk_path"
        const val KEY_VERIFIED_SHA256 = "verified_sha256"
        const val KEY_ERROR = "error"

        fun buildInput(apkUrl: String, expectedSha256: String, tag: String): Data = workDataOf(
            KEY_APK_URL to apkUrl,
            KEY_EXPECTED_SHA256 to expectedSha256,
            KEY_TAG to tag,
        )
    }
}
