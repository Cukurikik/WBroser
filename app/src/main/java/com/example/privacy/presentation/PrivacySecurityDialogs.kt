package com.example.privacy.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.privacy.domain.CertificateInfo
import com.example.privacy.domain.DownloadSafetyResult
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess

@Composable
fun ProfileLockOverlay(
    onUnlock: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(44.dp))
                Text("WBroser Terkunci", style = MaterialTheme.typography.headlineMedium)
                Text("Masukkan PIN profil untuk melanjutkan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it; error = false },
                    label = { Text("PIN Profil") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) {
                    Text("PIN salah. Coba lagi.", style = MaterialTheme.typography.labelSmall, color = WbDanger)
                }
                Button(
                    onClick = { if (!onUnlock(pin)) error = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Buka Kunci") }
            }
        }
    }
}

@Composable
fun CertificateDetailsDialog(
    info: CertificateInfo,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                if (info.isEvOrVerified) Icons.Filled.VerifiedUser else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (info.isEvOrVerified) WbSuccess else WbDanger
            )
        },
        title = { Text("Detail Sertifikat SSL/TLS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Host: ${info.host}", style = MaterialTheme.typography.titleSmall)
                Text("Diterbitkan untuk: ${info.issuedTo}", style = MaterialTheme.typography.bodySmall)
                Text("Otoritas (CA): ${info.issuedBy}", style = MaterialTheme.typography.bodySmall)
                Text("Berlaku: ${info.validFrom} s/d ${info.validTo}", style = MaterialTheme.typography.labelSmall)
                Text("Protokol: ${info.protocol}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun DownloadSafetyDialog(
    result: DownloadSafetyResult,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                if (result.isDangerous) Icons.Filled.Warning else Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = if (result.isDangerous) WbDanger else WbSuccess
            )
        },
        title = { Text(if (result.isDangerous) "Peringatan File Berbahaya" else "Pemindaian Unduhan Aman") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(result.filename, style = MaterialTheme.typography.titleSmall)
                Text(result.reason, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Mengerti") } }
    )
}

@Composable
fun AntiKeyloggerDialog(
    buffer: String,
    onBufferChange: (String) -> Unit,
    onCopyAndClose: () -> Unit,
    onDismiss: () -> Unit
) {
    val rows = listOf("1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM!@#")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Keyboard Virtual Anti-Keylogger") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        buffer.ifBlank { "Ketuk tombol di bawah..." },
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        modifier = Modifier.padding(12.dp)
                    )
                }
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { ch ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onBufferChange(buffer + ch) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(ch.toString(), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { if (buffer.isNotEmpty()) onBufferChange(buffer.dropLast(1)) }) { Text("Hapus") }
                    TextButton(onClick = { onBufferChange("") }) { Text("Bersihkan") }
                }
            }
        },
        confirmButton = { Button(onClick = onCopyAndClose) { Text("Salin & Tutup") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
