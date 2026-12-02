package io.appfactory.packstride.platform

import com.google.firebase.FirebaseApp
import io.appfactory.packstride.BuildConfig
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PlayFirebaseIsolationTest {
    @Before
    fun setUp() {
        clearFirebaseApps()
    }

    @After
    fun tearDown() {
        clearFirebaseApps()
    }

    private fun clearFirebaseApps() {
        val context = RuntimeEnvironment.getApplication()
        FirebaseApp.getApps(context).toList().forEach { app ->
            runCatching { app.delete() }
        }
    }

    @Test
    fun `play flavor BuildConfig enforces isolated Firebase tenant and named Firestore database`() {
        assertEquals("pack-stride-i3fsp", BuildConfig.FIREBASE_TENANT_ID)
        assertEquals("pack-stride", BuildConfig.FIRESTORE_DATABASE_ID)
    }

    @Test
    fun `preview fallback works cleanly when FirebaseApp is uninitialized`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        assertTrue(FirebaseApp.getApps(context).isEmpty())

        val repo = PlatformAccountAuthRepository(context)
        assertTrue(repo.supportsCloudAccount)
        assertFalse(repo.isFirebaseConfigured)
        assertEquals(AccountState.SignedOut, repo.accountState.value)

        // Google Sign-In preview fallback
        val googleRes = repo.signInWithGoogle(activity = null)
        assertTrue(googleRes.isSuccess)
        val googleUser = googleRes.getOrThrow()
        assertTrue(googleUser.isPreviewSession)
        assertEquals(AuthProviderType.PREVIEW, googleUser.providerType)
        assertEquals("preview@packstride.local", googleUser.email)
        assertEquals(googleUser, repo.accountState.value)

        // Sync Now preview fallback
        val syncRes = repo.syncNow(backupJson = """{"version":1}""", itemCount = 7, preferencesMap = mapOf("a" to 1))
        assertTrue(syncRes.isSuccess)
        assertEquals(SyncStateStatus.SYNCED, repo.syncStatus.value.status)
        assertNotNull(repo.syncStatus.value.lastSyncedAtEpochMs)
        assertEquals("Preview snapshot saved (7 records)", repo.syncStatus.value.message)

        // Sign Out
        repo.signOut()
        assertEquals(AccountState.SignedOut, repo.accountState.value)
        assertEquals(SyncStateStatus.IDLE, repo.syncStatus.value.status)
        assertNull(repo.syncStatus.value.lastSyncedAtEpochMs)

        // Email Sign-In preview fallback
        val emailRes = repo.signInWithEmail("Hiker@Trail.org", "secret123")
        assertTrue(emailRes.isSuccess)
        val emailUser = emailRes.getOrThrow()
        assertTrue(emailUser.isPreviewSession)
        assertEquals("hiker@trail.org", emailUser.email)
        assertEquals(emailUser, repo.accountState.value)

        // Delete Account preview fallback
        val deleteRes = repo.deleteAccount()
        assertTrue(deleteRes.isSuccess)
        assertEquals(DeleteAccountResult.Deleted, deleteRes.getOrThrow())
        assertEquals(AccountState.SignedOut, repo.accountState.value)

        // Create Account preview fallback
        val createRes = repo.createAccountWithEmail("new@trail.org", "secret123", "Summit Alex")
        assertTrue(createRes.isSuccess)
        val createdUser = createRes.getOrThrow()
        assertTrue(createdUser.isPreviewSession)
        assertEquals("Summit Alex", createdUser.displayName)
        assertEquals("new@trail.org", createdUser.email)
        assertEquals(createdUser, repo.accountState.value)
    }
}
