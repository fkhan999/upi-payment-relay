package com.upirelay.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.upirelay.app.data.history.ScannedQrHistoryEntry
import com.upirelay.app.data.history.ScannedQrHistoryStore
import com.upirelay.app.data.qr.QrCodeGenerator
import com.upirelay.app.data.qr.QrImageDecoder
import com.upirelay.app.domain.model.UpiParseResult
import com.upirelay.app.domain.model.UpiPaymentRequest
import com.upirelay.app.domain.upi.BankAccountUpiBuilder
import com.upirelay.app.domain.upi.UpiUriBuilder
import com.upirelay.app.domain.upi.UpiUriParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RelayViewModel(application: Application) : AndroidViewModel(application) {

    private val qrCodeGenerator = QrCodeGenerator()
    private val qrImageDecoder = QrImageDecoder()
    private val historyStore = ScannedQrHistoryStore(application)

    private val _uiState = MutableStateFlow(
        RelayUiState(scannedHistory = historyStore.loadAll())
    )
    val uiState: StateFlow<RelayUiState> = _uiState.asStateFlow()

    private var lastProcessedToken: String? = null
    private var qrGenerationCounter = 0

    /**
     * Processes an incoming UPI URI from an Android Intent, deduplicating by [intentToken]
     * so configuration changes or duplicate deliveries do not re-trigger parsing.
     */
    fun onIncomingUri(rawUri: String?, intentToken: String) {
        if (intentToken == lastProcessedToken) return
        lastProcessedToken = intentToken
        processUri(rawUri)
    }

    fun onManualUriChange(value: String) {
        _uiState.update { it.copy(manualUriInput = value) }
    }

    fun submitManualUri() {
        val input = _uiState.value.manualUriInput.trim()
        processUri(input.ifEmpty { null })
    }

    fun loadSampleRequest() {
        val sampleUri =
            "upi://pay?pa=merchant@okaxis&pn=Fresh%20Mart%20Groceries&am=249.50&cu=INR&tn=Order%20%234821&tr=TXN20261128001&mc=5411"
        _uiState.update { it.copy(manualUriInput = sampleUri) }
        processUri(sampleUri)
    }

    fun clearRequest() {
        qrGenerationCounter = 0
        _uiState.update {
            RelayUiState(
                intentState = IntentState.Empty,
                qrState = QrState.Idle,
                currentScreen = RelayScreen.REQUEST,
                manualUriInput = ""
            )
        }
    }

    fun generatePaymentQr() {
        val validState = _uiState.value.intentState as? IntentState.Valid ?: return
        _uiState.update {
            it.copy(
                qrState = QrState.Generating,
                currentScreen = RelayScreen.QR_RELAY
            )
        }
        renderQrBitmap(validState.reconstructedUri)
    }

    fun regenerateQr() {
        val validState = _uiState.value.intentState as? IntentState.Valid ?: return
        _uiState.update { it.copy(qrState = QrState.Generating) }
        renderQrBitmap(validState.reconstructedUri)
    }

    fun navigateTo(screen: RelayScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun onScannedQrText(rawText: String?) {
        if (rawText.isNullOrBlank()) {
            _uiState.update {
                it.copy(scannedQrState = ScannedQrState.NonUpiOrError("No QR content was captured."))
            }
            return
        }
        when (val parsed = UpiUriParser.parse(rawText)) {
            is UpiParseResult.Success -> {
                val updatedHistory = historyStore.add(
                    rawUri = rawText,
                    payeeVpa = parsed.request.payeeVpa,
                    payeeName = parsed.request.payeeName,
                    amount = parsed.request.amount,
                    currency = parsed.request.currency
                )
                _uiState.update {
                    it.copy(
                        scannedQrState = ScannedQrState.UpiFound(parsed.request, rawText),
                        scannedHistory = updatedHistory
                    )
                }
            }

            is UpiParseResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        scannedQrState = ScannedQrState.NonUpiOrError(
                            message = parsed.reason,
                            rawContent = rawText
                        )
                    )
                }
            }

            is UpiParseResult.NotUpi -> {
                _uiState.update {
                    it.copy(
                        scannedQrState = ScannedQrState.NonUpiOrError(
                            message = "QR code does not contain a UPI payment URI.",
                            rawContent = rawText
                        )
                    )
                }
            }
        }
    }

    fun decodeQrFromImage(context: Context, imageUri: Uri) {
        _uiState.update { it.copy(scannedQrState = ScannedQrState.Decoding) }
        viewModelScope.launch {
            val decoded = qrImageDecoder.decodeFromUri(context, imageUri)
            decoded.fold(
                onSuccess = { text -> onScannedQrText(text) },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            scannedQrState = ScannedQrState.NonUpiOrError(
                                err.message ?: "Could not detect a QR code in the selected image."
                            )
                        )
                    }
                }
            )
        }
    }

    fun relayScannedUpi() {
        val found = _uiState.value.scannedQrState as? ScannedQrState.UpiFound ?: return
        processUri(found.rawContent)
    }

    fun openHistoryEntry(entry: ScannedQrHistoryEntry) {
        processUri(entry.rawUri)
    }

    fun deleteHistoryEntry(id: String) {
        val updated = historyStore.remove(id)
        _uiState.update { it.copy(scannedHistory = updated) }
    }

    fun deleteHistoryByIds(ids: Set<String>) {
        val updated = historyStore.removeByIds(ids)
        _uiState.update { it.copy(scannedHistory = updated) }
    }

    fun clearScannedHistory() {
        val updated = historyStore.clear()
        _uiState.update { it.copy(scannedHistory = updated) }
    }

    fun exportHistoryJson(): String = historyStore.exportJson()

    fun importHistoryFromUri(
        context: Context,
        uri: Uri,
        onResult: (Result<Int>) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: error("Could not read selected backup file.")
                    historyStore.importJson(json).getOrThrow()
                }
            }
            result.fold(
                onSuccess = { merged ->
                    _uiState.update { it.copy(scannedHistory = merged) }
                    onResult(Result.success(merged.size))
                },
                onFailure = { err ->
                    onResult(Result.failure(err))
                }
            )
        }
    }

    fun updateCreateUpiForm(transform: (CreateUpiFormState) -> CreateUpiFormState) {
        _uiState.update { it.copy(createUpiForm = transform(it.createUpiForm).copy(error = null)) }
    }

    fun generateCustomUpiQr() {
        val form = _uiState.value.createUpiForm
        val vpa = form.payeeVpa.trim()
        if (vpa.isEmpty()) {
            _uiState.update {
                it.copy(createUpiForm = form.copy(error = "Payee UPI ID (e.g. name@bank) is required."))
            }
            return
        }

        val draft = UpiPaymentRequest(
            payeeVpa = vpa,
            payeeName = form.payeeName.trim().takeIf { it.isNotEmpty() },
            amount = form.amount.trim().takeIf { it.isNotEmpty() },
            transactionNote = form.note.trim().takeIf { it.isNotEmpty() },
            currency = "INR",
            rawUri = ""
        )
        val builtUri = UpiUriBuilder.build(draft)
        when (val parsed = UpiUriParser.parse(builtUri)) {
            is UpiParseResult.Invalid -> {
                _uiState.update { it.copy(createUpiForm = form.copy(error = parsed.reason)) }
            }

            is UpiParseResult.NotUpi -> {
                _uiState.update { it.copy(createUpiForm = form.copy(error = parsed.reason)) }
            }

            is UpiParseResult.Success -> {
                qrGenerationCounter = 0
                _uiState.update {
                    it.copy(
                        intentState = IntentState.Valid(
                            request = parsed.request,
                            reconstructedUri = builtUri
                        ),
                        qrState = QrState.Generating,
                        currentScreen = RelayScreen.QR_RELAY
                    )
                }
                renderQrBitmap(builtUri)
            }
        }
    }

    fun updateBankForm(transform: (BankAccountFormState) -> BankAccountFormState) {
        _uiState.update { it.copy(bankForm = transform(it.bankForm).copy(error = null)) }
    }

    fun generateBankAccountQr() {
        val form = _uiState.value.bankForm
        when (
            val result = BankAccountUpiBuilder.build(
                accountNumber = form.accountNumber,
                ifscCode = form.ifscCode,
                payeeName = form.payeeName,
                amount = form.amount,
                note = form.note
            )
        ) {
            is BankAccountUpiBuilder.BuildResult.Invalid -> {
                _uiState.update { it.copy(bankForm = form.copy(error = result.reason)) }
            }

            is BankAccountUpiBuilder.BuildResult.Success -> {
                qrGenerationCounter = 0
                _uiState.update {
                    it.copy(
                        intentState = IntentState.Valid(
                            request = result.request,
                            reconstructedUri = result.uri
                        ),
                        qrState = QrState.Generating,
                        currentScreen = RelayScreen.QR_RELAY
                    )
                }
                renderQrBitmap(result.uri)
            }
        }
    }

    private fun processUri(rawUri: String?) {
        qrGenerationCounter = 0
        when (val result = UpiUriParser.parse(rawUri)) {
            is UpiParseResult.Success -> {
                val reconstructedUri = UpiUriBuilder.build(result.request)
                _uiState.update {
                    it.copy(
                        intentState = IntentState.Valid(
                            request = result.request,
                            reconstructedUri = reconstructedUri
                        ),
                        qrState = QrState.Idle,
                        currentScreen = RelayScreen.REQUEST
                    )
                }
            }

            is UpiParseResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        intentState = IntentState.Invalid(
                            reason = result.reason,
                            rawUri = result.rawUri
                        ),
                        qrState = QrState.Idle,
                        currentScreen = RelayScreen.REQUEST
                    )
                }
            }

            is UpiParseResult.NotUpi -> {
                _uiState.update {
                    it.copy(
                        intentState = IntentState.Invalid(
                            reason = result.reason,
                            rawUri = result.rawUri
                        ),
                        qrState = QrState.Idle,
                        currentScreen = RelayScreen.REQUEST
                    )
                }
            }
        }
    }

    private fun renderQrBitmap(uri: String) {
        viewModelScope.launch {
            val result = qrCodeGenerator.generate(uri)
            result.fold(
                onSuccess = { bitmap ->
                    qrGenerationCounter += 1
                    _uiState.update {
                        it.copy(
                            qrState = QrState.Ready(
                                bitmap = bitmap,
                                encodedUri = uri,
                                generationCount = qrGenerationCounter
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            qrState = QrState.Error(
                                error.message ?: "Failed to generate QR code."
                            )
                        )
                    }
                }
            )
        }
    }
}
