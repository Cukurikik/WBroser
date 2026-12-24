package com.example.omniboxpro.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.omniboxpro.domain.OmniboxProSettings
import com.example.omniboxpro.domain.OmniboxProUiState
import com.example.ui.theme.MonoFontFamily
import kotlin.math.abs

private val GESTURE_ACTION_OPTIONS = listOf(
    "back" to "Kembali",
    "forward" to "Maju",
    "reload" to "Muat Ulang",
    "new_tab" to "Tab Baru",
    "close_tab" to "Tutup Tab",
    "scroll_top" to "Gulir ke Atas",
    "scroll_bottom" to "Gulir ke Bawah"
)

@Composable
fun NavigationGesturesPanel(
    state: OmniboxProUiState,
    onUpdateSettings: ((OmniboxProSettings) -> OmniboxProSettings) -> Unit,
    onAddGesture: (String, String, String) -> Unit,
    onDeleteGesture: (String) -> Unit,
    onTriggerGestureAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val trailPoints = remember { mutableStateListOf<Offset>() }
    var detectedPattern by remember { mutableStateOf("") }
    var lastHintText by remember { mutableStateOf("Gambar garis di area ini untuk menguji gestur.") }
    var showAddGestureDialog by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Keyboard navigation & Link Hints
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Navigasi Keyboard & Link Hints",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    NavSwitchRow("Mode Link Hints (f / F)", "Tampilkan label huruf di atas tautan dan tombol", s.linkHintsEnabled, "toggle_link_hints") { v ->
                        onUpdateSettings { it.copy(linkHintsEnabled = v) }
                    }
                    OutlinedTextField(
                        value = s.linkHintsChars,
                        onValueChange = { v -> onUpdateSettings { it.copy(linkHintsChars = v) } },
                        label = { Text("Karakter Hint Kustom (home row)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("link_hints_chars_input")
                    )
                    NavSwitchRow("Gulir Gaya Vi", "Dukung j, k, h, l, gg, G, d, u, ma, 'a, gi, [[ dan ]]", s.viScrollingEnabled, "toggle_vi_scrolling") { v ->
                        onUpdateSettings { it.copy(viScrollingEnabled = v) }
                    }
                    NavSwitchRow("Penjaga Putaran Navigasi", "Cegah tombol Kembali terjebak pengalihan berulang", s.navigationLoopGuard, "toggle_loop_guard") { v ->
                        onUpdateSettings { it.copy(navigationLoopGuard = v) }
                    }
                }
            }
        }

        // Interactive Mouse Gesture Trail Canvas
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Gesture, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Papan Uji & Jejak Gestur",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium
                            )
                            .pointerInput(s.mouseGestureTrailEnabled, state.mouseGestures) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        trailPoints.clear()
                                        trailPoints.add(start)
                                        detectedPattern = ""
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val pt = change.position
                                        trailPoints.add(pt)
                                        if (trailPoints.size >= 4) {
                                            detectedPattern = classifyGesturePattern(trailPoints)
                                            val matched = state.mouseGestures.firstOrNull {
                                                it.pattern.equals(detectedPattern, true)
                                            }
                                            lastHintText = if (s.mouseGestureHintEnabled) {
                                                if (matched != null) {
                                                    "Pola $detectedPattern → ${matched.label}"
                                                } else if (detectedPattern.isNotBlank()) {
                                                    "Pola $detectedPattern (belum dipetakan)"
                                                } else {
                                                    "Terus geser untuk membentuk pola."
                                                }
                                            } else {
                                                "Pola: $detectedPattern"
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        val matched = state.mouseGestures.firstOrNull {
                                            it.pattern.equals(detectedPattern, true)
                                        }
                                        if (matched != null) {
                                            lastHintText = "Menjalankan: ${matched.label}"
                                            onTriggerGestureAction(matched.actionId)
                                        }
                                        trailPoints.clear()
                                    }
                                )
                            }
                            .testTag("gesture_pad_canvas")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (s.mouseGestureTrailEnabled && trailPoints.size > 1) {
                                val path = Path().apply {
                                    moveTo(trailPoints.first().x, trailPoints.first().y)
                                    for (i in 1 until trailPoints.size) {
                                        lineTo(trailPoints[i].x, trailPoints[i].y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = primaryColor,
                                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                        Text(
                            text = if (detectedPattern.isEmpty()) "Geser jari/tetikus di sini (mis. Kiri, Kanan, Atas)" else detectedPattern,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = if (detectedPattern.isEmpty()) null else MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 12.dp)
                        )
                    }
                    Text(
                        lastHintText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Mouse & Wheel settings
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Kontrol Tetikus & Roda Gulir",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    NavSwitchRow("Jejak Visual Gestur", "Gambar garis halus saat melakukan gestur", s.mouseGestureTrailEnabled, "toggle_mg_trail") { v ->
                        onUpdateSettings { it.copy(mouseGestureTrailEnabled = v) }
                    }
                    NavSwitchRow("Petunjuk Aksi Gestur", "Tampilkan label fungsi saat membentuk pola", s.mouseGestureHintEnabled, "toggle_mg_hint") { v ->
                        onUpdateSettings { it.copy(mouseGestureHintEnabled = v) }
                    }
                    NavSwitchRow("Gestur Rocker", "Klik tahan kanan lalu kiri/kanan untuk pindah riwayat", s.rockerGestureEnabled, "toggle_rocker") { v ->
                        onUpdateSettings { it.copy(rockerGestureEnabled = v) }
                    }
                    NavSwitchRow("Gulir Tepi untuk Pindah Tab", "Gunakan roda gulir di tepi layar untuk berganti tab", s.edgeScrollTabSwitching, "toggle_edge_scroll") { v ->
                        onUpdateSettings { it.copy(edgeScrollTabSwitching = v) }
                    }
                    NavSwitchRow("Akselerasi Gulir Halus", "Sesuaikan kecepatan gulir dengan tenaga putaran", s.scrollAccelerationEnabled, "toggle_scroll_accel") { v ->
                        onUpdateSettings { it.copy(scrollAccelerationEnabled = v) }
                    }
                    NavSwitchRow("Gulir Horizontal (Tilt Wheel)", "Gunakan miring roda gulir untuk tabel lebar", s.tiltWheelHorizontalScroll, "toggle_tilt_wheel") { v ->
                        onUpdateSettings { it.copy(tiltWheelHorizontalScroll = v) }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Pemetaan Tombol Samping Kembali", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("back" to "Kembali", "reload" to "Muat Ulang", "close_tab" to "Tutup Tab").forEach { (id, lbl) ->
                            FilterChip(
                                selected = s.mouseSideBackAction == id,
                                onClick = { onUpdateSettings { it.copy(mouseSideBackAction = id) } },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    Text("Pemetaan Tombol Samping Maju", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("forward" to "Maju", "new_tab" to "Tab Baru", "scroll_top" to "Atas").forEach { (id, lbl) ->
                            FilterChip(
                                selected = s.mouseSideForwardAction == id,
                                onClick = { onUpdateSettings { it.copy(mouseSideForwardAction = id) } },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }
        }

        // Custom Gesture list
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Daftar Pola Gestur",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedButton(
                    onClick = { showAddGestureDialog = true },
                    modifier = Modifier.testTag("add_gesture_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Pola Baru")
                }
            }
        }

        items(state.mouseGestures, key = { it.id }) { g ->
            Surface(
                shape = MaterialTheme.shapes.small,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            g.pattern,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(g.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "Arah: ${describePattern(g.pattern)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteGesture(g.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus gestur")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddGestureDialog) {
        var pattern by remember { mutableStateOf("DR") }
        var label by remember { mutableStateOf("") }
        var selectedAction by remember { mutableStateOf("close_tab") }
        AlertDialog(
            onDismissRequest = { showAddGestureDialog = false },
            title = { Text("Tambah Pola Gestur Kustom") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it.uppercase().filter { ch -> ch in "LRUD" }.take(4) },
                        label = { Text("Pola arah (L, R, U, D)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Nama aksi") },
                        singleLine = true
                    )
                    Text("Pilih aksi:", style = MaterialTheme.typography.labelMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GESTURE_ACTION_OPTIONS.chunked(3).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowItems.forEach { (id, lbl) ->
                                    FilterChip(
                                        selected = selectedAction == id,
                                        onClick = {
                                            selectedAction = id
                                            if (label.isBlank()) label = lbl
                                        },
                                        label = { Text(lbl, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddGesture(pattern, label, selectedAction)
                        showAddGestureDialog = false
                    },
                    enabled = pattern.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGestureDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun NavSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

private fun classifyGesturePattern(points: List<Offset>): String {
    if (points.size < 2) return ""
    val sb = StringBuilder()
    var anchor = points.first()
    val minDist = 36f
    for (i in 1 until points.size) {
        val cur = points[i]
        val dx = cur.x - anchor.x
        val dy = cur.y - anchor.y
        if (abs(dx) >= minDist || abs(dy) >= minDist) {
            val dir = if (abs(dx) > abs(dy)) {
                if (dx > 0) 'R' else 'L'
            } else {
                if (dy > 0) 'D' else 'U'
            }
            if (sb.isEmpty() || sb.last() != dir) {
                sb.append(dir)
            }
            anchor = cur
        }
    }
    return sb.toString().take(4)
}

private fun describePattern(pat: String): String = pat.map {
    when (it) {
        'L' -> "Kiri"
        'R' -> "Kanan"
        'U' -> "Atas"
        'D' -> "Bawah"
        else -> it.toString()
    }
}.joinToString(" → ")
