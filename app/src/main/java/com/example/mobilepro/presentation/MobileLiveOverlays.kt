package com.example.mobilepro.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mobilepro.domain.MobileNetworkDiag
import com.example.mobilepro.domain.MobileProSettings

@Composable
fun MobileLiveOverlays(
    settings: MobileProSettings,
    diagnostics: MobileNetworkDiag,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onNewTab: () -> Unit,
    onScanQr: () -> Unit,
    onReload: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bubbleExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // Low-Battery OLED Dimming layer
        if (settings.lowBatteryOledDimming && diagnostics.batteryPercent in 1..19 && !diagnostics.isCharging) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }

        // Offline Page Indicator Pill
        if (settings.showOfflinePill && diagnostics.isOffline) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
                    .testTag("mobile_offline_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Filled.WifiOff,
                        contentDescription = "Mode offline",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Mode Offline — Menampilkan Salinan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    TextButton(onClick = onReload) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Coba muat ulang", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Floating Navigation Bubble
        if (settings.floatingNavBubbleEnabled) {
            Surface(
                shape = if (bubbleExpanded) RoundedCornerShape(28.dp) else CircleShape,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
                    .testTag("mobile_floating_nav_bubble")
            ) {
                if (bubbleExpanded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        IconButton(onClick = { onBack(); bubbleExpanded = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                        IconButton(onClick = { onForward(); bubbleExpanded = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Maju")
                        }
                        IconButton(onClick = { onNewTab(); bubbleExpanded = false }) {
                            Icon(Icons.Filled.Add, contentDescription = "Tab baru")
                        }
                        IconButton(onClick = { onScanQr(); bubbleExpanded = false }) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = "Pindai QR")
                        }
                        IconButton(onClick = { bubbleExpanded = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup gelembung")
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clickable { bubbleExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Navigation,
                            contentDescription = "Buka navigasi cepat melayang",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}
