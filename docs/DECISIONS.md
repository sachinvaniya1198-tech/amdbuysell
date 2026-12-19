# Architecture Decision Records

## ADR-001: Native Kotlin + Jetpack Compose
Chosen by the product owner. Best performance and Material 3 support; Android-only is acceptable for Ahmedabad's market (Android-dominant).

## ADR-002: Cloudinary instead of Firebase Storage
Firebase Storage for newly created projects requires the paid Blaze plan, which breaks the "free tools only" constraint. Cloudinary offers an unsigned upload preset on its free plan. Trade-off: unsigned presets can be abused, so restrict the preset (folder, max size, allowed formats) and rotate if abused. Alternative later: Supabase Storage or Cloudflare R2.

## ADR-003: No custom backend in v1
Firebase client SDK + security rules keeps cost at zero and ships fastest. Anything that needs trusted code (sending push, rating aggregation, moderation, payments) is deferred to a free Cloudflare Worker or Cloud Functions if the project moves to Blaze.

## ADR-004: Keyword search with `searchTokens`
Firestore has no full-text search. Title tokens + `array-contains` covers v1. Algolia/Typesense are better but add cost or hosting. Revisit at >10k ads.

## ADR-005: Email + Google login first, phone OTP later
Firebase phone auth SMS is quota-limited/billed in India. Email/Google is free. Add OTP once budget exists.

## ADR-006: Single Gradle module
Small team and codebase; modularise (`:core`, `:data`, `:feature-*`) when build times or ownership demand it.
