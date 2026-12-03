package io.appfactory.packstride.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.appfactory.packstride.BuildConfig
import io.appfactory.packstride.R
import io.appfactory.packstride.data.export.TripManifestRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal fun importBackupUri(context: Context, uri: Uri, scope: CoroutineScope, viewModel: SettingsViewModel) {
    scope.launch {
        val content =
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
            }.getOrNull()
        if (!content.isNullOrBlank()) {
            viewModel.onAction(SettingsAction.RestoreBackup(content))
        } else {
            viewModel.onAction(SettingsAction.ShowStatus(context.getString(R.string.error_read_backup_file)))
        }
    }
}

internal fun exportJsonBackup(context: Context, scope: CoroutineScope, viewModel: SettingsViewModel) {
    scope.launch {
        runCatching {
            val json = withContext(Dispatchers.IO) { viewModel.exportBackupJson() }
            val file =
                withContext(Dispatchers.IO) {
                    TripManifestRenderer.writeTextArtifact(context, "packstride-backup.json", json)
                }
            TripManifestRenderer.shareFile(
                context,
                file,
                "application/json",
                context.getString(R.string.share_backup_chooser),
            )
        }.onFailure {
            viewModel.onAction(SettingsAction.ShowStatus(context.getString(R.string.error_export_backup_file)))
        }
    }
}

internal fun clearExportCache(context: Context, scope: CoroutineScope, viewModel: SettingsViewModel) {
    scope.launch {
        val removed =
            withContext(Dispatchers.IO) {
                var count = 0
                listOf(File(context.cacheDir, "exports"), File(context.filesDir, "exports")).forEach { dir ->
                    if (dir.exists()) {
                        dir.listFiles()?.forEach { file ->
                            if (file.delete()) count++
                        }
                    }
                }
                count
            }
        viewModel.onAction(SettingsAction.ShowStatus(context.getString(R.string.status_cleared_export_cache, removed)))
    }
}

internal fun openRateApp(context: Context, onStatus: (String) -> Unit) {
    val pkg = context.packageName
    val opened =
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
        }.recoverCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")),
            )
        }.isSuccess
    if (!opened) onStatus(context.getString(R.string.status_rate_app_fallback))
}

internal fun sharePackStrideApp(context: Context, onStatus: (String) -> Unit) {
    val shareText = context.getString(R.string.share_app_text)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_app_chooser)))
    }.onFailure {
        onStatus(context.getString(R.string.error_no_share_handler))
    }
}

internal fun sendFeedback(context: Context, onStatus: (String) -> Unit) {
    val intent =
        Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:support@appfactory.io")
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feedback_email_subject, BuildConfig.VERSION_NAME))
        }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
        onStatus(context.getString(R.string.status_feedback_fallback))
    }
}
