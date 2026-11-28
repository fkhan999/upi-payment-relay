package com.upirelay.app.ui

import android.graphics.Bitmap
import com.upirelay.app.domain.model.UpiPaymentRequest

enum class RelayScreen {
    REQUEST,
    QR_RELAY,
    INSTRUCTIONS
}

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

data class RelayUiState(
    val intentState: IntentState = IntentState.Empty,
    val qrState: QrState = QrState.Idle,
    val currentScreen: RelayScreen = RelayScreen.REQUEST,
    val manualUriInput: String = ""
)
