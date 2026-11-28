package com.upirelay.app.domain.upi

import com.upirelay.app.domain.model.UpiParseResult
import com.upirelay.app.domain.model.UpiPaymentRequest
import com.upirelay.app.domain.model.ValidationWarning
import com.upirelay.app.domain.model.WarningCode
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin parser and validator for incoming `upi://pay` URIs.
 * Does not depend on `android.net.Uri` so it can be unit-tested directly on the JVM.
 */
object UpiUriParser {

    private val VPA_REGEX = Regex("^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+$")

    private val KNOWN_KEYS = setOf(
        "pa", "pn", "am", "tn", "tr", "mc", "cu",
        "tid", "url", "mode", "orgid", "sign", "mam"
    )

    fun parse(rawUri: String?): UpiParseResult {
        if (rawUri.isNullOrBlank()) {
            return UpiParseResult.NotUpi(
                reason = "No payment URI was provided.",
                rawUri = rawUri
            )
        }

        val trimmed = rawUri.trim()
        val colonIndex = trimmed.indexOf(':')
        if (colonIndex <= 0) {
            return UpiParseResult.NotUpi(
                reason = "Input is not a valid URI.",
                rawUri = trimmed
            )
        }

        val scheme = trimmed.substring(0, colonIndex).lowercase()
        if (scheme != "upi") {
            return UpiParseResult.NotUpi(
                reason = "Unsupported URI scheme '$scheme'. Only 'upi://' payment requests are supported.",
                rawUri = trimmed
            )
        }

        val afterScheme = trimmed.substring(colonIndex + 1)
        val withoutFragment = afterScheme.substringBefore('#')
        val queryStart = withoutFragment.indexOf('?')
        val authorityAndPath = if (queryStart >= 0) {
            withoutFragment.substring(0, queryStart)
        } else {
            withoutFragment
        }

        val host = authorityAndPath.removePrefix("//").trimEnd('/').lowercase()
        if (host != "pay") {
            val actionLabel = host.ifBlank { "(empty)" }
            return UpiParseResult.Invalid(
                reason = "Unsupported UPI action '$actionLabel'. Only 'upi://pay' payment requests can be relayed.",
                rawUri = trimmed
            )
        }

        if (queryStart < 0 || queryStart == withoutFragment.lastIndex) {
            return UpiParseResult.Invalid(
                reason = "UPI payment URI is missing query parameters (payee VPA 'pa' is required).",
                rawUri = trimmed
            )
        }

        val rawQuery = withoutFragment.substring(queryStart + 1)
        val warnings = mutableListOf<ValidationWarning>()
        val params = parseQueryParams(rawQuery, warnings)

        val payeeVpa = params["pa"]?.trim()
        if (payeeVpa.isNullOrEmpty()) {
            return UpiParseResult.Invalid(
                reason = "Missing required Payee VPA ('pa') parameter.",
                rawUri = trimmed
            )
        }

        if (!VPA_REGEX.matches(payeeVpa)) {
            return UpiParseResult.Invalid(
                reason = "Malformed Payee VPA ('$payeeVpa'). Expected format like 'merchant@bank'.",
                rawUri = trimmed
            )
        }

        val amount = params["am"]?.trim()?.takeIf { it.isNotEmpty() }
        if (amount != null) {
            val parsedAmount = amount.toBigDecimalOrNull()
            if (parsedAmount == null || parsedAmount <= BigDecimal.ZERO) {
                return UpiParseResult.Invalid(
                    reason = "Invalid payment amount ('$amount'). Amount must be a positive number.",
                    rawUri = trimmed
                )
            }
        } else {
            warnings += ValidationWarning(
                code = WarningCode.MISSING_AMOUNT,
                message = "No fixed amount was specified. The payer will need to enter the amount in their UPI app."
            )
        }

        val minimumAmount = params["mam"]?.trim()?.takeIf { it.isNotEmpty() }
        if (minimumAmount != null) {
            val parsedMam = minimumAmount.toBigDecimalOrNull()
            if (parsedMam == null || parsedMam <= BigDecimal.ZERO) {
                return UpiParseResult.Invalid(
                    reason = "Invalid minimum amount ('$minimumAmount').",
                    rawUri = trimmed
                )
            }
        }

        val payeeName = params["pn"]?.takeIf { it.isNotBlank() }
        if (payeeName == null) {
            warnings += ValidationWarning(
                code = WarningCode.MISSING_PAYEE_NAME,
                message = "Payee name (pn) was not provided. Verify the UPI ID carefully before paying."
            )
        }

        val currency = params["cu"]?.trim()?.takeIf { it.isNotEmpty() }
        if (currency != null && !currency.equals("INR", ignoreCase = true)) {
            warnings += ValidationWarning(
                code = WarningCode.NON_INR_CURRENCY,
                message = "Currency is '$currency' rather than INR."
            )
        }

        val signature = params["sign"]?.takeIf { it.isNotBlank() }
        val referenceUrl = params["url"]?.takeIf { it.isNotBlank() }
        if (signature != null || referenceUrl != null) {
            warnings += ValidationWarning(
                code = WarningCode.SIGNED_MERCHANT_INTENT,
                message = "This merchant request includes a signature or reference URL and may expire quickly."
            )
        }

        val extraParams = LinkedHashMap<String, String>()
        for ((key, value) in params) {
            if (key !in KNOWN_KEYS && value.isNotEmpty()) {
                extraParams[key] = value
            }
        }

        val request = UpiPaymentRequest(
            payeeVpa = payeeVpa,
            payeeName = payeeName,
            amount = amount,
            transactionNote = params["tn"]?.takeIf { it.isNotBlank() },
            transactionRef = params["tr"]?.takeIf { it.isNotBlank() },
            merchantCode = params["mc"]?.takeIf { it.isNotBlank() },
            currency = currency,
            transactionId = params["tid"]?.takeIf { it.isNotBlank() },
            referenceUrl = referenceUrl,
            mode = params["mode"]?.takeIf { it.isNotBlank() },
            orgId = params["orgid"]?.takeIf { it.isNotBlank() },
            signature = signature,
            minimumAmount = minimumAmount,
            extraParams = extraParams,
            rawUri = trimmed,
            warnings = warnings
        )

        return UpiParseResult.Success(request)
    }

    private fun parseQueryParams(
        rawQuery: String,
        warnings: MutableList<ValidationWarning>
    ): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        if (rawQuery.isBlank()) return result

        val pairs = rawQuery.split('&')
        for (pair in pairs) {
            if (pair.isEmpty()) continue
            val eqIndex = pair.indexOf('=')
            val rawKey = if (eqIndex >= 0) pair.substring(0, eqIndex) else pair
            val rawValue = if (eqIndex >= 0) pair.substring(eqIndex + 1) else ""

            val key = percentDecode(rawKey).trim().lowercase()
            if (key.isEmpty()) continue

            val value = percentDecode(rawValue)
            if (result.containsKey(key)) {
                warnings += ValidationWarning(
                    code = WarningCode.DUPLICATE_PARAMETER,
                    message = "Duplicate parameter '$key' found; the first value was preserved."
                )
            } else {
                result[key] = value
            }
        }
        return result
    }

    /**
     * Decodes `%XX` UTF-8 sequences without altering literal `+` characters
     * (important for base64 signatures and certain UPI parameters).
     */
    internal fun percentDecode(input: String): String {
        if (!input.contains('%')) return input
        val out = ByteArrayOutputStream(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '%' && i + 2 < input.length) {
                val hi = Character.digit(input[i + 1], 16)
                val lo = Character.digit(input[i + 2], 16)
                if (hi >= 0 && lo >= 0) {
                    out.write((hi shl 4) or lo)
                    i += 3
                    continue
                }
            }
            val bytes = ch.toString().toByteArray(StandardCharsets.UTF_8)
            out.write(bytes)
            i++
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }
}
