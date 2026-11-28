# Changelog

All notable changes to **UPI Payment Relay** are documented in this file.

## [1.0.0] - 2026-11-28

### Added
- **UPI Intent Receiver (`upi://pay`)**: Registers via `ACTION_VIEW` (`CATEGORY_DEFAULT`, `CATEGORY_BROWSABLE`) with `singleTop` + `onNewIntent` handling and token-based deduplication.
- **UPI URI Parser & Reconstructor**: Pure-Kotlin parser/validator and RFC 3986 URI builder preserving all payment parameters (`pa`, `pn`, `am`, `tn`, `tr`, `mc`, `cu`, `tid`, `mam`, `mode`, `orgid`, `url`, `sign`, and extra parameters) with unit tests.
- **Offline QR Payment Relay**: Generates 800×800 high-contrast QR codes offline via ZXing, with **Copy payment details**, **Share payment URI**, **Regenerate QR**, **Open in Another UPI App**, and **Mark Payment Done** (with confirmation dialog).
- **Payment Instructions Screen**: 5-step payer guide, security notice, and non-affiliation disclaimer (NPCI/RBI/banks).
- **UPI Tools**:
  - **Scan QR to Retrieve UPI ID**: Camera scanner and offline Gallery image QR decoder.
  - **Scanned QR History**: Unlimited local on-device history grouped date-wise with **Delete Day**, individual delete, **Clear All**, and offline **JSON Backup & Restore**.
  - **Create Payment QR**: Generate a UPI QR from any UPI ID, name, amount, and note.
  - **Account No + IFSC to UPI QR**: Builds NPCI IFSC VPAs (`<account>@<ifsc>.ifsc.npci`) with validation and unit tests.
- **Adaptive App Icon**: Layered teal adaptive launcher icon (`ic_launcher` / `ic_launcher_round`).
- **Build & CI**: GitHub Actions workflow for unit tests, signed release APKs, and tag-based GitHub Releases, plus `build_apk_colab.ipynb` for Google Colab builds.
