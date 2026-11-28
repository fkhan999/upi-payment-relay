package com.upirelay.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upirelay.app.data.qr.QrCodeGenerator
import com.upirelay.app.domain.model.UpiParseResult
import com.upirelay.app.domain.upi.UpiUriBuilder
import com.upirelay.app.domain.upi.UpiUriParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RelayViewModel(
    private val qrCodeGenerator: QrCodeGenerator = QrCodeGenerator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RelayUiState())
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
