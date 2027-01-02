package com.example

import android.app.Application

import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AuthUserModel
import com.example.data.repository.AuthSessionGateway
import com.example.ui.viewmodel.AuthViewModel
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class AuthViewModelFailClosedTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var gateway: FakeGateway
    private lateinit var model: AuthViewModel

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        gateway = FakeGateway()
        model = AuthViewModel(ApplicationProvider.getApplicationContext(), gateway)
    }
    @After fun cleanUp() {
        model.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test fun invalidProviderUnavailableAndNetworkErrorsDoNotAuthenticate() = runTest(dispatcher) {
        var navigations = 0
        val failures = listOf("invalid-credential", "incorrect password", "invalid API key",
            "UNAVAILABLE", "Firebase Auth is unavailable", "network timeout", "unauthorized provider")
        for (failure in failures) {
            gateway.nextResult = Result.failure(IllegalStateException(failure))
            model.loginWithEmail("qa@example.invalid", "synthetic-password") { navigations++ }
            runCurrent()
            assertFalse(failure, model.isAuthenticated.value)
            assertFalse(failure, model.isGuestSession.value)
            assertNull(failure, model.currentUser.value)
            assertFalse(failure, model.errorMessage.value.isNullOrBlank())
            assertFalse(failure, model.isLoading.value)
        }
        assertEquals(0, navigations)
        assertEquals(0, gateway.profileWrites)
    }

    @Test fun signupAndGoogleFailuresStaySignedOutAndDoNotNavigate() = runTest(dispatcher) {
        var navigations = 0
        gateway.nextResult = Result.failure(IllegalStateException("invalid API key"))
        model.signUpWithEmail("Synthetic", "qa@example.invalid", "synthetic-password", "synthetic-password") { navigations++ }
        runCurrent()
        assertFalse(model.isAuthenticated.value)
        assertNull(model.currentUser.value)
        assertFalse(model.errorMessage.value.isNullOrBlank())
        gateway.nextResult = Result.failure(IllegalStateException("unauthorized provider"))
        model.handleGoogleCredential(GoogleAuthProvider.getCredential("synthetic-token", null)) { navigations++ }
        runCurrent()
        assertEquals(0, navigations)
        assertFalse(model.isAuthenticated.value)
        assertNull(model.currentUser.value)
        assertFalse(model.errorMessage.value.isNullOrBlank())
    }

    @Test fun cloudSuccessRequiresCurrentVerifiedProviderUid() = runTest(dispatcher) {
        var navigations = 0
        val user = AuthUserModel(uid = "verified-synthetic", name = "Verified")
        gateway.nextResult = Result.success(user)
        gateway.publishSuccessfulSession = false
        model.loginWithEmail("qa@example.invalid", "synthetic-password") { navigations++ }
        runCurrent()
        assertFalse(model.isAuthenticated.value)
        assertNull(model.currentUser.value)
        assertEquals(0, navigations)
        assertFalse(model.errorMessage.value.isNullOrBlank())
        gateway.publishSuccessfulSession = true
        model.loginWithEmail("qa@example.invalid", "synthetic-password") { navigations++ }
        runCurrent()
        assertTrue(model.isAuthenticated.value)
        assertEquals(user.uid, model.currentUser.value?.uid)
        assertFalse(model.isGuestSession.value)
        assertEquals(1, navigations)
        assertNull(model.errorMessage.value)
        assertEquals(0, gateway.profileWrites) // Missing profile must not overwrite an unknown existing record.
    }

    @Test fun explicitGuestLeavesCloudSessionAndNeverWritesProfile() = runTest(dispatcher) {
        gateway.session.value = AuthUserModel(uid = "cloud-synthetic", name = "Cloud")
        runCurrent()
        assertTrue(model.isAuthenticated.value)
        var guestNavigations = 0
        model.loginAsGuest { guestNavigations++ }
        runCurrent()
        assertEquals(1, guestNavigations)
        assertFalse(model.isAuthenticated.value)
        assertTrue(model.isGuestSession.value)
        assertNull(gateway.currentUserId)
        val guest = requireNotNull(model.currentUser.value)
        assertTrue(guest.uid.startsWith("guest_"))
        assertEquals("", guest.email)
        model.updateUserProfile(guest.copy(name = "Local guest"))
        runCurrent()
        assertEquals("Local guest", model.currentUser.value?.name)
        assertEquals(0, gateway.profileWrites)
        gateway.nextResult = Result.failure(IllegalStateException("invalid credentials"))
        model.loginWithEmail("qa@example.invalid", "synthetic-password") { guestNavigations++ }
        runCurrent()
        assertEquals(1, guestNavigations)
        assertFalse(model.isAuthenticated.value)
        assertTrue(model.isGuestSession.value)
        assertFalse(model.errorMessage.value.isNullOrBlank())
    }

    @Test fun guestCannotStartWhileCloudSignOutIsUnconfirmed() = runTest(dispatcher) {
        gateway.session.value = AuthUserModel(uid = "cloud-synthetic", name = "Cloud")
        runCurrent()
        gateway.signOutFails = true
        var navigations = 0
        model.loginAsGuest { navigations++ }
        runCurrent()
        assertEquals(0, navigations)
        assertTrue(model.isAuthenticated.value)
        assertFalse(model.isGuestSession.value)
        assertEquals("cloud-synthetic", model.currentUser.value?.uid)
        assertFalse(model.errorMessage.value.isNullOrBlank())
    }

    @Test fun staleProfileAndMismatchedProfileCannotReplaceNewSession() = runTest(dispatcher) {
        val pending = CompletableDeferred<AuthUserModel?>()
        gateway.pendingProfiles["old-user"] = pending
        gateway.session.value = AuthUserModel(uid = "old-user", name = "Old")
        runCurrent()
        gateway.returnedProfiles["new-user"] = AuthUserModel(uid = "old-user", name = "Wrong owner")
        gateway.session.value = AuthUserModel(uid = "new-user", name = "New")
        runCurrent()
        pending.complete(AuthUserModel(uid = "old-user", name = "Delayed old"))
        runCurrent()
        assertEquals("new-user", model.currentUser.value?.uid)
        assertEquals("New", model.currentUser.value?.name)
        model.updateUserProfile(AuthUserModel(uid = "old-user", name = "Stale editor"))
        runCurrent()
        assertEquals("new-user", model.currentUser.value?.uid)
        assertEquals(0, gateway.profileWrites)
    }

    @Test fun workspaceOwnerFollowsVerifiedProviderAndNeverRetainsTheSignedOutAccount() = runTest(dispatcher) {
        assertNull(model.storageOwnerUid.value)
        gateway.session.value = AuthUserModel(uid = "synthetic-a")
        runCurrent()
        assertEquals("synthetic-a", model.storageOwnerUid.value)
        gateway.session.value = AuthUserModel(uid = "synthetic-b")
        runCurrent()
        assertEquals("synthetic-b", model.storageOwnerUid.value)
        gateway.signOutFails = true
        model.signOut()
        runCurrent()
        assertEquals("synthetic-b", model.storageOwnerUid.value)
        gateway.signOutFails = false
        model.loginAsGuest()
        runCurrent()
        assertNull(model.storageOwnerUid.value)
        assertTrue(model.isGuestSession.value)
    }

    private class FakeGateway : AuthSessionGateway {
        val session = MutableStateFlow<AuthUserModel?>(null)
        override val authState = session
        override val currentUserId get() = session.value?.uid
        var nextResult: Result<AuthUserModel> = Result.failure(IllegalStateException("invalid"))
        var publishSuccessfulSession = true
        var profileWrites = 0
        var signOutFails = false
        val pendingProfiles = mutableMapOf<String, CompletableDeferred<AuthUserModel?>>()
        val returnedProfiles = mutableMapOf<String, AuthUserModel?>()
        private fun result(): Result<AuthUserModel> {
            nextResult.getOrNull()?.let { if (publishSuccessfulSession) session.value = it }
            return nextResult
        }
        override suspend fun signInWithEmail(email: String, password: String) = result()
        override suspend fun signUpWithEmail(email: String, password: String, name: String) = result()
        override suspend fun signInWithCredential(credential: AuthCredential) = result()
        override suspend fun sendPasswordResetEmail(email: String) = Result.success(Unit)
        override suspend fun fetchUserFromFirestore(uid: String): AuthUserModel? =
            pendingProfiles[uid]?.await() ?: returnedProfiles[uid]
        override suspend fun saveUserToFirestore(user: AuthUserModel): Result<Unit> {
            profileWrites++
            return Result.success(Unit)
        }
        override fun signOut(): Result<Unit> {
            if (signOutFails) return Result.failure(IllegalStateException("not confirmed"))
            session.value = null
            return Result.success(Unit)
        }
    }
}
