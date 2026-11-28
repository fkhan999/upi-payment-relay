package com.upirelay.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.upirelay.app.domain.model.UpiPaymentRequest
import com.upirelay.app.ui.IntentState
import com.upirelay.app.ui.components.DetailRow
import com.upirelay.app.ui.components.RelayNoticeBanner
import com.upirelay.app.ui.components.WarningsCard
import com.upirelay.app.ui.components.formatUpiAmount

@Composable
fun PaymentRequestScreen(
    intentState: IntentState,
    manualUriInput: String,
    onManualUriChange: (String) -> Unit,
    onSubmitManualUri: () -> Unit,
    onLoadSample: () -> Unit,
    onGenerateQr: () -> Unit,
    onClearRequest: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenInstructions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (intentState) {
            is IntentState.Empty -> EmptyIntentContent(
                manualUriInput = manualUriInput,
                onManualUriChange = onManualUriChange,
                onSubmitManualUri = onSubmitManualUri,
                onLoadSample = onLoadSample,
                onOpenTools = onOpenTools,
                onOpenInstructions = onOpenInstructions
            )

            is IntentState.Invalid -> InvalidIntentContent(
                reason = intentState.reason,
                rawUri = intentState.rawUri,
                onReset = onClearRequest,
                onOpenInstructions = onOpenInstructions
            )

            is IntentState.Valid -> ValidRequestContent(
                request = intentState.request,
                onGenerateQr = onGenerateQr,
                onOpenInstructions = onOpenInstructions,
                onClearRequest = onClearRequest
            )
        }
    }
}

@Composable
private fun ColumnScope.EmptyIntentContent(
    manualUriInput: String,
    onManualUriChange: (String) -> Unit,
    onSubmitManualUri: () -> Unit,
    onLoadSample: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenInstructions: () -> Unit
) {
    RelayNoticeBanner(
        title = "Ready to receive UPI payment intents",
        body = "When you tap Pay with UPI in another app or website, choose UPI Payment Relay to generate a scannable QR code for someone else to pay."
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Test or paste a UPI URI",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = manualUriInput,
                onValueChange = onManualUriChange,
                label = { Text("upi://pay?pa=...") },
                placeholder = { Text("upi://pay?pa=merchant@bank&pn=Store&am=100") },
                singleLine = false,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = onSubmitManualUri,
                enabled = manualUriInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Parse UPI Request")
            }
            OutlinedButton(
                onClick = onLoadSample,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Load Sample Payment Request")
            }
        }
    }

    OutlinedButton(
        onClick = onOpenTools,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("UPI Tools (Scan QR / Account + IFSC)")
    }

    TextButton(
        onClick = onOpenInstructions,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    ) {
        Text("View Payment Instructions")
    }

    Text(
        text = "Not affiliated with NPCI, RBI, or any bank/financial institution. Use at your sole discretion; you are solely responsible for verifying all payments.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun ColumnScope.InvalidIntentContent(
    reason: String,
    rawUri: String?,
    onReset: () -> Unit,
    onOpenInstructions: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = "Unable to relay payment request",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            if (!rawUri.isNullOrBlank()) {
                Text(
                    text = "Received URI:\n$rawUri",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                )
            }
        }
    }

    Button(
        onClick = onReset,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Return to Home")
    }

    TextButton(
        onClick = onOpenInstructions,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    ) {
        Text("View Payment Instructions")
    }

    Text(
        text = "Not affiliated with NPCI, RBI, or any bank/financial institution. Use at your sole discretion; you are solely responsible for verifying all payments.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun ColumnScope.ValidRequestContent(
    request: UpiPaymentRequest,
    onGenerateQr: () -> Unit,
    onOpenInstructions: () -> Unit,
    onClearRequest: () -> Unit
) {
    RelayNoticeBanner(
        title = "Payment request received — Relay only",
        body = "This app does not execute payments or verify completion. Generate a QR code for another person to scan and pay."
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Amount",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = formatUpiAmount(request.amount, request.currency),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = request.payeeName ?: "Payee name not provided",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = request.payeeVpa,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
        }
    }

    WarningsCard(warnings = request.warnings)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Payment Details",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            DetailRow(label = "Payee Name", value = request.payeeName ?: "Not provided")
            DetailRow(label = "Payee UPI ID", value = request.payeeVpa, monospace = true)
            DetailRow(label = "Amount", value = formatUpiAmount(request.amount, request.currency))
            DetailRow(label = "Transaction Note", value = request.transactionNote ?: "Not provided")

            request.transactionRef?.let {
                DetailRow(label = "Transaction Ref (tr)", value = it, monospace = true)
            }
            request.currency?.let {
                DetailRow(label = "Currency (cu)", value = it)
            }
            request.merchantCode?.let {
                DetailRow(label = "Merchant Code (mc)", value = it, monospace = true)
            }
            request.transactionId?.let {
                DetailRow(label = "Transaction ID (tid)", value = it, monospace = true)
            }
            request.minimumAmount?.let {
                DetailRow(label = "Minimum Amount (mam)", value = formatUpiAmount(it, request.currency))
            }
            request.mode?.let {
                DetailRow(label = "Mode", value = it, monospace = true)
            }
            request.orgId?.let {
                DetailRow(label = "Org ID", value = it, monospace = true)
            }
            request.referenceUrl?.let {
                DetailRow(label = "Reference URL", value = it, monospace = true)
            }
            request.signature?.let { sig ->
                val preview = if (sig.length > 32) "${sig.take(32)}..." else sig
                DetailRow(label = "Signature (sign)", value = preview, monospace = true)
            }

            request.extraParams.entries.forEachIndexed { index, (key, value) ->
                DetailRow(
                    label = key,
                    value = value,
                    monospace = true,
                    showDivider = index < request.extraParams.size - 1
                )
            }
        }
    }

    Button(
        onClick = onGenerateQr,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.QrCode2,
            contentDescription = null,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = "Generate Payment QR",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }

    OutlinedButton(
        onClick = onOpenInstructions,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Payment Instructions")
    }

    TextButton(
        onClick = onClearRequest,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    ) {
        Text("Clear Request")
    }

    Spacer(modifier = Modifier.height(8.dp))
}
