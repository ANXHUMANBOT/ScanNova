# F-Droid packaging status

The repository carries the upstream DocScannerPro recipe for `com.rebelroot.docscannerpro`. ScanNova uses `com.scanova.app` and would require a separate recipe and review.

The upstream recipe uses the Tesseract4Android 4.9.0 source library to prepare OCR. The English and Hindi trained data are bundled under `app/src/main/assets/tessdata/` and covered by the [trained-data license](TESSDATA_APACHE-2.0.txt).

The [ScanNova release checklist](RELEASE.md) covers the GitHub build and release workflow.
