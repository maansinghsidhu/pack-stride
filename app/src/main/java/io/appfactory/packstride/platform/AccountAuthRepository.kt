package io.appfactory.packstride.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthProviderType {
    GOOGLE,
    EMAIL_PASSWORD,
    PREVIEW,
    LOCAL_FOSS,
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val providerType: AuthProviderType = AuthProviderType.PREVIEW,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

enum class SyncStateStatus {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
}

data class CloudSyncStatus(
    val isSupported: Boolean = false,
    val status: SyncStateStatus = SyncStateStatus.IDLE,
    val lastSyncedAtEpochMs: Long? = null,
    val message: String? = null,
)

sealed interface DeleteAccountResult {
    data object Deleted : DeleteAccountResult

    data class RequiresRecentLogin(val providerType: AuthProviderType, val email: String) : DeleteAccountResult
}

/**
 * Optional Google OAuth + Email/Password + Cloud Sync abstraction.
 * Never blocks offline-first launch; `foss` operates 100% locally without network dependencies,
 * while `play` uses Credential Manager + isolated Firebase Auth Tenant + Named Firestore Database
 * (with automatic Local Preview fallback when `google-services.json` is absent).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val syncStatus: StateFlow<CloudSyncStatus>
    val isFirebaseConfigured: Boolean
    val supportsCloudAccount: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn> = signInWithGoogle(activity)

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun syncNow(backupJson: String, itemCount: Int, preferencesMap: Map<String, Any>): Result<Long>

    suspend fun fetchLatestCloudBackup(): Result<String?>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun deleteAccount(): Result<DeleteAccountResult>

    suspend fun signOut()
}
