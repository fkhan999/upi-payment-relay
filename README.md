# UPI Payment Relay

**Let a friend scan and pay your UPI bill from their phone when your own bank or UPI app isn't working.**

UPI Payment Relay turns any UPI payment prompt on your phone into a clean, scannable QR code—so someone next to you (or on WhatsApp) can scan it with their UPI app and complete the payment on your behalf.

> **100% Private & Offline:** This app has **no internet permission**. It never sees your bank account, never asks for your UPI PIN or OTP, and never sends any data anywhere.

---

## How It Works (3 Simple Steps)

1. **Tap "Pay with UPI"** in any shopping app, biller, or website on your phone.
2. **Choose "UPI Payment Relay"** from the list of UPI apps.
3. **Show the QR code** on your screen (or share it as an image) so a friend can scan it with GPay, PhonePe, Paytm, BHIM, or any UPI app and pay.

When they're done, tap **Mark Payment Done** to return to your original app and check your order status.

---

## When Is This Useful?

- **No QR is shown on mobile:** On Android, both mobile websites and shopping apps jump straight to UPI apps without ever showing a QR code—so a friend next to you can't scan your screen. **UPI Payment Relay** turns that invisible UPI link into a scannable QR code.
- **Your bank's UPI server is down** right when you're trying to check out.
- **You hit your daily UPI limit** or have low balance in your account, and a friend/family member is paying for you.
- **You're using a secondary phone or tablet** that doesn't have your SIM card or banking app installed.
- **You want to avoid typing mistakes**—merchant payments include exact amounts, order IDs, and notes that get copied into the QR automatically.

---

## Built-In Features

- **Share QR as an Image (PNG):** Send the actual scannable QR picture directly on WhatsApp or Telegram.
- **Open in Another UPI App:** Changed your mind? Forward the payment straight to another UPI app on your phone.
- **Scan QR to Get UPI ID:** Scan any QR with your camera (or pick a screenshot from your gallery) to copy just the UPI ID.
- **Scanned QR History:** Keeps a local, date-wise list of QR codes you've scanned, with **Delete Day**, **Backup**, and **Restore** to a file on your phone.
- **Create Payment QR:** Enter any UPI ID, optional amount, and note to make your own QR code.
- **Bank Account + IFSC to QR:** Have only someone's bank account number and IFSC code? Turn it into a scannable UPI QR code.

---

## Download & Install

1. Go to the [**Releases**](https://github.com/fkhan999/upi-payment-relay/releases/latest) page.
2. Download the `.apk` file (for example, `upi-payment-relay-v1.0.0.apk`).
3. Open it on your Android phone (Android 8.0 or newer) and tap **Install**.

---

## Important Safety & Disclaimer

- **Does not make or verify payments:** This app only shows the payment request as a QR code. It cannot check whether a payment succeeded. Always confirm directly with your friend or the merchant's order screen.
- **Never asks for PINs or OTPs:** Your friend authorizes the payment inside their own UPI app.
- **Independent App:** **UPI Payment Relay** is not affiliated with, endorsed by, or connected to **NPCI, RBI, any bank, or any financial institution**. Use of this app is at your **sole discretion**, and you are solely responsible for verifying the recipient, amount, and payment outcome.

---

## For Developers

<details>
<summary>Technical details, limitations, building from source, and ADB testing</summary>

### Android & UPI Limitations
1. **Android 11+ Package Visibility (`<queries>`):** Apps targeting API 30+ only see `upi://pay` handlers if they declare `<queries>` for the `upi` scheme. Apps with a hardcoded allowlist of PSP packages or `Intent.setPackage(...)` will not display third-party handlers.
2. **Custom In-App Choosers:** Some payment gateways render their own picker filtered to NPCI-certified PSP apps or vendor-specific schemes (`tez://`, `phonepe://`, `paytmmp://`).
3. **No PSP Callback (`startActivityForResult`):** This app does not return a `Status=SUCCESS` PSP result; merchant apps rely on their own backend/gateway polling when you return to them.
4. **Dynamic Merchant Timeouts:** Intents with `sign` or `url` parameters may expire quickly on the merchant's server.
5. **Wallet / e₹ Compatibility:** Relays any standard `upi://pay` intent (including supported wallet or e₹ load flows, subject to the provider's terms and interoperability rules).

### Architecture
- **Kotlin + Jetpack Compose + Material 3** (Gradle Kotlin DSL, minSdk 26, targetSdk 35)
- **Offline QR:** `com.google.zxing:core` + `com.journeyapps:zxing-android-embedded`
- **Project Layout:**
  - `domain/upi/UpiUriParser.kt` & `UpiUriBuilder.kt` — Pure-Kotlin `upi://pay` parser/validator and RFC 3986 URI reconstructor
  - `domain/upi/BankAccountUpiBuilder.kt` — `<account>@<ifsc>.ifsc.npci` builder
  - `data/qr/QrCodeGenerator.kt` & `QrImageDecoder.kt` — Offline QR generation & gallery image decoding
  - `data/history/ScannedQrHistoryStore.kt` — Local `SharedPreferences` JSON history, date-wise delete, backup & restore
  - `ui/` — `RelayViewModel`, `PaymentRequestScreen`, `QrRelayScreen`, `ToolsScreen`, `InstructionsScreen`

### Building the APK
- **GitHub Actions:** Pushes to `main` and `v*` tags run `gradle testDebugUnitTest` and build the APK via [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) (uses `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` secrets when configured, or falls back to `assembleDebug`).
- **Google Colab:** Run [`build_apk_colab.ipynb`](build_apk_colab.ipynb) Cells 1 → 4.
- **Local CLI (JDK 17 + Android SDK 35):**
  ```bash
  gradle testDebugUnitTest assembleDebug
  ```

### Testing via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -a android.intent.action.VIEW \
  -d "upi://pay?pa=merchant@okaxis&pn=Fresh%20Mart&am=249.50&cu=INR&tn=Order%204821&tr=TXN001"
```

</details>

---

## License

Licensed under the [MIT License](LICENSE).
