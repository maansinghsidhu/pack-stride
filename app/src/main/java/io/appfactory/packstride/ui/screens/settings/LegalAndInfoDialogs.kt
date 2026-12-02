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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.appfactory.packstride.platform.DistributionInfo

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
}

@Composable
fun LegalDocumentDialog(docType: LegalDocType, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(docType.title) },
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
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun PrivacyPolicyCopy() {
    Text("Offline-First Guarantee", style = MaterialTheme.typography.titleSmall)
    Text(
        "PackStride stores your gear locker, trips, checklists, and preferences locally on your device. " +
            "There are zero ads, zero behavioral trackers, and zero third-party analytics SDKs.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text("Optional Cloud Sync (${DistributionInfo.CHANNEL})", style = MaterialTheme.typography.titleSmall)
    Text(
        if (DistributionInfo.IS_FOSS) {
            "The FOSS edition contains no internet permission and no cloud or Google Play Services code. " +
                "Backups occur solely when you manually export a JSON file."
        } else {
            "Creating an account or signing in with Google is 100% optional. When you sign in and tap Sync Now, " +
                "your PackStride JSON snapshot and unit preferences are saved strictly under your user ID in " +
                "PackStride's isolated database. You can delete your account and all cloud records anytime in " +
                "Settings -> Account."
        },
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun TermsOfServiceCopy() {
    Text("Using PackStride", style = MaterialTheme.typography.titleSmall)
    Text(
        "PackStride is provided as a field-guide planning and weight calculation tool under the Apache 2.0 " +
            "License. You retain complete ownership of all gear lists, trip checklists, and exported manifests.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text("Weight & Airline Advisories", style = MaterialTheme.typography.titleSmall)
    Text(
        "Airline carry-on and checked weight rules change frequently by fare class and route. Always confirm " +
            "official baggage allowances directly with your airline before departure.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text("Pro Features & Subscriptions", style = MaterialTheme.typography.titleSmall)
    Text(
        "Core offline planning tools remain free. Optional PackStride Pro plans are managed through Google " +
            "Play Subscriptions when billing is enabled.",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun OpenSourceLicensesCopy() {
    Text(
        "PackStride is open-source software licensed under the Apache License, Version 2.0.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        "Core Libraries:\n" +
            "• Kotlin & Kotlinx Coroutines / Serialization (Apache 2.0)\n" +
            "• AndroidX Jetpack Compose, Material 3, Navigation & Glance (Apache 2.0)\n" +
            "• AndroidX Room & DataStore Preferences (Apache 2.0)\n" +
            if (!DistributionInfo.IS_FOSS) {
                "• AndroidX Credentials & Firebase Android SDK (Apache 2.0)"
            } else {
                "• Zero proprietary or telemetry libraries in FOSS builds"
            },
        style = MaterialTheme.typography.bodySmall,
    )
}
