package com.upirelay.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.upirelay.app.data.history.ScannedQrHistoryEntry
import com.upirelay.app.ui.BankAccountFormState
import com.upirelay.app.ui.CreateUpiFormState
import com.upirelay.app.ui.ScannedQrState
import com.upirelay.app.ui.components.DetailRow
import com.upirelay.app.ui.components.formatUpiAmount
import java.text.DateFormat
import java.util.Date

@Composable
fun ToolsScreen(
    scannedQrState: ScannedQrState,
    scannedHistory: List<ScannedQrHistoryEntry>,
    createUpiForm: CreateUpiFormState,
    bankForm: BankAccountFormState,
    onScanWithCamera: () -> Unit,
    onPickQrImage: () -> Unit,
    onCopyUpiId: (String) -> Unit,
    onRelayScannedUpi: () -> Unit,
    onOpenHistoryEntry: (ScannedQrHistoryEntry) -> Unit,
    onDeleteHistoryEntry: (String) -> Unit,
    onDeleteHistoryGroup: (Set<String>) -> Unit,
    onClearScannedHistory: () -> Unit,
    onBackupHistory: () -> Unit,
    onRestoreHistory: () -> Unit,
    onUpdateCreateUpiForm: ((CreateUpiFormState) -> CreateUpiFormState) -> Unit,
    onGenerateCustomUpiQr: () -> Unit,
    onUpdateBankForm: ((BankAccountFormState) -> BankAccountFormState) -> Unit,
    onGenerateBankQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormatter = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
    val dateHeaderFormatter = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val groupedHistory = remember(scannedHistory) {
        scannedHistory.groupBy { entry ->
            dateHeaderFormatter.format(Date(entry.scannedAtMillis))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Tool 1: Scan QR to Retrieve UPI ID
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Scan QR to Retrieve UPI ID",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Scan a UPI QR code with your camera or pick a QR image from your gallery to extract the UPI ID and payment details.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScanWithCamera,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Camera")
                    }

                    OutlinedButton(
                        onClick = onPickQrImage,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Gallery")
                    }
                }

                when (scannedQrState) {
                    is ScannedQrState.Idle -> Unit

                    is ScannedQrState.Decoding -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Decoding QR code...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    is ScannedQrState.UpiFound -> {
                        val req = scannedQrState.request
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Retrieved UPI ID",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = req.payeeVpa,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                req.payeeName?.let {
                                    DetailRow(label = "Payee Name", value = it)
                                }
                                req.amount?.let {
                                    DetailRow(
                                        label = "Amount",
                                        value = formatUpiAmount(it, req.currency),
                                        showDivider = false
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onCopyUpiId(req.payeeVpa) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Copy UPI ID")
                            }

                            Button(
                                onClick = onRelayScannedUpi,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Open in Relay")
                            }
                        }
                    }

                    is ScannedQrState.NonUpiOrError -> {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = scannedQrState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                scannedQrState.rawContent?.let { raw ->
                                    Text(
                                        text = raw,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tool 2: History of Scanned QR Codes
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Scanned QR History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (scannedHistory.isNotEmpty()) {
                        TextButton(onClick = onClearScannedHistory) {
                            Text("Clear All")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackupHistory,
                        enabled = scannedHistory.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Backup")
                    }

                    OutlinedButton(
                        onClick = onRestoreHistory,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Upload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Restore")
                    }
                }

                if (scannedHistory.isEmpty()) {
                    Text(
                        text = "No scanned UPI QR codes yet. Scanned QRs are saved locally on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    groupedHistory.entries.forEachIndexed { groupIndex, (dateLabel, entries) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (groupIndex > 0) 6.dp else 0.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$dateLabel (${entries.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = {
                                    onDeleteHistoryGroup(entries.map { it.id }.toSet())
                                }
                            ) {
                                Text("Delete Day")
                            }
                        }

                        entries.forEachIndexed { index, entry ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.payeeVpa ?: entry.rawUri,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val subtitleParts = buildList {
                                            entry.payeeName?.let { add(it) }
                                            entry.amount?.let { add(formatUpiAmount(it, entry.currency)) }
                                            add(timeFormatter.format(Date(entry.scannedAtMillis)))
                                        }
                                        Text(
                                            text = subtitleParts.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteHistoryEntry(entry.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete history entry"
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    entry.payeeVpa?.let { vpa ->
                                        OutlinedButton(
                                            onClick = { onCopyUpiId(vpa) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Copy UPI ID")
                                        }
                                    }
                                    Button(
                                        onClick = { onOpenHistoryEntry(entry) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Open in Relay")
                                    }
                                }
                            }

                            if (index < entries.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }

                        if (groupIndex < groupedHistory.size - 1) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tool 3: Create Payment QR (UPI ID)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Create Payment QR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Generate a scannable UPI QR code from any UPI ID for someone to pay you or another recipient.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = createUpiForm.payeeVpa,
                    onValueChange = { value ->
                        onUpdateCreateUpiForm { it.copy(payeeVpa = value) }
                    },
                    label = { Text("Payee UPI ID * (e.g. name@bank)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = createUpiForm.payeeName,
                    onValueChange = { value ->
                        onUpdateCreateUpiForm { it.copy(payeeName = value) }
                    },
                    label = { Text("Payee Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = createUpiForm.amount,
                        onValueChange = { value ->
                            onUpdateCreateUpiForm { it.copy(amount = value) }
                        },
                        label = { Text("Amount ₹ (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = createUpiForm.note,
                        onValueChange = { value ->
                            onUpdateCreateUpiForm { it.copy(note = value) }
                        },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                createUpiForm.error?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onGenerateCustomUpiQr,
                    enabled = createUpiForm.payeeVpa.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Generate Payment QR")
                }
            }
        }

        // Tool 4: Account No + IFSC to UPI QR Generator
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Account No + IFSC to UPI QR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Creates an NPCI-compatible UPI QR (<account>@<ifsc>.ifsc.npci) so any UPI app can pay directly to a bank account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = bankForm.accountNumber,
                    onValueChange = { value ->
                        val digits = value.filter { it.isDigit() }.take(20)
                        onUpdateBankForm { it.copy(accountNumber = digits) }
                    },
                    label = { Text("Account Number *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bankForm.ifscCode,
                    onValueChange = { value ->
                        val cleaned = value.uppercase().filter { it.isLetterOrDigit() }.take(11)
                        onUpdateBankForm { it.copy(ifscCode = cleaned) }
                    },
                    label = { Text("IFSC Code * (e.g. SBIN0001234)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bankForm.payeeName,
                    onValueChange = { value -> onUpdateBankForm { it.copy(payeeName = value) } },
                    label = { Text("Account Holder Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = bankForm.amount,
                        onValueChange = { value -> onUpdateBankForm { it.copy(amount = value) } },
                        label = { Text("Amount ₹ (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = bankForm.note,
                        onValueChange = { value -> onUpdateBankForm { it.copy(note = value) } },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (bankForm.accountNumber.length >= 6 && bankForm.ifscCode.length == 11) {
                    Text(
                        text = "UPI VPA: ${bankForm.accountNumber}@${bankForm.ifscCode.lowercase()}.ifsc.npci",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                bankForm.error?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onGenerateBankQr,
                    enabled = bankForm.accountNumber.isNotBlank() && bankForm.ifscCode.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Generate Bank Transfer QR")
                }
            }
        }
    }
}
