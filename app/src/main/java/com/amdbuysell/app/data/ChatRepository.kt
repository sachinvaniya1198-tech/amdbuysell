package com.amdbuysell.app.data

import com.amdbuysell.app.domain.model.Ad
import com.amdbuysell.app.domain.model.Chat
import com.amdbuysell.app.domain.model.Message
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(private val db: FirebaseFirestore) {
    private val chats = db.collection("chats")

    /** Deterministic id => exactly one chat per (ad, buyer) pair. */
    fun chatId(adId: String, buyerId: String) = "${adId}_$buyerId"

    suspend fun openChat(ad: Ad, buyerId: String, buyerName: String): Result<String> = runCatching {
        require(buyerId != ad.ownerId) { "You cannot chat with yourself" }
        val id = chatId(ad.id, buyerId)
        val ref = chats.document(id)
        if (!ref.get().await().exists()) {
            ref.set(
                Chat(
                    id = id, adId = ad.id, adTitle = ad.title, adImage = ad.imageUrls.firstOrNull().orEmpty(),
                    participants = listOf(buyerId, ad.ownerId), buyerId = buyerId, sellerId = ad.ownerId,
                    buyerName = buyerName, sellerName = ad.ownerName, lastMessageAt = Timestamp.now(),
                ),
            ).await()
        }
        id
    }

    fun myChats(uid: String): Flow<List<Chat>> = callbackFlow {
        val reg = chats.whereArrayContains("participants", uid)
            .orderBy("lastMessageAt", Query.Direction.DESCENDING)
            .addSnapshotListener { s, _ ->
                trySend(s?.documents?.mapNotNull { d -> d.toObject<Chat>()?.copy(id = d.id) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    fun chat(id: String): Flow<Chat?> = callbackFlow {
        val reg = chats.document(id).addSnapshotListener { s, _ ->
            trySend(s?.toObject<Chat>()?.copy(id = id))
        }
        awaitClose { reg.remove() }
    }

    fun messages(chatId: String): Flow<List<Message>> = callbackFlow {
        val reg = chats.document(chatId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING).limitToLast(200)
            .addSnapshotListener { s, _ ->
                trySend(s?.documents?.mapNotNull { d -> d.toObject<Message>()?.copy(id = d.id) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun send(chatId: String, senderId: String, text: String, offer: Long? = null): Result<Unit> = runCatching {
        val body = text.trim()
        require(body.isNotEmpty() || offer != null) { "Empty message" }
        val ref = chats.document(chatId)
        ref.collection("messages").add(Message(senderId = senderId, text = body, offerAmount = offer, createdAt = Timestamp.now())).await()
        val preview = if (offer != null) "Offer: ₹$offer" else body.take(120)
        ref.update(mapOf("lastMessage" to preview, "lastMessageAt" to Timestamp.now())).await()
    }
}
