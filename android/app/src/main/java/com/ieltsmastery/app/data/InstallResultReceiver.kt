package com.ieltsmastery.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirmIntent)
                }
                _lastStatus.value = "Đang chờ bạn xác nhận cài đặt bản cập nhật..."
            }
            PackageInstaller.STATUS_SUCCESS -> {
                _lastStatus.value = "Cài đặt bản cập nhật thành công!"
            }
            else -> {
                _lastStatus.value = "Cài đặt chưa hoàn tất ($status): $message"
            }
        }
    }

    companion object {
        private val _lastStatus = MutableStateFlow<String?>(null)
        val lastStatus: StateFlow<String?> = _lastStatus.asStateFlow()
    }
}
