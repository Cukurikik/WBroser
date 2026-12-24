package com.example.extensions.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.extensions.domain.NativePluginTool

@Composable
fun NativePluginsTab(
    state: ExtensionsUiState,
    onOpenTool: (NativePluginTool) -> Unit,
    onRefreshWeather: () -> Unit,
    onTogglePomodoro: () -> Unit
) {
    var categoryFilter by remember { mutableStateOf("Semua") }
    val categories = listOf("Semua", "Dokumen", "Media", "Utilitas", "Developer", "Data", "Keamanan", "Jaringan", "Produktivitas", "Web3", "Bahasa", "Desain")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // Live mini-widgets summary bar (573, 574, 575)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    val mins = state.pomodoroSecondsLeft / 60
                    val secs = state.pomodoroSecondsLeft % 60
                    Text(
                        "Pomodoro %02d:%02d • %s".format(mins, secs, state.weather?.let { "${it.location} ${it.tempC}°C (${it.conditionLabel})" } ?: "Cuaca belum dimuat"),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        if (state.web3Wallet.enabled) "Web3: ${state.web3Wallet.address.take(12)}... • IPFS ${if (state.web3Wallet.ipfsGatewayEnabled) "ON" else "OFF"}"
                        else "IPFS/.eth Gateway ${if (state.web3Wallet.ipfsGatewayEnabled) "Siap" else "Mati"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(onClick = onTogglePomodoro) { Text(if (state.pomodoroRunning) "Jeda" else "Fokus") }
                OutlinedButton(onClick = onRefreshWeather) { Text("Cuaca") }
            }
        }

        // Category chips
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            categories.forEach { cat ->
                val sel = categoryFilter == cat
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { categoryFilter = cat }
                ) {
                    Text(cat, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }
        }

        val items = NativePluginTool.entries.filter { categoryFilter == "Semua" || it.category == categoryFilter }
        items.forEach { tool ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { onOpenTool(tool) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tool.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                        Text(tool.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }
}
