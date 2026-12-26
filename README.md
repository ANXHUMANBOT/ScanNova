# ScanNova

**Your documents. Digitized. Organized. Private.**

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-357E4A?logo=android&logoColor=white)
[![MIT License](https://img.shields.io/badge/License-MIT-6366F1)](LICENSE)
![Offline](https://img.shields.io/badge/Works-offline-475569)

ScanNova turns paper documents into searchable, shareable files on Android. Capture pages with the camera or import existing photos and PDFs, organize them in a local library, and export them when needed. Image processing and text recognition run on your device.

## What you can do

| Workflow | Features |
| --- | --- |
| Capture | Scan single or multiple pages with automatic edge detection or manual capture. Split open-book spreads into two pages. Scan documents, receipts, ID cards, business cards, QR codes, and barcodes. |
| Edit | Correct perspective, adjust the crop, rotate pages, and apply grayscale or black-and-white filters. |
| Read and organize | Extract and edit text with on-device English and Hindi OCR. Use folders, tags, favorites, and local search across document titles and recognized text. |
| Export and share | Make image-only or searchable PDFs, DOCX files, plain text, and Markdown. |
| Work with existing PDFs | Combine or split files, extract pages, convert between images and PDFs, compress files, or add a PDF password. |

## Screenshots

These repository screenshots show the library, scanner, and favorites in an earlier build. The current theme and navigation may differ.

| Document library | Camera scanner | Favorites |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01-library.png" alt="Document library empty state" width="220"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02-scanner.png" alt="Scanner viewfinder and capture controls" width="220"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03-favorites.png" alt="Favorites empty state" width="220"> |

## Install and build

You’ll need Android Studio, JDK 21 for the Gradle daemon, and Android SDK Platform 36. ScanNova runs on Android 7.0 (API 24) and later. The first build needs network access to resolve the Gradle distribution and project dependencies. Open the cloned folder in Android Studio and sync the project, or use the Gradle wrapper from a terminal.

Set `sdk.dir` in the untracked `local.properties` file to your Android SDK location if Android Studio has not already configured it:

```properties
sdk.dir=C:\\Users\\YOUR_NAME\\AppData\\Local\\Android\\Sdk
```

On macOS, the usual location is `/Users/YOUR_NAME/Library/Android/sdk`; on Linux, it is `/home/YOUR_NAME/Android/Sdk`. Use the actual SDK location configured on your machine.

Clone the repository:

```shell
git clone https://github.com/ANXHUMANBOT/ScanNova.git
cd ScanNova
```

Build and run the unit tests:

```shell
# Windows PowerShell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleRelease

# macOS / Linux
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

The universal debug APK is at `app/build/outputs/apk/debug/app-universal-debug.apk`. With Android SDK Platform-Tools on your PATH and a device connected, install it with:

```shell
adb install -r app/build/outputs/apk/debug/app-universal-debug.apk
```

Release APKs are under `app/build/outputs/apk/release/`. They are signed with the debug keystore and are for local installation only, not production distribution. The application ID is `com.scanova.app`; Android installs ScanNova alongside the upstream app.

## Technology and architecture

| Layer | Implementation |
| --- | --- |
| UI and state | Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModels, and Coroutines/Flow |
| Capture and processing | CameraX for capture and frame analysis, OpenCV for document geometry and image processing, and ZXing for barcode decoding |
| OCR | Tesseract4Android with bundled English and Hindi language data |
| Storage | Room for document metadata, Android app-private files for scans, and DataStore for QR history |
| PDF and export | Android PDF APIs and PDFBox-Android for PDF creation and tools, with dedicated exporters for DOCX and text formats |

The `app` module is organized into `ui/` and `core/` under the original Kotlin namespace. Compose screens route user actions to ViewModels. The core processing components handle detection, perspective correction, enhancements, and OCR. The repository and file storage layer persist scans locally, and exporters prepare files for Android sharing.

## Privacy

ScanNova does not request the Internet permission and has no account, cloud sync, advertising, or analytics service. Capture, processing, OCR, and library search happen on the device. Camera access enables capture, and optional notifications expose shortcuts to scanner modes. Android sharing and printing can hand documents off to other apps at your direction.

The vault PIN is stored as a SHA-256 hash; this verifies the PIN but does not encrypt the underlying document files. English and Hindi OCR models are bundled under `app/src/main/assets/tessdata/` and copied to the app-private `files/tesseract/tessdata/` directory on first use. Choose the OCR language in Settings. See the [security policy](SECURITY.md) for reporting concerns.

## Attribution and license

ScanNova is based on [DocScannerPro](https://github.com/REBEL-ROOT/DocScannerPro) by **REBEL-ROOT**, credited as REBELROOT in the original copyright notice. The original [MIT license](LICENSE) is included in the repository and APK. See the [third-party notices](docs/THIRD_PARTY_LICENSES.md) and [changelog](CHANGELOG.md) for dependency credits and project modifications.

See [Contributing](CONTRIBUTING.md) to work on ScanNova.
