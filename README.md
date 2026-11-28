# UPI Payment Relay (Android)

An offline-first Android utility that registers as a `upi://pay` intent handler, extracts incoming UPI payment request details, and displays a standards-compatible QR code so another person can scan and pay using their own UPI app.

> **Important:** This app **never executes payments**, never collects UPI PINs, OTPs, or bank credentials, and cannot verify whether a payment succeeded. Payment verification is the responsibility of the recipient.

---

## Android & UPI Intent-Resolution Limitations

Before relying on this app across all merchants, note the following platform and ecosystem constraints:

1. **Android 11+ Package Visibility (`<queries>`)**: Apps targeting API 30+ only see `upi://pay` handlers if they declare `<queries>` for the `upi` scheme. Most payment SDKs do this, but apps that hardcode an allowlist of known PSP packages (e.g., Google Pay, PhonePe, Paytm) in `<queries>` or call `Intent.setPackage(...)` will not display third-party handlers.
2. **Custom Payment-Gateway Choosers**: Some merchant apps and SDKs render their own in-app UPI app picker filtered to NPCI-certified PSP apps or vendor-specific schemes (`tez://`, `phonepe://`, `paytmmp://`) rather than firing a generic `ACTION_VIEW` for `upi://pay`.
3. **No PSP Callback (`startActivityForResult`)**: Because this app relays payment via QR to another device rather than executing a PSP transaction locally, merchant apps waiting on an `ActivityResult` (`Status=SUCCESS&txnId=...`) will not automatically receive confirmation. Always confirm payment status with the recipient/merchant separately.
4. **Dynamic Merchant Timeouts**: Intents containing `sign` or `url` parameters may have short merchant-side expiration windows.

---

## Architecture

- **Kotlin + Jetpack Compose + Material 3** (Gradle Kotlin DSL)
- **Domain layer** (`domain/model`, `domain/upi`):
  - `UpiUriParser`: Pure-Kotlin `upi://pay` parser and validator (preserves critical parameters without silent mutation; decodes `%XX` UTF-8 sequences without corrupting `+` in base64 signatures).
  - `UpiUriBuilder`: Reconstructs standards-compatible `upi://pay?...` URIs with RFC 3986 percent-encoding (`%20` for spaces).
- **Data layer** (`data/qr`):
  - `QrCodeGenerator`: Generates 800×800 high-contrast QR bitmaps completely offline via `com.google.zxing:core`.
- **UI layer** (`ui/`):
  - `RelayViewModel` + `RelayUiState`: Lifecycle-safe state management with intent-token deduplication (`onCreate` when `savedInstanceState == null` + `onNewIntent` with `launchMode="singleTop"`).
  - **Screen 1 (`PaymentRequestScreen`)**: Displays extracted Payee Name, Payee UPI ID (`pa`), Amount (`am`), Note (`tn`), Reference (`tr`), and additional parameters, plus validation warnings and **Generate Payment QR**.
  - **Screen 2 (`QrRelayScreen`)**: High-contrast QR code on a pure white card, scan instructions, summary, **Copy payment details**, **Share payment URI**, **Regenerate QR**, and **Back to payment details**.
  - **Screen 3 (`InstructionsScreen`)**: Step-by-step guide for the person scanning and paying.

---

## Building the APK in Google Colab

A ready-to-run Colab notebook is included at [`build_apk_colab.ipynb`](build_apk_colab.ipynb):

1. Zip this project directory:
   ```bash
   zip -r upi_intent.zip . -x "*.git*"
   ```
2. Open [Google Colab](https://colab.research.google.com/), upload `build_apk_colab.ipynb`, and run the 4 cells in order.
3. The notebook installs OpenJDK 17, Gradle 8.9, and Android SDK 35, runs `gradle testDebugUnitTest assembleDebug`, and downloads `app-debug.apk`.

## Building Locally in Android Studio

1. Open `/Users/fkhan/upi_intent` in **Android Studio** (Ladybug or newer) with JDK 17 and Android SDK 35.
2. Let Gradle sync dependencies.
3. Run unit tests:
   ```bash
   gradle testDebugUnitTest
   ```
4. Build debug APK:
   ```bash
   gradle assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`

---

## Testing via ADB

Install the APK on a connected Android device/emulator:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Simulate an incoming UPI payment intent:

```bash
adb shell am start -a android.intent.action.VIEW \
  -d "upi://pay?pa=merchant@okaxis&pn=Fresh%20Mart&am=249.50&cu=INR&tn=Order%204821&tr=TXN001"
```

Test a new intent while the app is already running (`onNewIntent`):

```bash
adb shell am start -a android.intent.action.VIEW \
  -d "upi://pay?pa=friend@ybl&pn=Rahul&am=150&cu=INR&tn=Dinner"
```
