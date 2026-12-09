# ScanNova release checklist

- Start from a clean checkout in the [ScanNova repository](https://github.com/ANXHUMANBOT/ScanNova). Match the release tag to the intended application version.
- Use JDK 21, Android SDK Platform 36, and the checked-in Gradle wrapper. Run the unit tests and build the release APKs.
- Review the signing configuration before publishing. The current release build uses the local debug signing configuration. Keep distribution signing keys and credentials outside the repository.
- Verify installation and updates, camera capture, photo and PDF import, OCR, document search, and exports on physical devices.
- Inspect the merged release manifest. ScanNova requests camera access and optional notifications. Check that the build has no Internet permission.
- Review the artifacts and release notes before publishing. The [GitHub Actions workflow](../.github/workflows/build.yml) builds release APKs and attaches them to releases for `v*` tags.

The [upstream F-Droid notes](F-DROID.md) describe the original DocScannerPro packaging.
