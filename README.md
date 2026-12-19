# AmdBuySell

> Buy & sell anything in **Ahmedabad** — an OLX-style classifieds app for Android, built with Kotlin, Jetpack Compose and the free tiers of Firebase and Cloudinary.

![Android CI](https://github.com/OWNER/AmdBuySell/actions/workflows/android-ci.yml/badge.svg)
![License: MIT](https://img.shields.io/badge/license-MIT-green.svg)
![minSdk 24](https://img.shields.io/badge/minSdk-24-blue.svg)

## Features (v0.1)

| Area | What works |
|---|---|
| Accounts | Email sign-up/login, email verification, password reset, optional Google sign-in |
| Browse | Category chips (12 OLX categories), 2-column feed, infinite scroll, offline cache |
| Search & filter | Keyword search, locality (38 Ahmedabad areas), price range, sort (newest / price) |
| Post ads | Up to 8 photos (auto-compressed), category, condition, price + negotiable, locality, edit later |
| Ad detail | Photo pager, share, favourite, report, view counter, safety tips |
| Chat | Real-time buyer ↔ seller chat per ad, "Make an offer" messages |
| My ads | Edit, mark as sold / re-activate, delete |
| Favourites | Saved ads synced across devices |
| Trust & safety | Report ad, Firestore security rules, per-buyer one-review rule, safety tips |
| Reviews | Seller ratings backend + profile rating (UI for writing reviews is on the [roadmap](docs/ROADMAP.md)) |

Not yet done (see [ROADMAP](docs/ROADMAP.md)): push notification *sending*, phone-OTP login, featured-ad payments, admin web console, maps.

## Tech stack (all free tier)

Kotlin 2 · Jetpack Compose · Material 3 · Hilt · Navigation Compose · Coroutines/Flow · Coil · Firebase Auth/Firestore/FCM/Crashlytics/Analytics · Cloudinary (images) · OkHttp · GitHub Actions · JUnit/MockK/Turbine.

## Quick start

1. Install Android Studio (Koala or newer) with JDK 17.
2. Clone: `git clone https://github.com/OWNER/AmdBuySell.git`
3. Follow **[docs/SETUP.md](docs/SETUP.md)** (about 15 minutes): create the Firebase project, download `google-services.json`, create a Cloudinary unsigned preset, copy `local.properties.example` → `local.properties`.
4. Run the `app` configuration on an emulator or device.

## Project layout

```
app/src/main/java/com/amdbuysell/app/
  core/      constants (categories, Ahmedabad localities), validators
  domain/    models
  data/      repositories (Firebase), image upload
  di/        Hilt modules
  ui/        theme, navigation, screens (auth, home, detail, post, chat, profile)
  service/   FCM
firebase/    Firestore rules + indexes
docs/        PRD, architecture, ADRs, data model, test plan, roadmap, release guide
.github/     CI, issue/PR templates, Dependabot, CODEOWNERS
```

## Documentation

[PRD & OLX analysis](docs/PRD.md) · [Architecture](docs/ARCHITECTURE.md) · [Decisions (ADRs)](docs/DECISIONS.md) · [Data model](docs/DATA_MODEL.md) · [Setup](docs/SETUP.md) · [Test plan](docs/TEST_PLAN.md) · [Release](docs/RELEASE.md) · [Roadmap](docs/ROADMAP.md)

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md). Security issues: [SECURITY.md](SECURITY.md).

## License

MIT, see [LICENSE](LICENSE).
