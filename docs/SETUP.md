# Setup guide

## 1. Firebase (free Spark plan)
1. https://console.firebase.google.com → Add project `amdbuysell`.
2. Add Android apps: `com.amdbuysell.app` and `com.amdbuysell.app.debug`. Add your debug SHA-1 (`./gradlew signingReport`) for Google sign-in.
3. Download `google-services.json` → place in `app/` (git-ignored).
4. Build → Authentication → enable **Email/Password** and **Google**. Copy the *Web client ID* into `GOOGLE_WEB_CLIENT_ID`.
5. Build → Firestore Database → create in production mode, region `asia-south1` (Mumbai).
6. Deploy rules and indexes:
   ```
   npm i -g firebase-tools && firebase login
   cd firebase && firebase use --add && firebase deploy --only firestore
   ```
7. Enable Crashlytics and Analytics (optional).

## 2. Cloudinary (free plan)
1. Create an account at cloudinary.com, note the **cloud name**.
2. Settings → Upload → Add upload preset: *Signing mode = Unsigned*, folder `amdbuysell`, allowed formats `jpg,png,webp`, enable moderation if available.
3. Put the cloud name and preset name in `local.properties`.

## 3. Local config
```
cp local.properties.example local.properties   # fill in the values
```
Open in Android Studio → Sync → Run.

## 4. CI secrets
CI builds with a placeholder `google-services.json`; no secrets needed. For release signing add `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` as repository secrets (see RELEASE.md).

## 5. Gradle wrapper
The wrapper jar is not generated in this repo snapshot. Android Studio creates it on first sync, or run `gradle wrapper --gradle-version 8.9` and commit the `gradle/wrapper` files.
