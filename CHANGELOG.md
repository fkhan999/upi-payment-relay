# Changelog

All notable changes to **UPI Payment Relay** are documented in this file.

## [1.0.0] - 2026-11-28

Initial release of **UPI Payment Relay** — an offline-first `upi://pay` intent receiver and QR payment relay app.

### Highlights
- **UPI Intent Relay (`upi://pay`)**: Intercepts incoming UPI payment intents, displays all extracted payment details, and generates an offline high-contrast QR code for another person to scan and pay.
- **Relay Actions**: Copy payment details, share URI, regenerate QR, open in another UPI app, and **Mark Payment Done** (with confirmation dialog) to return to the source app.
- **UPI Tools**: Scan QR to retrieve UPI ID (Camera & Gallery), unlimited date-wise Scanned QR History with offline JSON Backup & Restore, **Create Payment QR**, and **Account No + IFSC to UPI QR**.
- **Privacy & Security**: Zero `INTERNET` permission, 100% offline processing, MIT License, and clear non-affiliation / user-responsibility disclaimers.
