package io.appfactory.packstride.ui

import android.app.Activity
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.appfactory.packstride.WidgetRefreshTrigger
import io.appfactory.packstride.data.prefs.DataStoreUserPreferencesRepository
import io.appfactory.packstride.data.repository.BackupSnapshot
import io.appfactory.packstride.data.repository.PackStrideBackupService
import io.appfactory.packstride.platform.AccountAuthRepository
import io.appfactory.packstride.platform.AccountState
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.AuthProviderType
import io.appfactory.packstride.platform.CloudSyncStatus
import io.appfactory.packstride.platform.DeleteAccountResult
import io.appfactory.packstride.platform.EntitlementSource
import io.appfactory.packstride.platform.LocalPreviewEntitlementRepository
import io.appfactory.packstride.platform.SyncStateStatus
import io.appfactory.packstride.ui.screens.auth.AuthMode
import io.appfactory.packstride.ui.screens.auth.AuthViewModel
import io.appfactory.packstride.ui.screens.settings.ReauthPromptState
import io.appfactory.packstride.ui.screens.settings.SettingsAction
import io.appfactory.packstride.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SettingsAndAuthViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var tempDir: File
    private lateinit var dsScope: TestScope
    private lateinit var entitlementRepository: LocalPreviewEntitlementRepository
    private lateinit var preferencesRepository: DataStoreUserPreferencesRepository
    private lateinit var fakeAuthRepository: FakeAccountAuthRepository
    private lateinit var fakeBackupService: FakePackStrideBackupService
    private var widgetRefreshCount = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tempDir = Files.createTempDirectory("packstride_vm_test").toFile()
        dsScope = TestScope(testDispatcher)
        val entitlementStore =
            PreferenceDataStoreFactory.create(scope = dsScope) {
                File(tempDir, "entitlements.preferences_pb")
            }
        val prefsStore =
            PreferenceDataStoreFactory.create(scope = dsScope) {
                File(tempDir, "user_prefs.preferences_pb")
            }
        val app = RuntimeEnvironment.getApplication()
        entitlementRepository =
            LocalPreviewEntitlementRepository(
                context = app,
                scope = dsScope,
                overrideDataStore = entitlementStore,
            )
        preferencesRepository =
            DataStoreUserPreferencesRepository(
                context = app,
                overrideDataStore = prefsStore,
            )
        fakeAuthRepository = FakeAccountAuthRepository()
        fakeBackupService = FakePackStrideBackupService()
        widgetRefreshCount = 0
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        dsScope.cancel()
        tempDir.deleteRecursively()
    }

    private fun createSettingsViewModel(): SettingsViewModel = SettingsViewModel(
        preferencesRepository = preferencesRepository,
        entitlementRepository = entitlementRepository,
        accountAuthRepository = fakeAuthRepository,
        backupService = fakeBackupService,
        widgetRefreshTrigger = WidgetRefreshTrigger { widgetRefreshCount++ },
    )

    private fun resolve(text: io.appfactory.packstride.ui.common.UiText?): String? =
        text?.asString(RuntimeEnvironment.getApplication())

    @Test
    fun `authViewModel validates invalid email, short password, and mismatched confirmPassword`() {
        val vm = AuthViewModel(fakeAuthRepository)

        vm.submitEmailAuth(
            mode = AuthMode.SIGN_IN,
            displayName = "",
            email = "invalid-email",
            password = "secret123",
            confirmPassword = "",
        )
        assertEquals("Enter a valid email address.", resolve(vm.uiState.value.errorMessage))
        assertFalse(vm.uiState.value.isSuccess)

        vm.submitEmailAuth(
            mode = AuthMode.SIGN_IN,
            displayName = "",
            email = "hiker@trail.org",
            password = "123",
            confirmPassword = "",
        )
        assertEquals("Password must be at least 6 characters.", resolve(vm.uiState.value.errorMessage))
        assertFalse(vm.uiState.value.isSuccess)

        vm.submitEmailAuth(
            mode = AuthMode.CREATE_ACCOUNT,
            displayName = "Alex",
            email = "hiker@trail.org",
            password = "secret123",
            confirmPassword = "different123",
        )
        assertEquals("Passwords do not match.", resolve(vm.uiState.value.errorMessage))
        assertFalse(vm.uiState.value.isSuccess)
    }

    @Test
    fun `authViewModel signInWithGoogle sets isSuccess true on success`() = runTest(testDispatcher) {
        val vm = AuthViewModel(fakeAuthRepository)

        vm.signInWithGoogle(activity = null)

        val state = vm.uiState.value
        assertTrue(state.isSuccess)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals("Welcome, Trail Google", resolve(state.statusMessage))
    }

    @Test
    fun `authViewModel submitEmailAuth handles SIGN_IN and CREATE_ACCOUNT`() = runTest(testDispatcher) {
        val vm = AuthViewModel(fakeAuthRepository)

        // SIGN_IN failure
        fakeAuthRepository.emailSignInResult =
            Result.failure(IllegalArgumentException("Incorrect email or password."))
        vm.submitEmailAuth(AuthMode.SIGN_IN, "", "hiker@trail.org", "wrongpass", "")
        assertFalse(vm.uiState.value.isSuccess)
        assertEquals("Incorrect email or password.", resolve(vm.uiState.value.errorMessage))

        // SIGN_IN success
        val signedInUser =
            AccountState.SignedIn(
                uid = "uid-sign-in",
                displayName = "Trail SignIn",
                email = "hiker@trail.org",
                provider = "Email",
                providerType = AuthProviderType.EMAIL_PASSWORD,
            )
        fakeAuthRepository.emailSignInResult = Result.success(signedInUser)
        vm.submitEmailAuth(AuthMode.SIGN_IN, "", "hiker@trail.org", "secret123", "")
        assertTrue(vm.uiState.value.isSuccess)
        assertEquals("Signed in as Trail SignIn", resolve(vm.uiState.value.statusMessage))

        // CREATE_ACCOUNT failure
        vm.resetSuccessFlag()
        fakeAuthRepository.createAccountResult =
            Result.failure(IllegalStateException("Email already registered."))
        vm.submitEmailAuth(AuthMode.CREATE_ACCOUNT, "Maya", "maya@trail.org", "secret123", "secret123")
        assertFalse(vm.uiState.value.isSuccess)
        assertEquals("Email already registered.", resolve(vm.uiState.value.errorMessage))

        // CREATE_ACCOUNT success
        val createdUser =
            AccountState.SignedIn(
                uid = "uid-created",
                displayName = "Maya",
                email = "maya@trail.org",
                provider = "Email",
                providerType = AuthProviderType.EMAIL_PASSWORD,
            )
        fakeAuthRepository.createAccountResult = Result.success(createdUser)
        vm.submitEmailAuth(AuthMode.CREATE_ACCOUNT, "Maya", "maya@trail.org", "secret123", "secret123")
        assertTrue(vm.uiState.value.isSuccess)
        assertEquals("Signed in as Maya", resolve(vm.uiState.value.statusMessage))
    }

    @Test
    fun `authViewModel sendPasswordReset updates status message on success`() = runTest(testDispatcher) {
        val vm = AuthViewModel(fakeAuthRepository)

        vm.sendPasswordReset("hiker@trail.org")

        assertEquals("hiker@trail.org", fakeAuthRepository.lastPasswordResetEmail)
        assertEquals(
            "Password reset link sent if an account exists for hiker@trail.org.",
            resolve(vm.uiState.value.statusMessage),
        )
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `settingsViewModel syncNow passes json, itemCount, and prefsMap`() = runTest(testDispatcher) {
        val vm = createSettingsViewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        fakeAuthRepository.seedSignedIn(
            AccountState.SignedIn(
                uid = "uid-1",
                displayName = "Hiker",
                email = "hiker@trail.org",
                provider = "Email",
                providerType = AuthProviderType.EMAIL_PASSWORD,
            ),
        )

        vm.onAction(SettingsAction.SyncNow)

        assertEquals(fakeBackupService.snapshotToExport.json, fakeAuthRepository.lastSyncJson)
        assertEquals(42, fakeAuthRepository.lastSyncItemCount)
        val syncedPrefs = fakeAuthRepository.lastSyncPrefs.orEmpty()
        assertEquals("GRAMS", syncedPrefs["preferredWeightUnit"])
        assertEquals("POUNDS", syncedPrefs["secondaryWeightUnit"])
        assertEquals("SYSTEM", syncedPrefs["themeMode"])
        assertEquals(false, syncedPrefs["useDynamicColor"])
        assertEquals(4536.0, syncedPrefs["defaultTargetBaseWeightGrams"])
        assertEquals(true, syncedPrefs["hapticsEnabled"])
        assertEquals("Cloud sync complete (42 records).", resolve(vm.uiState.value.statusMessage))
    }

    @Test
    fun `settingsViewModel signOut clears account and sets offline status`() = runTest(testDispatcher) {
        val vm = createSettingsViewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        fakeAuthRepository.seedSignedIn(
            AccountState.SignedIn(
                uid = "uid-2",
                displayName = "Summit",
                email = "summit@trail.org",
                provider = "Google",
                providerType = AuthProviderType.GOOGLE,
            ),
        )
        assertTrue(vm.uiState.value.accountState is AccountState.SignedIn)

        vm.onAction(SettingsAction.SignOut)

        assertEquals(1, fakeAuthRepository.signOutCallCount)
        assertEquals(AccountState.SignedOut, vm.uiState.value.accountState)
        assertEquals(
            "Signed out. Local trips and gear remain saved on this device.",
            resolve(vm.uiState.value.statusMessage),
        )
    }

    @Test
    fun `settingsViewModel confirmDeleteAccount reauths with password and deletes`() = runTest(testDispatcher) {
        val vm = createSettingsViewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        fakeAuthRepository.seedSignedIn(
            AccountState.SignedIn(
                uid = "uid-3",
                displayName = "Thru Hiker",
                email = "thru@trail.org",
                provider = "Email",
                providerType = AuthProviderType.EMAIL_PASSWORD,
            ),
        )
        fakeAuthRepository.requireRecentLoginBeforeDelete = true

        vm.onAction(SettingsAction.ConfirmDeleteAccount)

        assertEquals(
            ReauthPromptState(AuthProviderType.EMAIL_PASSWORD, "thru@trail.org"),
            vm.uiState.value.reauthPrompt,
        )
        assertEquals(1, fakeAuthRepository.deleteAccountCallCount)

        vm.onAction(SettingsAction.ReauthenticatePassword("trailpass"))

        assertEquals(1, fakeAuthRepository.reauthPasswordCallCount)
        assertEquals(2, fakeAuthRepository.deleteAccountCallCount)
        assertNull(vm.uiState.value.reauthPrompt)
        assertEquals(AccountState.SignedOut, vm.uiState.value.accountState)
        assertEquals("Account and cloud backups permanently deleted.", resolve(vm.uiState.value.statusMessage))
    }

    @Test
    fun `settingsViewModel toggleProPreview and restorePurchases update tier`() = runTest(testDispatcher) {
        val vm = createSettingsViewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        assertEquals(AppTier.FREE, vm.uiState.value.tier)
        vm.onAction(SettingsAction.RestorePurchases)
        assertEquals(AppTier.FREE, vm.uiState.value.tier)
        assertEquals(
            "No active Play subscription found. You are on the Free plan.",
            resolve(vm.uiState.value.statusMessage),
        )

        vm.onAction(SettingsAction.ToggleProPreview(true))
        assertEquals(AppTier.PRO, vm.uiState.value.tier)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, vm.uiState.value.entitlementSource)

        vm.onAction(SettingsAction.RestorePurchases)
        assertEquals(AppTier.PRO, vm.uiState.value.tier)
        assertEquals("PackStride Pro plan restored.", resolve(vm.uiState.value.statusMessage))

        vm.onAction(SettingsAction.ToggleProPreview(false))
        assertEquals(AppTier.FREE, vm.uiState.value.tier)
        assertEquals(EntitlementSource.DEFAULT_FREE, vm.uiState.value.entitlementSource)
    }

    private class FakeAccountAuthRepository : AccountAuthRepository {
        private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
        override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

        private val _syncStatus =
            MutableStateFlow(CloudSyncStatus(isSupported = true, status = SyncStateStatus.IDLE))
        override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

        override val isFirebaseConfigured: Boolean = false
        override val supportsCloudAccount: Boolean = true

        var googleSignInResult: Result<AccountState.SignedIn> =
            Result.success(
                AccountState.SignedIn(
                    uid = "google-uid",
                    displayName = "Trail Google",
                    email = "google@trail.org",
                    provider = "Google",
                    providerType = AuthProviderType.GOOGLE,
                ),
            )
        var emailSignInResult: Result<AccountState.SignedIn> =
            Result.success(
                AccountState.SignedIn(
                    uid = "email-uid",
                    displayName = "Trail Email",
                    email = "email@trail.org",
                    provider = "Email",
                    providerType = AuthProviderType.EMAIL_PASSWORD,
                ),
            )
        var createAccountResult: Result<AccountState.SignedIn> = emailSignInResult
        var passwordResetResult: Result<Unit> = Result.success(Unit)
        var syncResult: Result<Long> = Result.success(1_700_000_000_000L)
        var fetchBackupResult: Result<String?> = Result.success(null)
        var reauthGoogleResult: Result<Unit> = Result.success(Unit)
        var reauthPasswordResult: Result<Unit> = Result.success(Unit)
        var requireRecentLoginBeforeDelete: Boolean = false

        var lastSyncJson: String? = null
        var lastSyncItemCount: Int? = null
        var lastSyncPrefs: Map<String, Any>? = null
        var lastPasswordResetEmail: String? = null
        var reauthPasswordCallCount: Int = 0
        var deleteAccountCallCount: Int = 0
        var signOutCallCount: Int = 0

        fun seedSignedIn(user: AccountState.SignedIn) {
            _accountState.value = user
        }

        override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> =
            googleSignInResult.onSuccess { _accountState.value = it }

        override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
            emailSignInResult.onSuccess { _accountState.value = it }

        override suspend fun createAccountWithEmail(
            email: String,
            password: String,
            displayName: String,
        ): Result<AccountState.SignedIn> = createAccountResult.onSuccess { _accountState.value = it }

        override suspend fun sendPasswordReset(email: String): Result<Unit> {
            lastPasswordResetEmail = email
            return passwordResetResult
        }

        override suspend fun syncNow(
            backupJson: String,
            itemCount: Int,
            preferencesMap: Map<String, Any>,
        ): Result<Long> {
            lastSyncJson = backupJson
            lastSyncItemCount = itemCount
            lastSyncPrefs = preferencesMap
            return syncResult.onSuccess { ts ->
                _syncStatus.value =
                    CloudSyncStatus(
                        isSupported = true,
                        status = SyncStateStatus.SYNCED,
                        lastSyncedAtEpochMs = ts,
                        message = "Synced $itemCount records",
                    )
            }
        }

        override suspend fun fetchLatestCloudBackup(): Result<String?> = fetchBackupResult

        override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = reauthGoogleResult

        override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
            reauthPasswordCallCount++
            return reauthPasswordResult.onSuccess {
                requireRecentLoginBeforeDelete = false
            }
        }

        override suspend fun deleteAccount(): Result<DeleteAccountResult> {
            deleteAccountCallCount++
            val current = _accountState.value as? AccountState.SignedIn
            val outcome =
                when {
                    current == null -> DeleteAccountResult.Deleted
                    requireRecentLoginBeforeDelete ->
                        DeleteAccountResult.RequiresRecentLogin(current.providerType, current.email)
                    else -> {
                        _accountState.value = AccountState.SignedOut
                        _syncStatus.value = CloudSyncStatus(isSupported = true, status = SyncStateStatus.IDLE)
                        DeleteAccountResult.Deleted
                    }
                }
            return Result.success(outcome)
        }

        override suspend fun signOut() {
            signOutCallCount++
            _accountState.value = AccountState.SignedOut
            _syncStatus.value = CloudSyncStatus(isSupported = true, status = SyncStateStatus.IDLE)
        }
    }

    private class FakePackStrideBackupService : PackStrideBackupService {
        var snapshotToExport = BackupSnapshot(json = """{"version":1,"trips":[]}""", itemCount = 42)
        var restoreResult: Result<Int> = Result.success(42)

        override suspend fun ensureStarterDataSeeded() = Unit

        override suspend fun exportBackupJson(): String = snapshotToExport.json

        override suspend fun exportBackupSnapshot(): BackupSnapshot = snapshotToExport

        override suspend fun restoreBackupJson(jsonText: String): Result<Int> = restoreResult
    }
}
