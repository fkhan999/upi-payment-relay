package com.upirelay.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.upirelay.app.domain.model.UpiPaymentRequest
import com.upirelay.app.ui.QrState
import com.upirelay.app.ui.components.DetailRow
import com.upirelay.app.ui.components.RelayNoticeBanner
import com.upirelay.app.ui.components.formatUpiAmount

@Composable
fun QrRelayScreen(
    request: UpiPaymentRequest,
    reconstructedUri: String,
    qrState: QrState,
    onCopyDetails: () -> Unit,
    onShareUri: (String) -> Unit,
    onShareQrImage: (Bitmap) -> Unit,
    onOpenInUpiApp: (String) -> Unit,
    onRegenerateQr: () -> Unit,
    onBackToDetails: () -> Unit,
    onMarkPaymentDone: () -> Unit,
    onOpenInstructions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDoneConfirmDialog by remember { mutableStateOf(false) }

    if (showDoneConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDoneConfirmDialog = false },
            title = { Text("Are you sure?") },
            text = {
                Text(
                    "This app cannot verify whether the payment succeeded. " +
                        "Have you confirmed with the payer or recipient that the payment is complete?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDoneConfirmDialog = false
                        onMarkPaymentDone()
                    }
                ) {
                    Text("Yes, Return to App")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDoneConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RelayNoticeBanner(
            title = "Payment Request QR — Not a Payment Confirmation",
            body = "Confirm directly with the recipient that the payment succeeded before closing the original app."
        )

        // High-contrast white surface guarantees crisp QR quiet zone even in Dark Mode
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = MaterialTheme.shapes.large,
            color = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 3.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (qrState) {
                    is QrState.Idle, QrState.Generating -> {
                        CircularProgressIndicator()
                    }

                    is QrState.Ready -> {
                        Image(
                            bitmap = qrState.bitmap.asImageBitmap(),
                            contentDescription = "UPI Payment QR Code",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    is QrState.Error -> {
                        Text(
                            text = qrState.message,
                            color = Color.Red,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Text(
            text = "Scan this QR code using your UPI app to pay on behalf of the original payer.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                DetailRow(label = "Payee Name", value = request.payeeName ?: "Not provided")
                DetailRow(label = "UPI ID", value = request.payeeVpa, monospace = true)
                DetailRow(label = "Amount", value = formatUpiAmount(request.amount, request.currency))
                DetailRow(
                    label = "Payment Note",
                    value = request.transactionNote ?: "Not provided",
                    showDivider = false
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCopyDetails,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Copy payment details")
            }

            Button(
                onClick = { onShareUri(reconstructedUri) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Share payment URI")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRegenerateQr,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Regenerate QR")
            }

            OutlinedButton(
                onClick = onBackToDetails,
                modifier = Modifier.weight(1f)
            ) {
                Text("Back to payment details")
            }
        }

        OutlinedButton(
            onClick = { (qrState as? QrState.Ready)?.let { onShareQrImage(it.bitmap) } },
            enabled = qrState is QrState.Ready,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Share QR Image (PNG)")
        }

        OutlinedButton(
            onClick = { onOpenInUpiApp(reconstructedUri) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Open in Another UPI App")
        }

        Button(
            onClick = { showDoneConfirmDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Mark Payment Done")
        }

        Text(
            text = "Returns to the original app. Verify payment directly with the recipient.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        TextButton(onClick = onOpenInstructions) {
            Text("How to pay using this QR")
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
