package io.appfactory.packstride.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.packstride.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Play-flavor Google OAuth (Credential Manager), Email/Password Firebase Auth, and
 * isolated Cloud Sync repository.
 *
 * Strictly enforces:
 * - Auth Tenant: `BuildConfig.FIREBASE_TENANT_ID` (`pack-stride-i3fsp`)
 * - Named Firestore DB: `BuildConfig.FIRESTORE_DATABASE_ID` (`pack-stride`)
 * - Safe Local Preview fallback when `google-services.json` is absent in public CI.
 */
class PlatformAccountAuthRepository(private val context: Context) : AccountAuthRepository {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _syncStatus =
        MutableStateFlow(
            CloudSyncStatus(
                isSupported = true,
                status = SyncStateStatus.IDLE,
                lastSyncedAtEpochMs = prefs.getLong(KEY_LAST_SYNCED_MS, -1L).takeIf { it > 0L },
            ),
        )
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    override val supportsCloudAccount: Boolean = true
    private var lastReauthEpochMs: Long = 0L

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private val isFirebaseAppReady: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override val isFirebaseConfigured: Boolean
        get() = resolveWebClientId().isNotBlank() && isFirebaseAppReady

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        check(configuredTenantId.isNotEmpty()) { "FIREBASE_TENANT_ID must be configured for Play flavor." }
        if (tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    private fun isolatedFirestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        check(dbId.isNotEmpty()) { "FIRESTORE_DATABASE_ID must be configured for Play flavor." }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    init {
        if (isFirebaseAppReady) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value = user.toSignedInState()
            }
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        if (!isFirebaseConfigured || activity == null) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-google-user",
                    displayName = "Trail Preview",
                    email = "preview@packstride.local",
                    provider = "Google Preview (Offline)",
                    providerType = AuthProviderType.PREVIEW,
                    isPreviewSession = true,
                )
            lastReauthEpochMs = System.currentTimeMillis()
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val googleCred = requestGoogleCredential(activity)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Sign-in succeeded but account profile was missing." }
            lastReauthEpochMs = System.currentTimeMillis()
            val signedIn = user.toSignedInState(fallbackName = googleCred.displayName, fallbackEmail = googleCred.id)
            _accountState.value = signedIn
            signedIn
        }.mapFriendlyError()
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        validateCredentials(cleanEmail, password)?.let { return Result.failure(IllegalArgumentException(it)) }

        if (!isFirebaseAppReady) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-${cleanEmail.hashCode()}",
                    displayName = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                    email = cleanEmail,
                    provider = "Email Preview (Offline)",
                    providerType = AuthProviderType.PREVIEW,
                    isPreviewSession = true,
                )
            lastReauthEpochMs = System.currentTimeMillis()
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val authResult = tenantAuth().signInWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(authResult.user) { "Sign-in succeeded but profile was unavailable." }
            lastReauthEpochMs = System.currentTimeMillis()
            val signedIn = user.toSignedInState(fallbackEmail = cleanEmail)
            _accountState.value = signedIn
            signedIn
        }.mapFriendlyError()
    }

    override suspend fun createAccountWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanName = displayName.trim()
        validateCredentials(cleanEmail, password)?.let { return Result.failure(IllegalArgumentException(it)) }

        if (!isFirebaseAppReady) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-${cleanEmail.hashCode()}",
                    displayName = cleanName.ifBlank { cleanEmail.substringBefore("@") },
                    email = cleanEmail,
                    provider = "Email Preview (Offline)",
                    providerType = AuthProviderType.PREVIEW,
                    isPreviewSession = true,
                )
            lastReauthEpochMs = System.currentTimeMillis()
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val authResult = tenantAuth().createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(authResult.user) { "Account created but profile was unavailable." }
            if (cleanName.isNotBlank()) {
                user.updateProfile(userProfileChangeRequest { this.displayName = cleanName }).await()
            }
            lastReauthEpochMs = System.currentTimeMillis()
            val signedIn = user.toSignedInState(fallbackName = cleanName.ifBlank { null }, fallbackEmail = cleanEmail)
            _accountState.value = signedIn
            signedIn
        }.mapFriendlyError()
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address first."))
        }
        if (!isFirebaseAppReady) return Result.success(Unit)
        return runCatching {
            tenantAuth().sendPasswordResetEmail(cleanEmail).await()
            Unit
        }.mapFriendlyError()
    }

    override suspend fun syncNow(backupJson: String, itemCount: Int, preferencesMap: Map<String, Any>): Result<Long> {
        val signedIn =
            _accountState.value as? AccountState.SignedIn
                ?: return Result.failure(IllegalStateException("Sign in first to sync your gear and trips."))
        if (backupJson.length > MAX_PAYLOAD_CHARS) {
            return Result.failure(
                IllegalArgumentException("Backup snapshot exceeds the 512 KB cloud limit. Export local JSON instead."),
            )
        }
        val nowMs = System.currentTimeMillis()
        _syncStatus.value = _syncStatus.value.copy(status = SyncStateStatus.SYNCING, message = null)

        if (signedIn.isPreviewSession || !isFirebaseAppReady) {
            prefs.edit().putLong(KEY_LAST_SYNCED_MS, nowMs).apply()
            _syncStatus.value =
                CloudSyncStatus(
                    isSupported = true,
                    status = SyncStateStatus.SYNCED,
                    lastSyncedAtEpochMs = nowMs,
                    message = "Preview snapshot saved ($itemCount records)",
                )
            return Result.success(nowMs)
        }

        return runCatching {
            val db = isolatedFirestore()
            val userDoc = db.collection(COLLECTION_USERS).document(signedIn.uid)
            val backupPayload =
                mapOf(
                    "updatedAtMs" to nowMs,
                    "payloadJson" to backupJson,
                    "itemCount" to itemCount.coerceIn(0, MAX_ITEM_COUNT),
                )
            val prefsPayload =
                buildMap<String, Any> {
                    put("updatedAtMs", nowMs)
                    preferencesMap.entries.take(MAX_PREF_KEYS - 1).forEach { (k, v) -> put(k, v) }
                }
            val batch = db.batch()
            batch.set(userDoc.collection(COLLECTION_BACKUPS).document(DOC_LATEST_BACKUP), backupPayload)
            batch.set(userDoc.collection(COLLECTION_PREFERENCES).document(DOC_APP_PREFS), prefsPayload)
            batch.commit().await()

            prefs.edit().putLong(KEY_LAST_SYNCED_MS, nowMs).apply()
            _syncStatus.value =
                CloudSyncStatus(
                    isSupported = true,
                    status = SyncStateStatus.SYNCED,
                    lastSyncedAtEpochMs = nowMs,
                    message = "Synced $itemCount records to PackStride cloud",
                )
            nowMs
        }.onFailure { err ->
            _syncStatus.value =
                _syncStatus.value.copy(
                    status = SyncStateStatus.ERROR,
                    message = mapFriendlyAuthMessage(err),
                )
        }.mapFriendlyError()
    }

    override suspend fun fetchLatestCloudBackup(): Result<String?> {
        val signedIn =
            _accountState.value as? AccountState.SignedIn
                ?: return Result.failure(IllegalStateException("Sign in first to restore from cloud."))
        if (signedIn.isPreviewSession || !isFirebaseAppReady) {
            return Result.success(null)
        }
        return runCatching {
            val snap =
                isolatedFirestore()
                    .collection(COLLECTION_USERS)
                    .document(signedIn.uid)
                    .collection(COLLECTION_BACKUPS)
                    .document(DOC_LATEST_BACKUP)
                    .get()
                    .await()
            snap.getString("payloadJson")
        }.mapFriendlyError()
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        if (!isFirebaseConfigured || activity == null) {
            lastReauthEpochMs = System.currentTimeMillis()
            return Result.success(Unit)
        }
        val user =
            tenantAuth().currentUser
                ?: return Result.failure(IllegalStateException("No signed-in account found."))
        return runCatching {
            val googleCred = requestGoogleCredential(activity)
            val credential = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            user.reauthenticate(credential).await()
            lastReauthEpochMs = System.currentTimeMillis()
            Unit
        }.mapFriendlyError()
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your current password to continue."))
        }
        if (!isFirebaseAppReady) {
            lastReauthEpochMs = System.currentTimeMillis()
            return Result.success(Unit)
        }
        val user =
            tenantAuth().currentUser
                ?: return Result.failure(IllegalStateException("No signed-in account found."))
        val email =
            user.email
                ?: return Result.failure(IllegalStateException("This account does not use a password."))
        return runCatching {
            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()
            lastReauthEpochMs = System.currentTimeMillis()
            Unit
        }.mapFriendlyError()
    }

    override suspend fun deleteAccount(): Result<DeleteAccountResult> {
        val currentState =
            _accountState.value as? AccountState.SignedIn
                ?: return Result.success(DeleteAccountResult.Deleted)

        if (!isFirebaseAppReady || currentState.isPreviewSession) {
            clearSessionState()
            return Result.success(DeleteAccountResult.Deleted)
        }

        val user = tenantAuth().currentUser
        if (user == null) {
            clearSessionState()
            return Result.success(DeleteAccountResult.Deleted)
        }

        val providerType = user.resolveProviderType()
        if (!hasRecentLogin(user)) {
            return Result.success(DeleteAccountResult.RequiresRecentLogin(providerType, user.email.orEmpty()))
        }

        val cloudCleanup = deleteUserFirestoreDocs(user.uid)
        if (cloudCleanup.isFailure) {
            return Result.failure(
                IllegalStateException(
                    "Could not remove cloud backups before deleting your account. Check your connection and retry.",
                    cloudCleanup.exceptionOrNull(),
                ),
            )
        }

        return try {
            user.delete().await()
            clearSessionState()
            Result.success(DeleteAccountResult.Deleted)
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.success(DeleteAccountResult.RequiresRecentLogin(providerType, user.email.orEmpty()))
        } catch (error: Throwable) {
            Result.failure(IllegalStateException(mapFriendlyAuthMessage(error), error))
        }
    }

    override suspend fun signOut() {
        if (isFirebaseAppReady) {
            tenantAuth().signOut()
        }
        clearSessionState()
    }

    private suspend fun deleteUserFirestoreDocs(uid: String): Result<Unit> = runCatching {
        val db = isolatedFirestore()
        val userDoc = db.collection(COLLECTION_USERS).document(uid)
        val backups = userDoc.collection(COLLECTION_BACKUPS).get().await()
        val preferences = userDoc.collection(COLLECTION_PREFERENCES).get().await()
        val batch = db.batch()
        backups.documents.forEach { batch.delete(it.reference) }
        preferences.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
        Unit
    }

    private fun clearSessionState() {
        lastReauthEpochMs = 0L
        prefs.edit().remove(KEY_LAST_SYNCED_MS).apply()
        _syncStatus.value = CloudSyncStatus(isSupported = true, status = SyncStateStatus.IDLE)
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun requestGoogleCredential(activity: Activity): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(resolveWebClientId())
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val credentialManager = CredentialManager.create(activity)
        val response = credentialManager.getCredential(activity, request)
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    private fun hasRecentLogin(user: FirebaseUser): Boolean {
        val cutoff = System.currentTimeMillis() - RECENT_LOGIN_MAX_AGE_MS
        val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
        return lastReauthEpochMs >= cutoff || lastSignIn >= cutoff
    }

    private fun FirebaseUser.resolveProviderType(): AuthProviderType {
        val isGoogle = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        return if (isGoogle) AuthProviderType.GOOGLE else AuthProviderType.EMAIL_PASSWORD
    }

    private fun FirebaseUser.toSignedInState(
        fallbackName: String? = null,
        fallbackEmail: String? = null,
    ): AccountState.SignedIn {
        val type = resolveProviderType()
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: fallbackEmail.orEmpty()
        val resolvedName =
            displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName?.takeIf { it.isNotBlank() }
                ?: resolvedEmail.substringBefore("@").ifBlank { "Trail Hiker" }
        val providerLabel = if (type == AuthProviderType.GOOGLE) "Google · Cloud Sync" else "Email · Cloud Sync"
        return AccountState.SignedIn(
            uid = uid,
            displayName = resolvedName,
            email = resolvedEmail,
            provider = providerLabel,
            providerType = type,
            isPreviewSession = false,
        )
    }

    private fun validateCredentials(email: String, password: String): String? = when {
        !EMAIL_REGEX.matches(email) -> "Enter a valid email address."
        password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters."
        else -> null
    }

    private fun <T> Result<T>.mapFriendlyError(): Result<T> = recoverCatching { error ->
        throw IllegalStateException(mapFriendlyAuthMessage(error), error)
    }

    private fun mapFriendlyAuthMessage(error: Throwable): String = when (error) {
        is IllegalArgumentException -> error.message ?: "Check your details and try again."
        is GetCredentialCancellationException -> "Google sign-in was cancelled."
        is NoCredentialException -> "No Google account available on this device. Try Email & Password."
        is FirebaseNetworkException -> "You appear to be offline. Reconnect and try again."
        is FirebaseAuthWeakPasswordException -> "Choose a stronger password (at least 6 characters)."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException -> "No account was found for that email address."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please check and try again."
        is FirebaseAuthRecentLoginRequiredException -> "Please verify your sign-in again before deleting your account."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
        else -> "Unable to complete that request right now. You can continue working offline anytime."
    }

    companion object {
        private const val PREFS_NAME = "packstride_cloud_sync_meta"
        private const val KEY_LAST_SYNCED_MS = "last_synced_ms"
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_BACKUPS = "backups"
        private const val COLLECTION_PREFERENCES = "preferences"
        private const val DOC_LATEST_BACKUP = "latest"
        private const val DOC_APP_PREFS = "app"
        private const val MIN_PASSWORD_LENGTH = 6
        private const val MAX_PAYLOAD_CHARS = 524_288
        private const val MAX_ITEM_COUNT = 100_000
        private const val MAX_PREF_KEYS = 32
        private const val RECENT_LOGIN_MAX_AGE_MS = 4 * 60_000L
        private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
