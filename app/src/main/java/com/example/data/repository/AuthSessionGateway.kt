package com.example.data.repository

import com.example.data.model.AuthUserModel
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Small provider boundary for session decisions; tests supply a fake, never real credentials. */
internal interface AuthSessionGateway {
    val authState: Flow<AuthUserModel?>
    val currentUserId: String?
    suspend fun signInWithEmail(email: String, password: String): Result<AuthUserModel>
    suspend fun signUpWithEmail(email: String, password: String, name: String): Result<AuthUserModel>
    suspend fun signInWithCredential(credential: AuthCredential): Result<AuthUserModel>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun fetchUserFromFirestore(uid: String): AuthUserModel?
    suspend fun saveUserToFirestore(user: AuthUserModel): Result<Unit>
    fun signOut(): Result<Unit>
}

internal class FirebaseAuthSessionGateway(
    private val repository: FirebaseAuthRepository = FirebaseAuthRepository()
) : AuthSessionGateway {
    override val authState = repository.authStateFlow.map { it?.asIdentity() }
    override val currentUserId: String? get() = repository.currentUser?.uid
    override suspend fun signInWithEmail(email: String, password: String) =
        repository.signInWithEmail(email, password).map { it.asIdentity() }
    override suspend fun signUpWithEmail(email: String, password: String, name: String) =
        repository.signUpWithEmail(email, password, name).map { it.asIdentity() }
    override suspend fun signInWithCredential(credential: AuthCredential) =
        repository.signInWithCredential(credential).map { it.asIdentity() }
    override suspend fun sendPasswordResetEmail(email: String) = repository.sendPasswordResetEmail(email)
    override suspend fun fetchUserFromFirestore(uid: String) = repository.fetchUserFromFirestore(uid)
    override suspend fun saveUserToFirestore(user: AuthUserModel) = repository.saveUserToFirestore(user)
    override fun signOut(): Result<Unit> = runCatching {
        repository.signOut()
        check(currentUserId == null) { "Cloud sign-out was not confirmed." }
    }
}

private fun FirebaseUser.asIdentity() = AuthUserModel(
    uid = uid,
    name = displayName ?: email?.substringBefore("@") ?: "StudyMate user",
    email = email.orEmpty(),
    photoUrl = photoUrl?.toString(),
    isGoogleUser = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
)
