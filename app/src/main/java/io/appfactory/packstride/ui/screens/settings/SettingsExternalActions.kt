package io.appfactory.packstride.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.appfactory.packstride.BuildConfig
import io.appfactory.packstride.R
import io.appfactory.packstride.data.export.TripManifestRenderer
import io.appfactory.packstride.platform.runCatchingCancellable
import io.appfactory.packstride.ui.common.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

internal fun exportJsonBackup(context: Context, scope: CoroutineScope, viewModel: SettingsViewModel) {
    val appContext = context.applicationContext
    scope.launch {
        runCatchingCancellable {
            val json = withContext(Dispatchers.IO) { viewModel.exportBackupJson() }
            val file =
                withContext(Dispatchers.IO) {
                    TripManifestRenderer.writeTextArtifact(appContext, "packstride-backup.json", json)
                }
            TripManifestRenderer.shareFile(
                context,
                file,
                "application/json",
                context.getString(R.string.share_backup_chooser),
            )
        }.onFailure {
            viewModel.onAction(SettingsAction.ShowStatus(UiText.Resource(R.string.error_export_backup_file)))
        }
    }
}

internal fun openRateApp(context: Context, onStatus: (UiText) -> Unit) {
    val pkg = context.packageName
    val opened =
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
        }.recoverCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")),
            )
        }.isSuccess
    if (!opened) onStatus(UiText.Resource(R.string.status_rate_app_fallback))
}

internal fun sharePackStrideApp(context: Context, onStatus: (UiText) -> Unit) {
    val shareText = context.getString(R.string.share_app_text)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_app_chooser)))
    }.onFailure {
        onStatus(UiText.Resource(R.string.error_no_share_handler))
    }
}

internal fun sendFeedback(context: Context, onStatus: (UiText) -> Unit) {
    val intent =
        Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:maanindersinghsidhu@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feedback_email_subject, BuildConfig.VERSION_NAME))
        }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
        onStatus(UiText.Resource(R.string.status_feedback_fallback))
    }
}
