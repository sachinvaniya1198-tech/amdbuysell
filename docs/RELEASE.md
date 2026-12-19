# Release process
1. Update `versionCode`/`versionName` in `app/build.gradle.kts`; move CHANGELOG entries from *Unreleased*.
2. Tag: `git tag v0.1.0 && git push --tags`.
3. Build signed bundle locally (`./gradlew bundleRelease`) with a keystore kept **outside** git, or add a tag-triggered workflow using the secrets listed in SETUP.md.
4. Upload `.aab` to Google Play Console (one-time US$25 developer fee is the only unavoidable cost). Start with *Internal testing*, then *Closed testing* (Play requires a closed test period for new personal accounts), then Production.
5. Store listing needs: privacy policy URL, data-safety form, content rating, screenshots.
