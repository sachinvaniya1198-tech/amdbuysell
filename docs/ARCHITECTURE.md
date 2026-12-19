# Architecture

## 1. Overview
Single-module Android app, MVVM with unidirectional data flow. No custom server: the client talks to Firebase directly, protected by security rules.

```
Compose UI  ->  ViewModel (StateFlow)  ->  Repository  ->  Firebase Auth / Firestore
                                                       ->  Cloudinary (images, HTTPS)
```

## 2. Layers
- **ui/**: stateless composables + one `@HiltViewModel` per screen; state exposed as `StateFlow`.
- **data/**: repositories wrap Firebase SDK, convert callbacks to `suspend`/`Flow`, return `Result<T>`.
- **domain/model**: plain Kotlin data classes (Firestore-mappable).
- **core/**: pure logic (validators, constants), 100 % unit tested.
- **di/**: Hilt modules for FirebaseAuth, Firestore (persistent cache) and OkHttp.

## 3. Key flows
- **Search:** server-side filters (status, category, locality, first keyword via `array-contains` on `searchTokens`) + client-side price range and extra keywords. Cursor pagination, 20 per page.
- **Post ad:** validate → compress each image → upload to Cloudinary in parallel → write ad doc with `searchTokens`.
- **Chat:** chat id = `{adId}_{buyerId}` (idempotent), messages in sub-collection, snapshot listeners for real-time.
- **Favourites/Reviews:** sub-collections under the user; review doc id = reviewer uid (one per buyer).

## 4. Security
Authorization lives in `firebase/firestore.rules` (owner-only edits, participant-only chats, validated ad payloads, view counter can only be incremented by 1). Known limitation: rating counters are client-updated; move to a Cloud Function / Cloudflare Worker before launch at scale.

## 5. Free-tier capacity (verify current limits on each vendor's pricing page)
| Service | Used for | Free-tier note |
|---|---|---|
| Firebase Auth | Email/Google login | Generous free; phone SMS is limited/paid |
| Firestore (Spark) | All data | Daily read/write quota; cache + pagination keep reads low |
| FCM | Push | Free; sending needs a server key/token (see ROADMAP) |
| Crashlytics, Analytics | Stability and usage | Free |
| Cloudinary | Image hosting/CDN | Free credits per month; client-side compression stretches them |
| GitHub Actions | CI | Free for public repos |

## 6. Testing strategy
Unit tests (JUnit, MockK, Turbine) for core + ViewModels; Compose UI tests and Firebase Emulator rules tests are planned (TEST_PLAN.md).
