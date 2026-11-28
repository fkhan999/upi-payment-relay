package com.upirelay.app.ui

import android.graphics.Bitmap
import com.upirelay.app.data.history.ScannedQrHistoryEntry
import com.upirelay.app.domain.model.UpiPaymentRequest

enum class RelayScreen {
    REQUEST,
    QR_RELAY,
    INSTRUCTIONS,
    TOOLS
}

sealed interface ScannedQrState {
    data object Idle : ScannedQrState
    data object Decoding : ScannedQrState
    data class UpiFound(val request: UpiPaymentRequest, val rawContent: String) : ScannedQrState
    data class NonUpiOrError(val message: String, val rawContent: String? = null) : ScannedQrState
}

data class BankAccountFormState(
    val accountNumber: String = "",
    val ifscCode: String = "",
    val payeeName: String = "",
    val amount: String = "",
    val note: String = "",
    val error: String? = null
)

sealed interface IntentState {
    data object Empty : IntentState

    data class Valid(
        val request: UpiPaymentRequest,
        val reconstructedUri: String
    ) : IntentState

    data class Invalid(
        val reason: String,
        val rawUri: String?
    ) : IntentState
}

sealed interface QrState {
    data object Idle : QrState
    data object Generating : QrState
    data class Ready(
        val bitmap: Bitmap,
        val encodedUri: String,
        val generationCount: Int
    ) : QrState

    data class Error(val message: String) : QrState
}

data class CreateUpiFormState(
    val payeeVpa: String = "",
    val payeeName: String = "",
    val amount: String = "",
    val note: String = "",
    val error: String? = null
)

data class RelayUiState(
    val intentState: IntentState = IntentState.Empty,
    val qrState: QrState = QrState.Idle,
    val currentScreen: RelayScreen = RelayScreen.REQUEST,
    val manualUriInput: String = "",
    val scannedQrState: ScannedQrState = ScannedQrState.Idle,
    val scannedHistory: List<ScannedQrHistoryEntry> = emptyList(),
    val createUpiForm: CreateUpiFormState = CreateUpiFormState(),
    val bankForm: BankAccountFormState = BankAccountFormState()
)
