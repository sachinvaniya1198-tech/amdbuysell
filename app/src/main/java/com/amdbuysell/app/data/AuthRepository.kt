package com.amdbuysell.app.data

import com.amdbuysell.app.domain.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    val currentUser: FirebaseUser? get() = auth.currentUser
    val uid: String? get() = auth.currentUser?.uid

    val authState: Flow<FirebaseUser?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }

    suspend fun signUp(name: String, email: String, password: String): Result<Unit> = runCatching {
        val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user!!
        user.updateProfile(userProfileChangeRequest { displayName = name.trim() }).await()
        user.sendEmailVerification().await()
        upsertProfile(user, name.trim())
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        val user = auth.signInWithEmailAndPassword(email.trim(), password).await().user!!
        upsertProfile(user, user.displayName.orEmpty())
    }

    suspend fun signInWithGoogle(idToken: String): Result<Unit> = runCatching {
        val cred = GoogleAuthProvider.getCredential(idToken, null)
        val user = auth.signInWithCredential(cred).await().user!!
        upsertProfile(user, user.displayName.orEmpty())
    }

    suspend fun resetPassword(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun signOut() = auth.signOut()

    private suspend fun upsertProfile(user: FirebaseUser, name: String) {
        val ref = db.collection("users").document(user.uid)
        val exists = ref.get().await().exists()
        if (!exists) {
            val p = UserProfile(
                uid = user.uid, displayName = name, email = user.email.orEmpty(),
                phone = user.phoneNumber.orEmpty(), photoUrl = user.photoUrl?.toString().orEmpty(),
                createdAt = Timestamp.now(),
            )
            ref.set(p).await()
        }
    }

    suspend fun saveFcmToken(token: String) {
        val id = uid ?: return
        db.collection("users").document(id).set(mapOf("fcmToken" to token), SetOptions.merge()).await()
    }
}
