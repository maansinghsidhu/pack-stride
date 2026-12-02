package io.appfactory.packstride.platform

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 * Contains zero Firebase, Google Sign-In, or network dependencies.
 */
class PlatformAccountAuthRepository() : AccountAuthRepository {
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : this()

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _syncStatus =
        MutableStateFlow(
            CloudSyncStatus(
                isSupported = false,
                status = SyncStateStatus.IDLE,
                message = "100% offline FOSS edition — use local JSON export & restore.",
            ),
        )
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAccount: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the 100% offline FOSS edition."))

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the 100% offline FOSS edition."))

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the 100% offline FOSS edition."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the 100% offline FOSS edition."))

    override suspend fun syncNow(backupJson: String, itemCount: Int, preferencesMap: Map<String, Any>): Result<Long> =
        Result.failure(UnsupportedOperationException("Use local JSON backup in the offline FOSS edition."))

    override suspend fun fetchLatestCloudBackup(): Result<String?> = Result.success(null)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun deleteAccount(): Result<DeleteAccountResult> {
        _accountState.value = AccountState.SignedOut
        return Result.success(DeleteAccountResult.Deleted)
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}
