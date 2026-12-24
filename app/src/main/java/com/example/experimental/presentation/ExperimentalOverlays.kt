package com.example.experimental.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.HOME_URL
import com.example.data.TabItem
import com.example.experimental.domain.ExperimentalEngine
import com.example.experimental.domain.ExperimentalState
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExperimentalLiveOverlays(
    expState: ExperimentalState,
    tabs: List<TabItem>,
    activeTab: TabItem?,
    viewModel: ExperimentalViewModel,
    onSelectTab: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onRequestBiometricUnlock: (TabItem) -> Unit
) {
    // 1. Animated Weather Rain Background on New Tab (973)
    if (expState.ambientWeatherRainOnNewTab && activeTab?.url == HOME_URL) {
        var tick by remember { mutableLongStateOf(0L) }
        LaunchedEffect(Unit) {
            while (true) {
                delay(45L)
                tick++
            }
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = 28
            for (i in 0 until count) {
                val x = ((i * 79 + tick * 2) % size.width.toInt().coerceAtLeast(1)).toFloat()
                val y = ((i * 113 + tick * 14) % size.height.toInt().coerceAtLeast(1)).toFloat()
                drawLine(
                    color = Color(0xFF60A5FA).copy(alpha = 0.25f),
                    start = Offset(x, y),
                    end = Offset(x - 4f, y + 18f),
                    strokeWidth = 2f
                )
            }
        }
    }

    // 2. Reading Ruler / Focus Mask Overlay (905)
    if (expState.a11y.readingRulerEnabled) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val hPx = with(density) { maxHeight.toPx() }
            val rulerHeightPx = with(density) { 52.dp.roundToPx() }
            val topRatio = expState.a11y.readingRulerYRatio
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(maxHeight * topRatio)
                    .background(Color.Black.copy(alpha = 0.22f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, (hPx * topRatio).roundToInt()) }
                    .height(52.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
                    .pointerInput(Unit) {
                        detectDragGestures { _, drag ->
                            viewModel.setReadingRulerY(topRatio + drag.y / hPx.coerceAtLeast(1f))
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, (hPx * topRatio).roundToInt() + rulerHeightPx) }
                    .background(Color.Black.copy(alpha = 0.22f))
            )
        }
    }

    // 3. Visual Bell Edge Flash (923)
    if (expState.visualBellFlashActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(6.dp, MaterialTheme.colorScheme.primary)
        )
    }

    // 4. Read Aloud Synchronized Word Highlight Bar (901, 902)
    if (expState.isReadAloudSpeaking && expState.readAloudSpokenText.isNotBlank()) {
        val words = remember(expState.readAloudSpokenText) {
            expState.readAloudSpokenText.split(Regex("\\s+"))
        }
        val cur = expState.readAloudCurrentWordIndex.coerceIn(0, (words.size - 1).coerceAtLeast(0))
        val windowStart = (cur - 5).coerceAtLeast(0)
        val windowEnd = (cur + 9).coerceAtMost(words.size)
        val annotated = buildAnnotatedString {
            for (i in windowStart until windowEnd) {
                if (i == cur) {
                    withStyle(SpanStyle(color = Color(0xFF111827), background = Color(0xFFFACC15), fontWeight = FontWeight.Bold)) {
                        append(words[i])
                    }
                } else {
                    append(words[i])
                }
                if (i < windowEnd - 1) append(" ")
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(annotated, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.startOrStopReadAloud("", "") }) {
                    Icon(Icons.Filled.Stop, contentDescription = "Hentikan Read Aloud", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    // 5. Biometric Tab Lock Shield (962)
    if (activeTab != null &&
        activeTab.id in expState.biometricLockedTabIds &&
        activeTab.id !in expState.biometricUnlockedTabIds
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize().padding(24.dp)
            ) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("Tab Terkunci Biometrik", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Tab \"${activeTab.displayTitle}\" dilindungi verifikasi pemilik perangkat.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { onRequestBiometricUnlock(activeTab) }) {
                    Text("Buka Kunci Tab")
                }
            }
        }
    }

    // 6. Spatial 3D Tab Gallery Overlay (943)
    if (expState.spatial3dGalleryOpen) {
        Dialog(onDismissRequest = { viewModel.toggleSpatial3dGallery(false) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(color = Color(0xEE0B1020), modifier = Modifier.fillMaxSize().padding(12.dp), shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Galeri Tab Spasial 3D", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.toggleSpatial3dGallery(false) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup galeri 3D", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                        itemsIndexed(tabs) { idx, t ->
                            val rotY = if (idx % 2 == 0) 14f else -14f
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier
                                    .width(220.dp)
                                    .height(300.dp)
                                    .graphicsLayer {
                                        rotationY = rotY
                                        cameraDistance = 12f * density
                                        shadowElevation = 18f
                                    }
                                    .clickable {
                                        viewModel.toggleSpatial3dGallery(false)
                                        onSelectTab(t.id)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Text("Tab #${idx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(t.displayTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 3)
                                    Text(t.url, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 7. Floating Infinite Spatial Canvas Board (952)
    if (expState.floatingCanvasVisible) {
        Dialog(onDismissRequest = { viewModel.toggleFloatingCanvas(false) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("Kanvas Spasial Bebas (Seret Kartu)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            activeTab?.let { viewModel.addCanvasNode(it.displayTitle, it.url, true) }
                        }) { Text("+ Tab Aktif") }
                        IconButton(onClick = { viewModel.toggleFloatingCanvas(false) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup kanvas spasial")
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                        expState.canvasNodes.forEach { node ->
                            Card(
                                elevation = CardDefaults.cardElevation(4.dp),
                                modifier = Modifier
                                    .offset(node.xDp.dp, node.yDp.dp)
                                    .width(175.dp)
                                    .pointerInput(node.id) {
                                        detectDragGestures { _, drag ->
                                            viewModel.moveCanvasNode(node.id, drag.x / density, drag.y / density)
                                        }
                                    }
                                    .clickable {
                                        if (node.isUrl) {
                                            viewModel.toggleFloatingCanvas(false)
                                            onOpenUrl(node.bodyOrUrl)
                                        }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(node.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(node.bodyOrUrl, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 8. Built-in Emoji & Special Symbol Picker (940)
    if (expState.emojiPickerVisible) {
        AlertDialog(
            onDismissRequest = { viewModel.toggleEmojiPicker(false) },
            title = { Text("Pemilih Emoji & Simbol Khusus") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExperimentalEngine.EMOJI_AND_SYMBOL_PACK.forEach { sym ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                onCopyText(sym)
                                viewModel.toggleEmojiPicker(false)
                            }
                        ) {
                            Text(sym, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.toggleEmojiPicker(false) }) { Text("Tutup") }
            }
        )
    }

    // 9. Power-User Command Cheatsheet (F1: 991)
    if (expState.cheatsheetVisible) {
        AlertDialog(
            onDismissRequest = { viewModel.toggleCheatsheet(false) },
            icon = { Icon(Icons.Filled.Keyboard, contentDescription = null) },
            title = { Text("Cheatsheet Pintasan Power-User (F1)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "Ctrl + K" to "Palet Perintah Universal",
                        "Ctrl + T / W" to "Tab Baru / Tutup Tab",
                        "Ctrl + D" to "Editor Bookmark Cepat",
                        "Ctrl + F" to "Cari Teks & Regex",
                        "F11 / F12" to "Layar Penuh / DevTools",
                        "ai <tanya>" to "Pencarian AI dari Omnibox",
                        "note / todo" to "Buat Catatan / Tugas Cepat",
                        "10.xxxx/..." to "Resolusi Otomatis Tautan DOI"
                    ).forEach { (k, desc) ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(k, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, modifier = Modifier.width(115.dp), style = MaterialTheme.typography.labelMedium)
                            Text(desc, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.toggleCheatsheet(false) }) { Text("Mengerti") }
            }
        )
    }

    // 10. Interactive Feature Onboarding Tour (989)
    if (expState.onboardingTourVisible) {
        val steps = listOf(
            "Selamat Datang di WBroser" to "Peramban modern serba ada dengan fitur lengkap dan terorganisir rapi.",
            "Privasi, Shield & Vault" to "Blokir pelacak, skrip sidik jari, dan enkripsi kata sandi AES-256 langsung di perangkat.",
            "AI Studio, Media & DevTools" to "Asisten Gemini bawaan, Equalizer 10-band, PiP, serta DOM/Console/Network Inspector.",
            "Sync, Catatan & Aksesibilitas" to "Sinkronisasi Cloud & P2P LAN, Pomodoro, PDF Studio, Pembaca Suara TTS, hingga .browsercfg!"
        )
        val idx = expState.onboardingStep.coerceIn(0, steps.lastIndex)
        val (title, body) = steps[idx]
        AlertDialog(
            onDismissRequest = { viewModel.toggleOnboardingTour(false) },
            title = { Text("Tur Fitur (${idx + 1}/${steps.size}): $title") },
            text = { Text(body) },
            dismissButton = {
                TextButton(onClick = { viewModel.toggleOnboardingTour(false) }) { Text("Lewati") }
            },
            confirmButton = {
                Button(onClick = {
                    if (idx < steps.lastIndex) viewModel.toggleOnboardingTour(true, idx + 1)
                    else viewModel.toggleOnboardingTour(false)
                }) {
                    Text(if (idx < steps.lastIndex) "Lanjut" else "Mulai Jelajah")
                }
            }
        )
    }
}
