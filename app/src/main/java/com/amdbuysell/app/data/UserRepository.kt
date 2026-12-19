package com.amdbuysell.app.data

import com.amdbuysell.app.domain.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(private val db: FirebaseFirestore) {
    fun profile(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { s, _ ->
            trySend(s?.toObject<UserProfile>())
        }
        awaitClose { reg.remove() }
    }

    suspend fun update(uid: String, name: String, phone: String, locality: String, about: String, photoUrl: String?): Result<Unit> =
        runCatching {
            val m = mutableMapOf<String, Any>("displayName" to name, "phone" to phone, "locality" to locality, "about" to about)
            photoUrl?.let { m["photoUrl"] = it }
            db.collection("users").document(uid).update(m).await()
        }

    /** Block list: users/{uid}/blocked/{otherUid}. Used to hide chats/ads of blocked users. */
    suspend fun block(uid: String, other: String): Result<Unit> = runCatching {
        db.collection("users").document(uid).collection("blocked").document(other)
            .set(mapOf("at" to com.google.firebase.Timestamp.now())).await()
    }
}
