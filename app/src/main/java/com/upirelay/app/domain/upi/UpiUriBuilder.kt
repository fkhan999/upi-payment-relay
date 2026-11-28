package com.upirelay.app.domain.upi

import com.upirelay.app.domain.model.UpiPaymentRequest
import java.nio.charset.StandardCharsets

/**
 * Reconstructs a standards-compatible `upi://pay` URI from a [UpiPaymentRequest],
 * preserving all critical and optional parameters with proper RFC 3986 percent-encoding.
 */
object UpiUriBuilder {

    fun build(request: UpiPaymentRequest): String {
        val params = LinkedHashMap<String, String>()

        params["pa"] = request.payeeVpa
        request.payeeName?.takeIf { it.isNotBlank() }?.let { params["pn"] = it }
        request.amount?.takeIf { it.isNotBlank() }?.let { params["am"] = it }
        request.currency?.takeIf { it.isNotBlank() }?.let { params["cu"] = it }
        request.transactionNote?.takeIf { it.isNotBlank() }?.let { params["tn"] = it }
        request.transactionRef?.takeIf { it.isNotBlank() }?.let { params["tr"] = it }
        request.merchantCode?.takeIf { it.isNotBlank() }?.let { params["mc"] = it }
        request.transactionId?.takeIf { it.isNotBlank() }?.let { params["tid"] = it }
        request.mode?.takeIf { it.isNotBlank() }?.let { params["mode"] = it }
        request.orgId?.takeIf { it.isNotBlank() }?.let { params["orgid"] = it }
        request.minimumAmount?.takeIf { it.isNotBlank() }?.let { params["mam"] = it }
        request.referenceUrl?.takeIf { it.isNotBlank() }?.let { params["url"] = it }
        request.signature?.takeIf { it.isNotBlank() }?.let { params["sign"] = it }

        for ((key, value) in request.extraParams) {
            if (key.isNotBlank() && value.isNotBlank() && !params.containsKey(key)) {
                params[key] = value
            }
        }

        val query = params.entries.joinToString("&") { (k, v) ->
            "${percentEncode(k)}=${percentEncode(v)}"
        }
        return "upi://pay?$query"
    }

    /**
     * Percent-encodes according to RFC 3986 unreserved characters (`A-Za-z0-9-._~`).
     * Spaces are encoded as `%20` rather than `+` for broad UPI app compatibility.
     */
    internal fun percentEncode(value: String): String {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val code = b.toInt() and 0xFF
            if (isUnreserved(code)) {
                sb.append(code.toChar())
            } else {
                sb.append('%')
                sb.append(HEX_CHARS[code ushr 4])
                sb.append(HEX_CHARS[code and 0x0F])
            }
        }
        return sb.toString()
    }

    private fun isUnreserved(c: Int): Boolean =
        (c in 'A'.code..'Z'.code) ||
            (c in 'a'.code..'z'.code) ||
            (c in '0'.code..'9'.code) ||
            c == '-'.code || c == '.'.code || c == '_'.code || c == '~'.code

    private val HEX_CHARS = "0123456789ABCDEF".toCharArray()
}
