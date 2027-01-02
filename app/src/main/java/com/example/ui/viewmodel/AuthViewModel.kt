package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AuthUserModel
import com.example.data.repository.AuthSessionGateway
import com.example.data.repository.FirebaseAuthSessionGateway
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class AuthViewModel internal constructor(
    application: Application,
    private val authRepository: AuthSessionGateway
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, FirebaseAuthSessionGateway())

    // One authoritative identity for the data store, independent of an asynchronous profile load.
    private val _storageOwnerUid = MutableStateFlow(authRepository.currentUserId)
    val storageOwnerUid: StateFlow<String?> = _storageOwnerUid.asStateFlow()

    private val _currentUser = MutableStateFlow<AuthUserModel?>(null)
    val currentUser: StateFlow<AuthUserModel?> = _currentUser.asStateFlow()

    // Only a verified Firebase provider identity is cloud-authenticated.
    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private val _isGuestSession = MutableStateFlow(false)
    val isGuestSession: StateFlow<Boolean> = _isGuestSession.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _resetEmailSent = MutableStateFlow(false)
    val resetEmailSent: StateFlow<Boolean> = _resetEmailSent.asStateFlow()
    private var profileLoad: Job? = null

    init {
        viewModelScope.launch {
            authRepository.authState.collect { identity ->
                if (identity != null) {
                    applyVerifiedIdentity(identity)
                } else {
                    clearCloudIdentityIfSignedOutOrChanged()
                }
            }
        }
    }

    private fun applyVerifiedIdentity(identity: AuthUserModel): Boolean {
        // A stale auth event or result cannot switch the UI to another owner's session.
        if (identity.uid.isBlank() || authRepository.currentUserId != identity.uid) return false
        _storageOwnerUid.value = identity.uid
        if (_isAuthenticated.value && _currentUser.value?.uid == identity.uid) return true
        profileLoad?.cancel()
        _isGuestSession.value = false
        _isAuthenticated.value = true
        _currentUser.value = identity
        profileLoad = viewModelScope.launch {
            val profile = try {
                authRepository.fetchUserFromFirestore(identity.uid)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            if (profile?.uid == identity.uid && authRepository.currentUserId == identity.uid &&
                _isAuthenticated.value && _currentUser.value?.uid == identity.uid
            ) {
                _currentUser.value = profile
            }
            // A missing or unavailable profile is NOT permission to overwrite stored fields.
            // Keep the verified provider identity in memory until profile data is available.
        }
        return true
    }

    private fun clearCloudIdentityIfSignedOutOrChanged() {
        val actualOwner = authRepository.currentUserId
        _storageOwnerUid.value = actualOwner
        if (actualOwner != null && _isAuthenticated.value && _currentUser.value?.uid == actualOwner) return
        profileLoad?.cancel()
        _isAuthenticated.value = false
        if (!_isGuestSession.value) _currentUser.value = null
    }

    fun loginWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        if (email.isBlank() || password.isBlank()) {
            _errorMessage.value = "Please enter both email and password."
            return
        }
        submitCloudAuth(onSuccess) { authRepository.signInWithEmail(email, password) }
    }

    fun signUpWithEmail(name: String, email: String, password: String, confirmPass: String, onSuccess: () -> Unit = {}) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            _errorMessage.value = "Please fill in all fields."
            return
        }
        if (password != confirmPass) {
            _errorMessage.value = "Passwords do not match."
            return
        }
        if (password.length < 6) {
            _errorMessage.value = "Password must be at least 6 characters."
            return
        }
        submitCloudAuth(onSuccess) { authRepository.signUpWithEmail(email, password, name) }
    }

    fun handleGoogleCredential(credential: AuthCredential, onSuccess: () -> Unit = {}) {
        submitCloudAuth(onSuccess) { authRepository.signInWithCredential(credential) }
    }

    private fun submitCloudAuth(
        onSuccess: () -> Unit,
        operation: suspend () -> Result<AuthUserModel>
    ) {
        if (!_isLoading.compareAndSet(false, true)) return
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val result = operation()
                val identity = result.getOrNull()
                if (identity != null && applyVerifiedIdentity(identity)) {
                    _errorMessage.value = null
                    onSuccess()
                } else {
                    // A rejected provider result is never replaced with a fabricated local auth.
                    clearCloudIdentityIfSignedOutOrChanged()
                    val failure = result.exceptionOrNull()
                    if (failure is CancellationException) throw failure
                    if (failure != null) Log.w("AuthViewModel", "Cloud authentication failed: ${failure.javaClass.simpleName}")
                    _errorMessage.value = failure?.let(::formatAuthError)
                        ?: "Sign-in could not be verified. Retry or choose offline guest mode."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                clearCloudIdentityIfSignedOutOrChanged()
                _errorMessage.value = formatAuthError(failure)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _errorMessage.value = "Please enter your email address to reset password."
            return
        }
        if (!_isLoading.compareAndSet(false, true)) return
        _errorMessage.value = null
        _resetEmailSent.value = false
        viewModelScope.launch {
            try {
                val result = authRepository.sendPasswordResetEmail(email)
                result.onSuccess { _resetEmailSent.value = true }
                    .onFailure {
                        if (it is CancellationException) throw it
                        _errorMessage.value = formatAuthError(it)
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _errorMessage.value = formatAuthError(failure)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateUserProfile(updatedUser: AuthUserModel) {
        val current = _currentUser.value ?: return
        if (current.uid != updatedUser.uid) return
        if (_isGuestSession.value) {
            // Explicit guest can edit the in-memory local profile, never a cloud document.
            _currentUser.value = updatedUser
            return
        }
        if (!_isAuthenticated.value || authRepository.currentUserId != current.uid) return
        profileLoad?.cancel()
        _currentUser.value = updatedUser
        viewModelScope.launch {
            if (!_isAuthenticated.value || authRepository.currentUserId != updatedUser.uid) return@launch
            val result = try {
                authRepository.saveUserToFirestore(updatedUser)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Result.failure(failure)
            }
            if (result.isFailure && authRepository.currentUserId == updatedUser.uid && _currentUser.value?.uid == updatedUser.uid) {
                _errorMessage.value = "Profile saved in this session, but cloud sync failed. Please retry."
            }
        }
    }

    fun fetchLiveGithubStats(username: String) {
        if (username.isBlank()) return
        val owner = _currentUser.value?.uid ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cleanUser = username.trim().removePrefix("https://github.com/").removePrefix("@")
                val url = java.net.URL("https://api.github.com/users/$cleanUser")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "GET"
                conn.setRequestProperty("User-Agent", "StudyMate-AndroidApp")
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = org.json.JSONObject(response)
                    val publicRepos = json.optInt("public_repos", 0)
                    val followers = json.optInt("followers", 0)
                    val avatarUrl = json.optString("avatar_url", "")
                    withContext(Dispatchers.Main) {
                        val current = _currentUser.value ?: return@withContext
                        if (current.uid != owner) return@withContext
                        val updated = current.copy(
                            githubUsername = cleanUser,
                            githubCommits = if (publicRepos > 0) publicRepos * 12 + followers * 2 else current.githubCommits,
                            photoUrl = if (current.photoUrl.isNullOrBlank() && avatarUrl.isNotBlank()) avatarUrl else current.photoUrl
                        )
                        updateUserProfile(updated)
                    }
                }
                conn.disconnect()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                Log.w("AuthViewModel", "Failed to fetch GitHub stats: ${e.javaClass.simpleName}")
            }
        }
    }

    fun loginAsGuest(onSuccess: () -> Unit = {}) {
        if (_isLoading.value) return
        // Offline guest must not keep a previously active cloud session behind the UI.
        if (authRepository.currentUserId != null) {
            val signedOut = authRepository.signOut()
            if (signedOut.isFailure || authRepository.currentUserId != null) {
                _errorMessage.value = "Could not leave the cloud account. Retry sign-out before using guest mode."
                return
            }
        }
        profileLoad?.cancel()
        _errorMessage.value = null
        _isAuthenticated.value = false
        _isGuestSession.value = true
        _storageOwnerUid.value = null
        _currentUser.value = AuthUserModel(
            uid = "guest_${UUID.randomUUID()}",
            name = "Guest Student",
            email = ""
        )
        onSuccess()
    }

    fun signOut() {
        if (_isLoading.value) return
        val result = authRepository.signOut()
        if (result.isFailure || authRepository.currentUserId != null) {
            _errorMessage.value = "Cloud sign-out could not be confirmed. Please retry."
            return
        }
        profileLoad?.cancel()
        _isGuestSession.value = false
        _currentUser.value = null
        _storageOwnerUid.value = null
        _isAuthenticated.value = false
    }

    fun clearErrorMessage() { _errorMessage.value = null }
    fun resetResetEmailState() { _resetEmailSent.value = false }

    private fun formatAuthError(e: Throwable): String {
        val msg = e.message.orEmpty().lowercase()
        val code = (e as? FirebaseAuthException)?.errorCode.orEmpty().lowercase()
        return when {
            "api key" in msg || "invalid key" in msg || "invalid_api_key" in code ->
                "Cloud sign-in is not configured. Retry later or explicitly choose guest mode."
            "operation_not_allowed" in code || "unauthorized" in code || "unauthorized" in msg ->
                "This sign-in provider is unavailable. Choose another supported method or guest mode."
            "invalid_email" in code || "badly formatted" in msg ->
                "Invalid email address format."
            "wrong_password" in code || "invalid_credential" in code || "invalid_login" in code ||
                "invalid-credential" in msg || "invalid password" in msg || "incorrect password" in msg ->
                "Incorrect email or password."
            "email_already_in_use" in code || "already in use" in msg ->
                "An account already exists with this email address."
            "network" in msg || "unavailable" in msg ->
                "Cloud sign-in is temporarily unavailable. Check your connection, retry, or choose guest mode."
            else -> "Authentication failed. Check your credentials or explicitly choose guest mode."
        }
    }
}
