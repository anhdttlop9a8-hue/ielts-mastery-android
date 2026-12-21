package com.ieltsmastery.app.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.io.File
import java.io.FileInputStream

sealed interface ApkInstallLaunchResult {
    data object SessionCommitted : ApkInstallLaunchResult

    data object PermissionRequired : ApkInstallLaunchResult

    data class Failed(val message: String) : ApkInstallLaunchResult
}

object ApkInstaller {
    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun installVerifiedApk(context: Context, apkFile: File): ApkInstallLaunchResult {
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return ApkInstallLaunchResult.PermissionRequired
        }
        if (!apkFile.exists()) {
            return ApkInstallLaunchResult.Failed("APK file not found: ${apkFile.name}")
        }

        return runCatching {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            val sessionId = packageInstaller.createSession(params)
            val session = packageInstaller.openSession(sessionId)
            session.use { activeSession ->
                FileInputStream(apkFile).use { input ->
                    activeSession.openWrite("ielts_update.apk", 0, apkFile.length()).use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                        activeSession.fsync(output)
                    }
                }
                val callbackIntent = Intent(context, InstallResultReceiver::class.java)
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
                activeSession.commit(pendingIntent.intentSender)
            }
            ApkInstallLaunchResult.SessionCommitted
        }.getOrElse { err ->
            ApkInstallLaunchResult.Failed(err.message ?: "PackageInstaller commit failed")
        }
    }
}
