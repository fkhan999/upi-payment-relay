package com.upirelay.app.domain.upi

import com.upirelay.app.domain.model.UpiParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BankAccountUpiBuilderTest {

    @Test
    fun `builds valid NPCI IFSC VPA and round-trips through UpiUriParser`() {
        val result = BankAccountUpiBuilder.build(
            accountNumber = "1234 5678 9012",
            ifscCode = "sbin0001234",
            payeeName = "Aarav Sharma",
            amount = "1500.00",
            note = "Rent"
        )

        assertTrue(result is BankAccountUpiBuilder.BuildResult.Success)
        val success = result as BankAccountUpiBuilder.BuildResult.Success
        assertEquals("123456789012@sbin0001234.ifsc.npci", success.generatedVpa)

        val parsed = UpiUriParser.parse(success.uri)
        assertTrue(parsed is UpiParseResult.Success)
        val req = (parsed as UpiParseResult.Success).request
        assertEquals("123456789012@sbin0001234.ifsc.npci", req.payeeVpa)
        assertEquals("Aarav Sharma", req.payeeName)
        assertEquals("1500.00", req.amount)
        assertEquals("Rent", req.transactionNote)
        assertEquals("INR", req.currency)
    }

    @Test
    fun `rejects invalid account number`() {
        val result = BankAccountUpiBuilder.build(
            accountNumber = "123",
            ifscCode = "SBIN0001234"
        )
        assertTrue(result is BankAccountUpiBuilder.BuildResult.Invalid)
    }

    @Test
    fun `rejects invalid IFSC format`() {
        val result = BankAccountUpiBuilder.build(
            accountNumber = "1234567890",
            ifscCode = "SBIN1001234" // 5th char must be '0'
        )
        assertTrue(result is BankAccountUpiBuilder.BuildResult.Invalid)
    }

    @Test
    fun `rejects non-positive amount`() {
        val result = BankAccountUpiBuilder.build(
            accountNumber = "1234567890",
            ifscCode = "HDFC0000123",
            amount = "-10"
        )
        assertTrue(result is BankAccountUpiBuilder.BuildResult.Invalid)
    }
}
