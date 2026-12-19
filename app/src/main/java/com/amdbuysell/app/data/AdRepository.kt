package com.amdbuysell.app.data

import com.amdbuysell.app.core.AdStatus
import com.amdbuysell.app.core.Limits
import com.amdbuysell.app.core.Validators
import com.amdbuysell.app.domain.model.Ad
import com.amdbuysell.app.domain.model.AdFilter
import com.amdbuysell.app.domain.model.Report
import com.amdbuysell.app.domain.model.Review
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class AdPage(val ads: List<Ad>, val cursor: DocumentSnapshot?, val endReached: Boolean)

@Singleton
class AdRepository @Inject constructor(private val db: FirebaseFirestore) {
    private val ads = db.collection("ads")

    /**
     * Server side: status, category, locality, first keyword (array-contains), ordering.
     * Client side: price range and remaining keywords (Firestore cannot combine them).
     * See docs/DECISIONS.md (ADR-004) for why we avoid paid search (Algolia) in v1.
     */
    suspend fun search(filter: AdFilter, cursor: DocumentSnapshot? = null): Result<AdPage> = runCatching {
        var q: Query = ads.whereEqualTo("status", AdStatus.ACTIVE)
        filter.category?.let { q = q.whereEqualTo("category", it) }
        filter.locality?.let { q = q.whereEqualTo("locality", it) }
        val tokens = Validators.searchTokens(filter.query)
        tokens.firstOrNull()?.let { q = q.whereArrayContains("searchTokens", it) }
        q = when (filter.sort) {
            "PRICE_LOW" -> q.orderBy("price", Query.Direction.ASCENDING)
            "PRICE_HIGH" -> q.orderBy("price", Query.Direction.DESCENDING)
            else -> q.orderBy("createdAt", Query.Direction.DESCENDING)
        }
        cursor?.let { q = q.startAfter(it) }
        val snap = q.limit(Limits.PAGE_SIZE).get().await()
        val list = snap.documents.mapNotNull { d -> d.toObject<Ad>()?.copy(id = d.id) }.filter { ad ->
            (filter.minPrice == null || ad.price >= filter.minPrice) &&
                (filter.maxPrice == null || ad.price <= filter.maxPrice) &&
                tokens.drop(1).all { it in ad.searchTokens }
        }
        AdPage(list, snap.documents.lastOrNull(), snap.size() < Limits.PAGE_SIZE)
    }

    suspend fun get(id: String): Result<Ad> = runCatching {
        val d = ads.document(id).get().await()
        d.toObject<Ad>()?.copy(id = d.id) ?: error("Ad not found")
    }

    suspend fun incrementViews(id: String) {
        runCatching { ads.document(id).update("views", FieldValue.increment(1)).await() }
    }

    suspend fun create(ad: Ad): Result<String> = runCatching {
        val ref = ads.document()
        val data = ad.copy(
            id = ref.id, status = AdStatus.ACTIVE,
            searchTokens = Validators.searchTokens(ad.title), createdAt = Timestamp.now(),
        )
        ref.set(data).await()
        ref.id
    }

    suspend fun update(ad: Ad): Result<Unit> = runCatching {
        ads.document(ad.id).update(
            mapOf(
                "title" to ad.title, "description" to ad.description, "price" to ad.price,
                "negotiable" to ad.negotiable, "category" to ad.category, "condition" to ad.condition,
                "locality" to ad.locality, "imageUrls" to ad.imageUrls,
                "searchTokens" to Validators.searchTokens(ad.title),
            ),
        ).await()
    }

    suspend fun setStatus(id: String, status: String): Result<Unit> = runCatching {
        ads.document(id).update("status", status).await()
    }

    suspend fun delete(id: String): Result<Unit> = runCatching { ads.document(id).delete().await() }

    fun myAds(uid: String): Flow<List<Ad>> = callbackFlow {
        val reg = ads.whereEqualTo("ownerId", uid).orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { s, _ ->
                trySend(s?.documents?.mapNotNull { d -> d.toObject<Ad>()?.copy(id = d.id) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    // ---- Favorites: users/{uid}/favorites/{adId} ----
    fun favoriteIds(uid: String): Flow<Set<String>> = callbackFlow {
        val reg = db.collection("users").document(uid).collection("favorites")
            .addSnapshotListener { s, _ -> trySend(s?.documents?.map { it.id }?.toSet().orEmpty()) }
        awaitClose { reg.remove() }
    }

    suspend fun toggleFavorite(uid: String, adId: String, add: Boolean): Result<Unit> = runCatching {
        val ref = db.collection("users").document(uid).collection("favorites").document(adId)
        if (add) ref.set(mapOf("createdAt" to Timestamp.now())).await() else ref.delete().await()
    }

    suspend fun favoriteAds(ids: Set<String>): List<Ad> =
        ids.chunked(10).flatMap { chunk ->
            ads.whereIn(com.google.firebase.firestore.FieldPath.documentId(), chunk).get().await()
                .documents.mapNotNull { d -> d.toObject<Ad>()?.copy(id = d.id) }
        }.filter { it.status == AdStatus.ACTIVE }

    // ---- Moderation ----
    suspend fun report(report: Report): Result<Unit> = runCatching {
        db.collection("reports").add(report.copy(createdAt = Timestamp.now())).await()
    }

    // ---- Seller reviews ----
    fun reviews(sellerId: String): Flow<List<Review>> = callbackFlow {
        val reg = db.collection("users").document(sellerId).collection("reviews")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { s, _ ->
                trySend(s?.documents?.mapNotNull { d -> d.toObject<Review>()?.copy(id = d.id) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun addReview(sellerId: String, review: Review): Result<Unit> = runCatching {
        // Doc id = reviewer uid: one review per buyer per seller (enforced in rules too).
        val userRef = db.collection("users").document(sellerId)
        val revRef = userRef.collection("reviews").document(review.reviewerId)
        db.runTransaction { tx ->
            val prev = tx.get(revRef)
            val prevRating = prev.getLong("rating") ?: 0L
            tx.set(revRef, review.copy(createdAt = Timestamp.now()))
            tx.update(
                userRef,
                mapOf(
                    "ratingSum" to FieldValue.increment(review.rating - prevRating),
                    "ratingCount" to FieldValue.increment(if (prev.exists()) 0 else 1),
                ),
            )
        }.await()
    }
}
