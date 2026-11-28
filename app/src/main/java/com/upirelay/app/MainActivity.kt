package com.upirelay.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upirelay.app.domain.model.UpiPaymentRequest
import com.upirelay.app.ui.IntentState
import com.upirelay.app.ui.RelayScreen
import com.upirelay.app.ui.RelayViewModel
import com.upirelay.app.ui.components.RelayTopBar
import com.upirelay.app.ui.components.formatUpiAmount
import com.upirelay.app.ui.screens.InstructionsScreen
import com.upirelay.app.ui.screens.PaymentRequestScreen
import com.upirelay.app.ui.screens.QrRelayScreen
import com.upirelay.app.ui.screens.ToolsScreen
import com.upirelay.app.ui.theme.UpiPaymentRelayTheme
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {

    private val viewModel: RelayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Show branded splash briefly on normal launcher open; keep instant on UPI intents
        if (savedInstanceState == null && intent?.action != Intent.ACTION_VIEW) {
            var keepSplashOnScreen = true
            splashScreen.setKeepOnScreenCondition { keepSplashOnScreen }
            Handler(Looper.getMainLooper()).postDelayed(
                { keepSplashOnScreen = false },
                LAUNCHER_SPLASH_DURATION_MS
            )
        }

        enableEdgeToEdge()

        // Process initial intent only on fresh launch (not on configuration-change recreation)
        if (savedInstanceState == null) {
            dispatchIncomingIntent(intent)
        }

        setContent {
            UpiPaymentRelayTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                val qrScannerLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
                    if (result.contents != null) {
                        viewModel.onScannedQrText(result.contents)
                    }
                }

                val galleryPickerLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) {
                        viewModel.decodeQrFromImage(this@MainActivity, uri)
                    }
                }

                val backupHistoryLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        runCatching {
                            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                                it.write(viewModel.exportHistoryJson())
                            } ?: error("Could not open file for writing.")
                        }.fold(
                            onSuccess = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("History backed up")
                                }
                            },
                            onFailure = { err ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(err.message ?: "Backup failed")
                                }
                            }
                        )
                    }
                }

                val restoreHistoryLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importHistoryFromUri(this@MainActivity, uri) { result ->
                            result.fold(
                                onSuccess = { count ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("History restored ($count entries)")
                                    }
                                },
                                onFailure = { err ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(err.message ?: "Restore failed")
                                    }
                                }
                            )
                        }
                    }
                }

                val backDestination = when (uiState.currentScreen) {
                    RelayScreen.QR_RELAY -> RelayScreen.REQUEST
                    RelayScreen.TOOLS -> RelayScreen.REQUEST
                    RelayScreen.INSTRUCTIONS -> if (uiState.intentState is IntentState.Valid &&
                        uiState.qrState !is com.upirelay.app.ui.QrState.Idle
                    ) {
                        RelayScreen.QR_RELAY
                    } else {
                        RelayScreen.REQUEST
                    }
                    RelayScreen.REQUEST -> null
                }

                BackHandler(enabled = backDestination != null) {
                    backDestination?.let { viewModel.navigateTo(it) }
                }

                val topBarTitle = when (uiState.currentScreen) {
                    RelayScreen.REQUEST -> "Payment Request"
                    RelayScreen.QR_RELAY -> "QR Payment Relay"
                    RelayScreen.INSTRUCTIONS -> "Payment Instructions"
                    RelayScreen.TOOLS -> "UPI Tools"
                }

                Scaffold(
                    topBar = {
                        RelayTopBar(
                            title = topBarTitle,
                            showBack = backDestination != null,
                            onBack = { backDestination?.let { viewModel.navigateTo(it) } },
                            onOpenTools = if (uiState.currentScreen != RelayScreen.TOOLS) {
                                { viewModel.navigateTo(RelayScreen.TOOLS) }
                            } else {
                                null
                            },
                            onOpenInstructions = if (uiState.currentScreen != RelayScreen.INSTRUCTIONS) {
                                { viewModel.navigateTo(RelayScreen.INSTRUCTIONS) }
                            } else {
                                null
                            }
                        )
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    when (uiState.currentScreen) {
                        RelayScreen.REQUEST -> {
                            PaymentRequestScreen(
                                intentState = uiState.intentState,
                                manualUriInput = uiState.manualUriInput,
                                onManualUriChange = viewModel::onManualUriChange,
                                onSubmitManualUri = viewModel::submitManualUri,
                                onLoadSample = viewModel::loadSampleRequest,
                                onGenerateQr = viewModel::generatePaymentQr,
                                onClearRequest = viewModel::clearRequest,
                                onOpenTools = { viewModel.navigateTo(RelayScreen.TOOLS) },
                                onOpenInstructions = { viewModel.navigateTo(RelayScreen.INSTRUCTIONS) },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        RelayScreen.TOOLS -> {
                            ToolsScreen(
                                scannedQrState = uiState.scannedQrState,
                                scannedHistory = uiState.scannedHistory,
                                createUpiForm = uiState.createUpiForm,
                                bankForm = uiState.bankForm,
                                onScanWithCamera = {
                                    val options = ScanOptions().apply {
                                        setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                        setPrompt("Scan a UPI QR code")
                                        setBeepEnabled(false)
                                        setOrientationLocked(false)
                                    }
                                    qrScannerLauncher.launch(options)
                                },
                                onPickQrImage = { galleryPickerLauncher.launch("image/*") },
                                onCopyUpiId = { vpa ->
                                    copyPlainText("UPI ID", vpa)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied UPI ID: $vpa")
                                    }
                                },
                                onRelayScannedUpi = viewModel::relayScannedUpi,
                                onOpenHistoryEntry = viewModel::openHistoryEntry,
                                onDeleteHistoryEntry = viewModel::deleteHistoryEntry,
                                onDeleteHistoryGroup = viewModel::deleteHistoryByIds,
                                onClearScannedHistory = viewModel::clearScannedHistory,
                                onBackupHistory = {
                                    backupHistoryLauncher.launch("upi-relay-history-backup.json")
                                },
                                onRestoreHistory = {
                                    restoreHistoryLauncher.launch(arrayOf("application/json", "text/plain"))
                                },
                                onUpdateCreateUpiForm = viewModel::updateCreateUpiForm,
                                onGenerateCustomUpiQr = viewModel::generateCustomUpiQr,
                                onUpdateBankForm = viewModel::updateBankForm,
                                onGenerateBankQr = viewModel::generateBankAccountQr,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        RelayScreen.QR_RELAY -> {
                            val validState = uiState.intentState as? IntentState.Valid
                            if (validState != null) {
                                QrRelayScreen(
                                    request = validState.request,
                                    reconstructedUri = validState.reconstructedUri,
                                    qrState = uiState.qrState,
                                    onCopyDetails = {
                                        copyPaymentDetails(validState.request, validState.reconstructedUri)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Payment details copied to clipboard")
                                        }
                                    },
                                    onShareUri = { uri -> sharePaymentUri(uri) },
                                    onShareQrImage = { bitmap ->
                                        shareQrImage(bitmap, validState.request)
                                    },
                                    onOpenInUpiApp = { uri ->
                                        if (!openInAnotherUpiApp(uri)) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("No other UPI app found on this device")
                                            }
                                        }
                                    },
                                    onRegenerateQr = viewModel::regenerateQr,
                                    onBackToDetails = { viewModel.navigateTo(RelayScreen.REQUEST) },
                                    onMarkPaymentDone = { returnToSourceApp() },
                                    onOpenInstructions = { viewModel.navigateTo(RelayScreen.INSTRUCTIONS) },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            } else {
                                viewModel.navigateTo(RelayScreen.REQUEST)
                            }
                        }

                        RelayScreen.INSTRUCTIONS -> {
                            InstructionsScreen(
                                appVersion = getAppVersionName(),
                                onOpenSource = { openExternalUrl(REPO_URL) },
                                onCheckUpdates = { openExternalUrl(RELEASES_URL) },
                                onBack = {
                                    viewModel.navigateTo(backDestination ?: RelayScreen.REQUEST)
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchIncomingIntent(intent)
    }

    private fun dispatchIncomingIntent(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_VIEW) return
        val dataString = incoming.dataString ?: incoming.data?.toString()
        val token = UUID.randomUUID().toString()
        viewModel.onIncomingUri(rawUri = dataString, intentToken = token)
    }

    private fun copyPlainText(label: String, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun copyPaymentDetails(request: UpiPaymentRequest, uri: String) {
        val summary = buildString {
            appendLine("UPI Payment Request")
            appendLine("Payee: ${request.payeeName ?: "Not provided"}")
            appendLine("UPI ID: ${request.payeeVpa}")
            appendLine("Amount: ${formatUpiAmount(request.amount, request.currency)}")
            request.transactionNote?.let { appendLine("Note: $it") }
            request.transactionRef?.let { appendLine("Ref: $it") }
            append("URI: $uri")
        }
        copyPlainText("UPI Payment Details", summary)
    }

    private fun returnToSourceApp() {
        val launchedFromExternalIntent = intent?.action == Intent.ACTION_VIEW ||
            callingActivity != null ||
            !isTaskRoot
        viewModel.clearRequest()
        if (launchedFromExternalIntent) {
            finish()
        }
    }

    private fun openInAnotherUpiApp(uri: String): Boolean {
        val upiIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        val chooser = Intent.createChooser(upiIntent, "Open with UPI App").apply {
            putExtra(
                Intent.EXTRA_EXCLUDE_COMPONENTS,
                arrayOf(ComponentName(this@MainActivity, MainActivity::class.java))
            )
        }
        return try {
            startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun shareQrImage(bitmap: Bitmap, request: UpiPaymentRequest) {
        val dir = File(cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(dir, "upi_payment_qr.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val contentUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val caption = buildString {
            append("UPI Payment Request")
            request.payeeName?.let { append(" • $it") }
            append(" (${request.payeeVpa})")
            request.amount?.let { append(" • ${formatUpiAmount(it, request.currency)}") }
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(sendIntent, "Share UPI QR Image"))
    }

    private fun sharePaymentUri(uri: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "UPI Payment Request")
            putExtra(Intent.EXTRA_TEXT, uri)
        }
        startActivity(Intent.createChooser(sendIntent, "Share UPI Payment URI"))
    }

    private fun getAppVersionName(): String = runCatching {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.0"
    }.getOrDefault("1.0.0")

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            // No browser available
        }
    }

    companion object {
        private const val LAUNCHER_SPLASH_DURATION_MS = 700L
        private const val REPO_URL = "https://github.com/fkhan999/upi-payment-relay"
        private const val RELEASES_URL = "https://github.com/fkhan999/upi-payment-relay/releases/latest"
    }
}
