# Upstream F-Droid packaging

The original DocScannerPro project by REBEL-ROOT maintained the recipe at [`fdroid/com.rebelroot.docscannerpro.yml`](../fdroid/com.rebelroot.docscannerpro.yml). It records builds for the upstream package ID and source repository. Its Tesseract4Android 4.9.0 source-library step publishes the dependency to local Maven before building the app.

ScanNova uses `com.scanova.app`. A ScanNova submission would require its own recipe pinned to ScanNova source, followed by F-Droid lint, scan, isolated build, reproducibility checks, and maintainer review.

See the [upstream audit](F-DROID_AUDIT.md), [status notes](F-DROID_STATUS.md), and [recipe directory](../fdroid/README.md).
