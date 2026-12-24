package com.example.productivity.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.productivity.domain.ProductivityEngine
import com.example.productivity.domain.ProductivityState
import com.example.productivity.domain.WhiteboardStroke

@Composable
fun ProductivityLiveOverlays(
    prodState: ProductivityState,
    viewModel: ProductivityViewModel,
    onOpenProductivityHub: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    // 1. Live Presentation / Laser Pointer / Screen-Share Annotation Overlay (852, 853, 854)
    if (prodState.presentation.laserPointerEnabled || prodState.presentation.screenAnnotationEnabled) {
        val strokes = remember { mutableStateListOf<WhiteboardStroke>() }
        var currentPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
        var laserPos by remember { mutableStateOf<Offset?>(null) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(prodState.presentation.laserPointerEnabled, prodState.presentation.screenAnnotationEnabled) {
                    detectDragGestures(
                        onDragStart = { start ->
                            if (prodState.presentation.laserPointerEnabled) laserPos = start
                            if (prodState.presentation.screenAnnotationEnabled) {
                                currentPoints = listOf(start.x to start.y)
                            }
                        },
                        onDrag = { change, _ ->
                            val p = change.position
                            if (prodState.presentation.laserPointerEnabled) laserPos = p
                            if (prodState.presentation.screenAnnotationEnabled) {
                                currentPoints = currentPoints + (p.x to p.y)
                            }
                        },
                        onDragEnd = {
                            if (prodState.presentation.screenAnnotationEnabled && currentPoints.size > 1) {
                                strokes.add(WhiteboardStroke(currentPoints, 0xFFEF4444L, 7f))
                            }
                            currentPoints = emptyList()
                            laserPos = null
                        },
                        onDragCancel = {
                            currentPoints = emptyList()
                            laserPos = null
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val all = strokes + if (currentPoints.size > 1) listOf(WhiteboardStroke(currentPoints, 0xFFEF4444L, 7f)) else emptyList()
                all.forEach { st ->
                    val path = Path().apply {
                        st.points.forEachIndexed { idx, (x, y) ->
                            if (idx == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(path, Color(st.colorHex), style = Stroke(width = st.strokeWidth, cap = StrokeCap.Round))
                }
                laserPos?.let { pos ->
                    drawCircle(Color.Red.copy(alpha = 0.25f), radius = 32f, center = pos)
                    drawCircle(Color.Red, radius = 12f, center = pos)
                    drawCircle(Color.White, radius = 5f, center = pos)
                }
            }

            // Floating exit bar for presentation overlay
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 68.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(
                        if (prodState.presentation.screenAnnotationEnabled) "Mode Corat-Coret Layar" else "Laser Pointer Aktif",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (prodState.presentation.screenAnnotationEnabled && strokes.isNotEmpty()) {
                        TextButton(onClick = { strokes.clear() }) { Text("Hapus") }
                    }
                    TextButton(onClick = {
                        viewModel.togglePresentationFlag(laser = false, annotation = false)
                    }) { Text("Tutup") }
                }
            }
        }
    }

    // 2. Floating Pomodoro + World Clock HUD Bar (810, 892)
    if (prodState.focus.pomodoroRunning || prodState.presentation.showWorldClockStrip) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (prodState.focus.pomodoroRunning) {
                val m = prodState.focus.pomodoroRemainingSec / 60
                val s = prodState.focus.pomodoroRemainingSec % 60
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.clickable { onOpenProductivityHub() }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${if (prodState.focus.pomodoroBreakPhase) "Istirahat" else "Fokus"} %02d:%02d".format(m, s),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (prodState.presentation.showWorldClockStrip) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ProductivityEngine.buildWorldClocks().forEach { (city, time) ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)) {
                            Text("$city: $time", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }

    // 3. 20-20-20 Eye-Strain Break Dialog (812)
    if (prodState.focus.showEyeBreakAlert) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissEyeBreakAlert() },
            icon = { Icon(Icons.Filled.Visibility, contentDescription = null) },
            title = { Text("Aturan 20-20-20: Istirahatkan Mata") },
            text = { Text("Anda sudah menatap layar selama 20 menit. Tatap objek sejauh 6 meter selama 20 detik untuk menjaga kesehatan mata.") },
            confirmButton = {
                Button(onClick = { viewModel.dismissEyeBreakAlert() }) { Text("Selesai Istirahat") }
            }
        )
    }

    // 4. Built-in Whiteboard Sketchpad Dialog (844)
    if (prodState.whiteboardVisible) {
        WhiteboardDialog(onDismiss = { viewModel.toggleWhiteboard(false) })
    }

    // 5. Morning Briefing Dialog (840)
    if (prodState.morningBriefingVisible) {
        MorningBriefingDialog(
            prodState = prodState,
            onOpenUrl = { u -> viewModel.toggleMorningBriefing(false); onOpenUrl(u) },
            onDismiss = { viewModel.toggleMorningBriefing(false) }
        )
    }
}

@Composable
private fun WhiteboardDialog(onDismiss: () -> Unit) {
    val strokes = remember { mutableStateListOf<WhiteboardStroke>() }
    var activePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var activeColor by remember { mutableStateOf(0xFF3B82F6L) }
    var strokeW by remember { mutableFloatStateOf(7f) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("Papan Tulis Kolaboratif", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                        Icon(Icons.Filled.Undo, contentDescription = "Urungkan goresan")
                    }
                    IconButton(onClick = { strokes.clear() }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Bersihkan kanvas")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup papan tulis")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 12.dp)) {
                    listOf(0xFF3B82F6L to "Biru", 0xFFEF4444L to "Merah", 0xFF10B981L to "Hijau", 0xFFF59E0BL to "Kuning", 0xFF111827L to "Hitam").forEach { (hex, label) ->
                        FilterChip(selected = activeColor == hex, onClick = { activeColor = hex }, label = { Text(label) })
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(10.dp)
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .pointerInput(activeColor, strokeW) {
                            detectDragGestures(
                                onDragStart = { p -> activePoints = listOf(p.x to p.y) },
                                onDrag = { ch, _ -> activePoints = activePoints + (ch.position.x to ch.position.y) },
                                onDragEnd = {
                                    if (activePoints.size > 1) strokes.add(WhiteboardStroke(activePoints, activeColor, strokeW))
                                    activePoints = emptyList()
                                },
                                onDragCancel = { activePoints = emptyList() }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val list = strokes + if (activePoints.size > 1) listOf(WhiteboardStroke(activePoints, activeColor, strokeW)) else emptyList()
                        list.forEach { s ->
                            val p = Path().apply {
                                s.points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
                            }
                            drawPath(p, Color(s.colorHex), style = Stroke(width = s.strokeWidth, cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MorningBriefingDialog(
    prodState: ProductivityState,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val openTasks = prodState.tasks.count { !it.completed }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Ringkasan Briefing Pagi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Selamat datang kembali${prodState.signedInName?.let { ", $it" }.orEmpty()}!", fontWeight = FontWeight.SemiBold)
                Text("• Tugas aktif: $openTasks tugas menunggu diselesaikan.")
                Text("• Catatan tersimpan: ${prodState.notes.size} catatan riset.")
                Text("• Streak produktivitas: ${prodState.focus.streakDays} hari berturut-turut.")
                if (prodState.agenda.isNotEmpty()) {
                    Text("Agenda Berikutnya:", fontWeight = FontWeight.SemiBold)
                    prodState.agenda.take(2).forEach { ev ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("- ${ev.title} (${ev.timeLabel})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            ev.meetingUrl?.let { u ->
                                TextButton(onClick = { onOpenUrl(u) }) { Text("Buka") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Mulai Hari Kerja") }
        }
    )
}
