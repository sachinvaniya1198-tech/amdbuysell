package com.amdbuysell.app.domain.model

import com.google.firebase.Timestamp

data class Ad(
    val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val price: Long = 0,
    val negotiable: Boolean = true,
    val category: String = "",
    val condition: String = "",
    val locality: String = "",
    val city: String = "Ahmedabad",
    val imageUrls: List<String> = emptyList(),
    val status: String = "active",
    val searchTokens: List<String> = emptyList(),
    val views: Long = 0,
    val favoriteCount: Long = 0,
    val featuredUntil: Timestamp? = null,
    val createdAt: Timestamp? = null,
)

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val locality: String = "",
    val about: String = "",
    val ratingSum: Long = 0,
    val ratingCount: Long = 0,
    val fcmToken: String = "",
    val createdAt: Timestamp? = null,
) {
    val rating: Double get() = if (ratingCount == 0L) 0.0 else ratingSum.toDouble() / ratingCount
}

data class Chat(
    val id: String = "",
    val adId: String = "",
    val adTitle: String = "",
    val adImage: String = "",
    val participants: List<String> = emptyList(),
    val buyerId: String = "",
    val sellerId: String = "",
    val buyerName: String = "",
    val sellerName: String = "",
    val lastMessage: String = "",
    val lastMessageAt: Timestamp? = null,
)

data class Message(
    val id: String = "",
    val senderId: String = "",
    val text: String = "",
    val offerAmount: Long? = null,
    val createdAt: Timestamp? = null,
)

data class Report(
    val adId: String = "",
    val reporterId: String = "",
    val reason: String = "",
    val details: String = "",
    val createdAt: Timestamp? = null,
)

data class Review(
    val id: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAt: Timestamp? = null,
)

data class AdFilter(
    val query: String = "",
    val category: String? = null,
    val locality: String? = null,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val sort: String = "NEWEST",
)

val reportReasons = listOf("Spam or fake", "Prohibited item", "Wrong category", "Fraud / scam", "Offensive content", "Already sold", "Other")
