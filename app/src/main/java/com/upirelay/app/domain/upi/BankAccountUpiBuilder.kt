package com.upirelay.app.domain.upi

import com.upirelay.app.domain.model.UpiPaymentRequest
import java.math.BigDecimal

/**
 * Builds standards-compatible NPCI UPI payment URIs from a Bank Account Number and IFSC code
 * using the official `<account_number>@<ifsc>.ifsc.npci` VPA convention.
 */
object BankAccountUpiBuilder {

    private val ACCOUNT_REGEX = Regex("^\\d{6,20}$")
    private val IFSC_REGEX = Regex("^[A-Za-z]{4}0[A-Za-z0-9]{6}$")

    sealed interface BuildResult {
        data class Success(
            val request: UpiPaymentRequest,
            val uri: String,
            val generatedVpa: String
        ) : BuildResult

        data class Invalid(val reason: String) : BuildResult
    }

    fun build(
        accountNumber: String,
        ifscCode: String,
        payeeName: String? = null,
        amount: String? = null,
        note: String? = null
    ): BuildResult {
        val cleanAccount = accountNumber.replace("\\s+".toRegex(), "")
        if (!ACCOUNT_REGEX.matches(cleanAccount)) {
            return BuildResult.Invalid("Account number must be 6 to 20 digits.")
        }

        val cleanIfsc = ifscCode.trim().uppercase()
        if (!IFSC_REGEX.matches(cleanIfsc)) {
            return BuildResult.Invalid(
                "Invalid IFSC code '$cleanIfsc'. Expected 11 characters (e.g., SBIN0001234)."
            )
        }

        val cleanAmount = amount?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanAmount != null) {
            val parsed = cleanAmount.toBigDecimalOrNull()
            if (parsed == null || parsed <= BigDecimal.ZERO) {
                return BuildResult.Invalid("Amount must be a positive number.")
            }
        }

        val cleanName = payeeName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val vpa = "$cleanAccount@${cleanIfsc.lowercase()}.ifsc.npci"

        val draft = UpiPaymentRequest(
            payeeVpa = vpa,
            payeeName = cleanName,
            amount = cleanAmount,
            transactionNote = cleanNote,
            currency = "INR",
            rawUri = ""
        )
        val uri = UpiUriBuilder.build(draft)
        return BuildResult.Success(
            request = draft.copy(rawUri = uri),
            uri = uri,
            generatedVpa = vpa
        )
    }
}
