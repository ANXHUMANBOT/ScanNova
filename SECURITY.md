# Security

ScanNova is designed to keep document content on the local device.

## Reporting a vulnerability

Do not publish sensitive vulnerability details in a public issue.

Use the repository’s [Security tab](https://github.com/ANXHUMANBOT/ScanNova/security) to check whether private vulnerability reporting is available. If needed, contact a maintainer privately before sharing details.

## Security principles

- No application-level account system
- No required cloud service
- No analytics or advertising SDK
- No document upload service
- App-private scan files and an in-app PIN gate for the vault
- Scoped storage and Android system file pickers
- Minimal runtime permissions

Security-sensitive changes should include regression tests and an explanation of how the change affects data exposure, persistence and export paths.
