package com.upirelay.app.domain.upi

import com.upirelay.app.domain.model.UpiParseResult
import com.upirelay.app.domain.model.WarningCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiUriParserAndBuilderTest {

    @Test
    fun `parses full merchant UPI URI and preserves all fields`() {
        val uri = "upi://pay?pa=merchant@okaxis&pn=Fresh%20Mart%20Groceries&am=249.50&cu=INR" +
            "&tn=Order%20%234821&tr=TXN20261128001&mc=5411&tid=TID9988&mode=02&orgid=159002" +
            "&url=https%3A%2F%2Fmerchant.example%2Fpay&sign=ABC%2B123%2FXYZ%3D&purpose=00"

        val result = UpiUriParser.parse(uri)
        assertTrue(result is UpiParseResult.Success)
        val req = (result as UpiParseResult.Success).request

        assertEquals("merchant@okaxis", req.payeeVpa)
        assertEquals("Fresh Mart Groceries", req.payeeName)
        assertEquals("249.50", req.amount)
        assertEquals("INR", req.currency)
        assertEquals("Order #4821", req.transactionNote)
        assertEquals("TXN20261128001", req.transactionRef)
        assertEquals("5411", req.merchantCode)
        assertEquals("TID9988", req.transactionId)
        assertEquals("02", req.mode)
        assertEquals("159002", req.orgId)
        assertEquals("https://merchant.example/pay", req.referenceUrl)
        assertEquals("ABC+123/XYZ=", req.signature)
        assertEquals(mapOf("purpose" to "00"), req.extraParams)
        assertTrue(req.warnings.any { it.code == WarningCode.SIGNED_MERCHANT_INTENT })
    }

    @Test
    fun `parses minimal P2P URI with warnings for missing name and amount`() {
        val uri = "upi://pay?pa=friend@ybl"

        val result = UpiUriParser.parse(uri)
        assertTrue(result is UpiParseResult.Success)
        val req = (result as UpiParseResult.Success).request

        assertEquals("friend@ybl", req.payeeVpa)
        assertNull(req.payeeName)
        assertNull(req.amount)
        assertTrue(req.warnings.any { it.code == WarningCode.MISSING_PAYEE_NAME })
        assertTrue(req.warnings.any { it.code == WarningCode.MISSING_AMOUNT })
    }

    @Test
    fun `preserves exact amount formatting without silent mutation`() {
        val uri = "upi://pay?pa=shop@icici&pn=Shop&am=100.00&cu=INR"
        val result = UpiUriParser.parse(uri) as UpiParseResult.Success

        assertEquals("100.00", result.request.amount)
        val rebuilt = UpiUriBuilder.build(result.request)
        assertTrue(rebuilt.contains("am=100.00"))
    }

    @Test
    fun `round-trip build and parse preserves all parameters and special characters`() {
        val original = "upi://pay?pa=cafe.roast@sbi&pn=Caf%C3%A9%20%26%20Bakes&am=450.75&cu=INR" +
            "&tn=Table%205%20-%20Coffee%20%2B%20Cake&tr=REF-001"
        val parsed = (UpiUriParser.parse(original) as UpiParseResult.Success).request

        assertEquals("Café & Bakes", parsed.payeeName)
        assertEquals("Table 5 - Coffee + Cake", parsed.transactionNote)

        val rebuilt = UpiUriBuilder.build(parsed)
        val reparsed = (UpiUriParser.parse(rebuilt) as UpiParseResult.Success).request

        assertEquals(parsed.payeeVpa, reparsed.payeeVpa)
        assertEquals(parsed.payeeName, reparsed.payeeName)
        assertEquals(parsed.amount, reparsed.amount)
        assertEquals(parsed.currency, reparsed.currency)
        assertEquals(parsed.transactionNote, reparsed.transactionNote)
        assertEquals(parsed.transactionRef, reparsed.transactionRef)
    }

    @Test
    fun `duplicate query parameter preserves first value and emits warning`() {
        val uri = "upi://pay?pa=first@upi&pa=second@upi&pn=First&am=10"
        val result = UpiUriParser.parse(uri) as UpiParseResult.Success

        assertEquals("first@upi", result.request.payeeVpa)
        assertTrue(result.request.warnings.any { it.code == WarningCode.DUPLICATE_PARAMETER })
    }

    @Test
    fun `rejects missing payee VPA`() {
        val result = UpiUriParser.parse("upi://pay?pn=NoVpa&am=50")
        assertTrue(result is UpiParseResult.Invalid)
    }

    @Test
    fun `rejects malformed payee VPA`() {
        val result = UpiUriParser.parse("upi://pay?pa=not-a-valid-vpa&am=50")
        assertTrue(result is UpiParseResult.Invalid)
    }

    @Test
    fun `rejects zero or negative or non-numeric amount`() {
        assertTrue(UpiUriParser.parse("upi://pay?pa=shop@upi&am=0") is UpiParseResult.Invalid)
        assertTrue(UpiUriParser.parse("upi://pay?pa=shop@upi&am=-25") is UpiParseResult.Invalid)
        assertTrue(UpiUriParser.parse("upi://pay?pa=shop@upi&am=abc") is UpiParseResult.Invalid)
    }

    @Test
    fun `rejects unsupported UPI action such as mandate`() {
        val result = UpiUriParser.parse("upi://mandate?pa=merchant@upi&am=500")
        assertTrue(result is UpiParseResult.Invalid)
    }

    @Test
    fun `rejects non-UPI schemes and empty inputs`() {
        assertTrue(UpiUriParser.parse("https://example.com/pay") is UpiParseResult.NotUpi)
        assertTrue(UpiUriParser.parse("") is UpiParseResult.NotUpi)
        assertTrue(UpiUriParser.parse(null) is UpiParseResult.NotUpi)
    }
}
