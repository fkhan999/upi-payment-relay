# UPI Payment Relay (Android)

An offline-first Android utility that acts as a **`upi://pay` intent receiver and QR payment relay**, plus built-in UPI QR tools.

When your own bank or UPI app is temporarily unavailable, you can select **UPI Payment Relay** from an app or website's UPI payment prompt, generate a standards-compatible QR code, and let a friend scan and pay on your behalf from their own UPI app.

## Why / Use Cases

- **Bank or UPI server downtime:** Your bank's UPI service is temporarily unavailable during checkout, so a friend or family member can pay for you immediately by scanning your screen.
- **Daily UPI limit or low balance:** You've hit your daily transaction limit or don't have enough balance in the linked account, and someone else is covering the payment.
- **Secondary / SIM-less device:** You're shopping or paying a bill on a tablet or secondary phone that doesn't have your UPI/banking app installed.
- **No manual VPA typing:** Merchant intents include exact amounts, transaction references (`tr`), and notes (`tn`) that are tedious and error-prone to type manually—relaying as a QR preserves every parameter intact.
- **Direct bank transfer via QR:** Generate a scannable UPI QR from just an Account Number and IFSC code when no UPI ID is handy.

> **Important Security & Verification Notice**
> - This app **never executes payments** and **never collects** UPI PINs, OTPs, or bank credentials.
> - This app **cannot verify** whether a payment succeeded. Payment confirmation is the responsibility of the recipient and original merchant/app.
> - All QR generation, QR decoding, and URI parsing happen **100% offline** on-device.

> **Disclaimer & Non-Affiliation**
> - **UPI Payment Relay** is an independent open-source utility and is **not affiliated with, endorsed by, or connected to NPCI, the Reserve Bank of India (RBI), any bank, or any financial institution**.
> - Use of this application is at the **user's sole discretion**. The user is **solely responsible** for verifying the payee UPI ID, amount, and payment completion before relying on any transaction.

---

## Features

### 1. UPI Intent Receiver & Confirmation (`PaymentRequestScreen`)
- Registers for `ACTION_VIEW` (`CATEGORY_DEFAULT` + `CATEGORY_BROWSABLE`) on `upi://pay` (and fallback `upi:` scheme handling).
- Extracts and displays all parameters accurately without silent mutation:
  - Payee Name (`pn`), Payee VPA (`pa`), Amount (`am`), Currency (`cu`)
  - Transaction Note (`tn`), Transaction Reference (`tr`), Merchant Code (`mc`), Transaction ID (`tid`), Minimum Amount (`mam`), Mode (`mode`), Org ID (`orgid`), Reference URL (`url`), Signature (`sign`), and any extra parameters.
- Surfaces validation warnings (e.g., missing payee name, open amount, non-INR currency, signed/expiring merchant intents) and rejects malformed/unsupported URIs gracefully.
- Includes a launcher mode to paste/test `upi://pay` URIs or load a sample payment request.

### 2. QR Payment Relay (`QrRelayScreen`)
- Generates an offline 800×800 high-contrast QR code (`com.google.zxing:core`) on a pure white card for reliable scanning even in Dark Mode.
- Actions alongside the QR:
  - **Copy payment details** — copies payee, VPA, amount, note, reference, and URI to clipboard.
  - **Share payment URI** — opens the Android share sheet with the reconstructed `upi://pay?...` URI.
  - **Regenerate QR** — re-renders the QR bitmap.
  - **Open in Another UPI App** — forwards the `upi://pay` intent to other installed UPI apps via `Intent.createChooser` (excluding UPI Payment Relay itself via `Intent.EXTRA_EXCLUDE_COMPONENTS`).
  - **Mark Payment Done** — shows an **"Are you sure?"** confirmation dialog reminding you that payment is not verified by this app, then clears the request and returns to the source app (`finish()`).

### 3. Payment Instructions (`InstructionsScreen`)
- Clear 5-step guide for the person scanning and completing the payment, plus verification reminders.

### 4. UPI Tools (`ToolsScreen`)
- **Scan QR to Retrieve UPI ID**:
  - Scan via **Camera** (`zxing-android-embedded` offline viewfinder) or pick a QR screenshot from **Gallery** (decoded offline via ZXing).
  - Extracts and displays the Payee UPI ID (`pa`), Payee Name, and Amount with **Copy UPI ID** and **Open in Relay**.
- **Scanned QR History**:
  - Automatically saves scanned UPI QR codes locally on-device (no entry limit, no `INTERNET` permission).
  - Grouped **date-wise** with **Delete Day**, individual entry delete, and **Clear All**.
  - **Backup & Restore**: Export your full history to a JSON file (`upi-relay-history-backup.json`) and restore/merge it anytime 100% offline.
- **Create Payment QR**:
  - Enter any Payee UPI ID (`pa`), plus optional Payee Name, Amount, and Note to generate a scannable UPI QR code.
- **Account No + IFSC to UPI QR**:
  - Converts a bank Account Number (6–20 digits) + 11-character IFSC code into the official NPCI IFSC VPA (`<account>@<ifsc>.ifsc.npci`), with optional Payee Name, Amount, and Note, and generates a scannable UPI QR code.

---

## Android & UPI Intent-Resolution Limitations

1. **Android 11+ Package Visibility (`<queries>`)**: Apps targeting API 30+ can only see `upi://pay` handlers if they declare `<queries>` for the `upi` scheme. Apps that hardcode an allowlist of known PSP packages or call `Intent.setPackage(...)` will not show third-party handlers.
2. **Custom Payment-Gateway Choosers**: Some merchant apps and SDKs render custom in-app pickers filtered to NPCI-certified PSP apps or vendor-specific schemes (`tez://`, `phonepe://`, `paytmmp://`) instead of firing a generic `upi://pay` chooser.
3. **No PSP Callback (`startActivityForResult`)**: Because payment happens on another person's device, this app does not return a `Status=SUCCESS` PSP result. Modern merchant apps typically poll their own backend/gateway when you return to them; always verify with the recipient/merchant directly.
4. **Dynamic Merchant Timeouts**: Intents carrying `sign` or `url` parameters may expire quickly on the merchant's side.
5. **Wallet / e₹ Compatibility**: This app relays any standard `upi://pay` intent (including supported wallet or e₹ load flows, subject to the provider's terms and interoperability rules).

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml                  # Launcher + upi://pay intent filters, CAMERA permission, <queries>
├── java/com/upirelay/app/
│   ├── MainActivity.kt                  # singleTop intent handling, onNewIntent, chooser & clipboard helpers
│   ├── data/
│   │   ├── history/
│   │   │   └── ScannedQrHistoryStore.kt # Local JSON history, date-wise delete, backup & restore
│   │   └── qr/
│   │       ├── QrCodeGenerator.kt       # Offline ZXing QR bitmap generator
│   │       └── QrImageDecoder.kt        # Offline ZXing gallery image QR decoder
│   ├── domain/
│   │   ├── model/UpiPaymentRequest.kt   # Immutable request model & validation warnings
│   │   └── upi/
│   │       ├── UpiUriParser.kt          # Pure-Kotlin upi://pay parser & validator
│   │       ├── UpiUriBuilder.kt         # RFC 3986 upi://pay URI reconstructor
│   │       └── BankAccountUpiBuilder.kt # Account No + IFSC -> <acct>@<ifsc>.ifsc.npci builder
│   └── ui/
│       ├── RelayUiState.kt              # Screen, intent, QR, scanner, and bank-form state
│       ├── RelayViewModel.kt            # Lifecycle-safe state management & token deduplication
│       ├── components/RelayComponents.kt
│       ├── screens/
│       │   ├── PaymentRequestScreen.kt
│       │   ├── QrRelayScreen.kt
│       │   ├── InstructionsScreen.kt
│       │   └── ToolsScreen.kt
│       └── theme/Theme.kt
└── res/
    ├── drawable/ic_launcher_background.xml
    ├── drawable/ic_launcher_foreground.xml
    └── mipmap-anydpi-v26/ic_launcher*.xml

app/src/test/java/com/upirelay/app/domain/upi/
├── UpiUriParserAndBuilderTest.kt
└── BankAccountUpiBuilderTest.kt
```

---

## Building the APK

### Option 1: GitHub Actions (Automatic & Signed Releases)
Every push to `main` or `v*` tag triggers [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml), which sets up JDK 17 + Gradle 8.9, runs `testDebugUnitTest`, builds the APK, and attaches `<repo-name>-<tag>.apk` to GitHub Releases on version tags.

To enable consistent **release APK signing** on GitHub Actions, add these 4 Repository Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`); otherwise it falls back cleanly to `assembleDebug`.

### Option 2: Google Colab
Open [`build_apk_colab.ipynb`](build_apk_colab.ipynb) in Google Colab and run Cells 1 → 4 in order to clone the repo, run unit tests, and download `app-debug.apk`.

### Option 3: Android Studio / Local CLI
Requires **JDK 17** and **Android SDK 35**:
```bash
gradle testDebugUnitTest assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## Testing via ADB

Install on a connected device or emulator:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Simulate an incoming UPI payment intent:
```bash
adb shell am start -a android.intent.action.VIEW \
  -d "upi://pay?pa=merchant@okaxis&pn=Fresh%20Mart&am=249.50&cu=INR&tn=Order%204821&tr=TXN001"
```

Simulate a new intent while the app is already open (`onNewIntent`):
```bash
adb shell am start -a android.intent.action.VIEW \
  -d "upi://pay?pa=friend@ybl&pn=Rahul&am=150&cu=INR&tn=Dinner"
```

---

## License

Licensed under the [MIT License](LICENSE).
