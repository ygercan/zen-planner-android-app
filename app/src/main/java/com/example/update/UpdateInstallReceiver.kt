package com.example.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.example.R
import com.example.data.PlannerRepository
import com.example.util.forAppLanguage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface InstallEvent {
    data class NeedsConfirmation(val confirmIntent: Intent) : InstallEvent
    data object Succeeded : InstallEvent
    data class Failed(val status: Int, val userMessage: String) : InstallEvent
}

object UpdateInstallBus {
    private val _events = MutableSharedFlow<InstallEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    fun emit(event: InstallEvent) {
        _events.tryEmit(event)
    }
}

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val rawMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty().trim()
        val appContext = context.applicationContext
        val lctx = appContext.forAppLanguage(PlannerRepository(appContext).loadState().appLanguage)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    UpdateInstallBus.emit(InstallEvent.NeedsConfirmation(confirmIntent))
                } else {
                    UpdateInstallBus.emit(
                        InstallEvent.Failed(status, lctx.getString(R.string.upd_recv_confirm_failed))
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                UpdateInstallBus.emit(InstallEvent.Succeeded)
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                UpdateInstallBus.emit(
                    InstallEvent.Failed(
                        status,
                        lctx.getString(R.string.upd_recv_conflict)
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                UpdateInstallBus.emit(
                    InstallEvent.Failed(
                        status,
                        lctx.getString(R.string.upd_recv_blocked)
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                UpdateInstallBus.emit(
                    InstallEvent.Failed(
                        status,
                        lctx.getString(R.string.upd_recv_aborted)
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                UpdateInstallBus.emit(
                    InstallEvent.Failed(
                        status,
                        lctx.getString(R.string.upd_recv_storage)
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                UpdateInstallBus.emit(
                    InstallEvent.Failed(
                        status,
                        lctx.getString(R.string.upd_recv_incompatible)
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_INVALID -> {
                UpdateInstallBus.emit(
                    InstallEvent.Failed(
                        status,
                        lctx.getString(R.string.upd_recv_invalid_apk)
                    )
                )
            }

            else -> {
                val suffix = if (rawMessage.isNotEmpty()) " ($rawMessage)" else ""
                UpdateInstallBus.emit(
                    InstallEvent.Failed(
                        status,
                        lctx.getString(R.string.upd_recv_failed_generic, suffix)
                    )
                )
            }
        }
    }
}
