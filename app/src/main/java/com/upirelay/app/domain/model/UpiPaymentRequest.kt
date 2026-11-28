package com.upirelay.app.domain.model

/**
 * Non-fatal warning surfaced during UPI URI validation.
 */
data class ValidationWarning(
    val code: WarningCode,
    val message: String
)

enum class WarningCode {
    MISSING_PAYEE_NAME,
    MISSING_AMOUNT,
    NON_INR_CURRENCY,
    SIGNED_MERCHANT_INTENT,
    DUPLICATE_PARAMETER
}

/**
 * Immutable representation of a parsed UPI payment request (`upi://pay`).
 * All critical fields are preserved exactly as received without silent mutation.
 */
data class UpiPaymentRequest(
    val payeeVpa: String,
    val payeeName: String? = null,
    val amount: String? = null,
    val transactionNote: String? = null,
    val transactionRef: String? = null,
    val merchantCode: String? = null,
    val currency: String? = null,
    val transactionId: String? = null,
    val referenceUrl: String? = null,
    val mode: String? = null,
    val orgId: String? = null,
    val signature: String? = null,
    val minimumAmount: String? = null,
    val extraParams: Map<String, String> = emptyMap(),
    val rawUri: String,
    val warnings: List<ValidationWarning> = emptyList()
)

/**
 * Result of parsing an incoming URI or intent data string.
 */
sealed interface UpiParseResult {
    data class Success(val request: UpiPaymentRequest) : UpiParseResult
    data class Invalid(val reason: String, val rawUri: String?) : UpiParseResult
    data class NotUpi(val reason: String, val rawUri: String?) : UpiParseResult
}
