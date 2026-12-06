package io.appfactory.packstride.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.packstride.R
import io.appfactory.packstride.platform.DistributionInfo

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(docType: LegalDocType, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(docType.titleRes)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (docType) {
                    LegalDocType.PRIVACY -> PrivacyPolicyCopy()
                    LegalDocType.TERMS -> TermsOfServiceCopy()
                    LegalDocType.LICENSES -> OpenSourceLicensesCopy()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_close_legal")) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun PrivacyPolicyCopy() {
    val context = LocalContext.current
    val privacyUrl = stringResource(R.string.url_privacy_policy)
    val deleteAccountUrl = stringResource(R.string.url_delete_account)
    Text(stringResource(R.string.legal_privacy_offline_title), style = MaterialTheme.typography.titleSmall)
    Text(
        stringResource(R.string.legal_privacy_offline_body),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        stringResource(R.string.legal_privacy_cloud_title, DistributionInfo.CHANNEL),
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        stringResource(
            if (DistributionInfo.IS_FOSS) R.string.legal_privacy_cloud_foss else R.string.legal_privacy_cloud_play,
        ),
        style = MaterialTheme.typography.bodySmall,
    )
    TextButton(
        onClick = { openExternalUrl(context, privacyUrl) },
        modifier = Modifier.testTag("btn_open_privacy_web"),
    ) {
        Text(stringResource(R.string.legal_btn_privacy_web))
    }
    if (!DistributionInfo.IS_FOSS) {
        TextButton(
            onClick = { openExternalUrl(context, deleteAccountUrl) },
            modifier = Modifier.testTag("btn_open_delete_portal_privacy"),
        ) {
            Text(stringResource(R.string.legal_btn_delete_portal))
        }
    }
}

@Composable
private fun TermsOfServiceCopy() {
    Text(stringResource(R.string.legal_terms_using_title), style = MaterialTheme.typography.titleSmall)
    Text(
        stringResource(R.string.legal_terms_using_body),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(stringResource(R.string.legal_terms_airline_title), style = MaterialTheme.typography.titleSmall)
    Text(
        stringResource(R.string.legal_terms_airline_body),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(stringResource(R.string.legal_terms_pro_title), style = MaterialTheme.typography.titleSmall)
    Text(
        stringResource(R.string.legal_terms_pro_body),
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun OpenSourceLicensesCopy() {
    Text(
        stringResource(R.string.legal_licenses_intro),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        stringResource(
            if (DistributionInfo.IS_FOSS) R.string.legal_licenses_foss_list else R.string.legal_licenses_play_list,
        ),
        style = MaterialTheme.typography.bodySmall,
    )
}
