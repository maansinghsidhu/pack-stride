package io.appfactory.packstride.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.appfactory.packstride.BuildConfig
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
            viewModel.onAction(SettingsAction.ShowStatus("Could not read selected backup file."))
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
            TripManifestRenderer.shareFile(context, file, "application/json", "Export PackStride Backup")
        }.onFailure {
            viewModel.onAction(SettingsAction.ShowStatus("Unable to export backup file."))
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
        viewModel.onAction(SettingsAction.ShowStatus("Cleared $removed cached export files."))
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
    if (!opened) onStatus("Rate PackStride on Google Play or F-Droid!")
}

internal fun sharePackStrideApp(context: Context, onStatus: (String) -> Unit) {
    val shareText =
        "Dial in your ultralight backpacking & carry-on pack weights offline with PackStride: " +
            "https://github.com/maansinghsidhu/pack-stride"
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share PackStride"))
    }.onFailure {
        onStatus("No share handler found on this device.")
    }
}

internal fun sendFeedback(context: Context, onStatus: (String) -> Unit) {
    val intent =
        Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:support@appfactory.io")
            putExtra(Intent.EXTRA_SUBJECT, "PackStride v${BuildConfig.VERSION_NAME} Feedback")
        }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
        onStatus("Email support@appfactory.io or open an issue on GitHub.")
    }
}
