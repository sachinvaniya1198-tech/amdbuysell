# Firestore data model

```
users/{uid}                 displayName, email, phone, photoUrl, locality, about, ratingSum, ratingCount, fcmToken, createdAt
  favorites/{adId}          createdAt
  blocked/{otherUid}        at
  reviews/{reviewerUid}     reviewerId, reviewerName, rating(1-5), comment, createdAt
ads/{adId}                  ownerId, ownerName, title, description, price, negotiable, category, condition,
                            locality, city, imageUrls[], status(active|sold|hidden), searchTokens[], views,
                            favoriteCount, featuredUntil, createdAt
chats/{adId_buyerId}        adId, adTitle, adImage, participants[], buyerId, sellerId, buyerName, sellerName,
                            lastMessage, lastMessageAt
  messages/{id}             senderId, text, offerAmount?, createdAt
reports/{id}                adId, reporterId, reason, details, createdAt
```

Indexes: `firebase/firestore.indexes.json` (deploy with `firebase deploy --only firestore`). If the app logs a "requires an index" error, tap the link in Logcat to create the missing combination and add it to the file.

Moderation: moderators review `reports` in the Firebase console and set `ads/{id}.status = "hidden"` (console writes bypass rules).
