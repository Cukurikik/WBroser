package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReaderArticle
import com.example.data.ReaderBlock
import com.example.data.ReaderFont
import com.example.data.ReaderSettings
import com.example.data.ReaderTheme
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily

@Composable
fun ReaderModeOverlay(
    article: ReaderArticle,
    settings: ReaderSettings,
    onUpdateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTypography by remember { mutableStateOf(false) }
    val bgColor = Color(settings.theme.bgHex)
    val textColor = Color(settings.theme.textHex)
    val subtleColor = Color(settings.theme.subtleHex)
    val bodyFamily = if (settings.font == ReaderFont.MONO) MonoFontFamily else BodyFontFamily

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Keluar mode baca", tint = textColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = article.siteName.ifBlank { "Mode Baca" },
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor
                    )
                    Text(
                        text = "${article.readMinutes} menit baca • bebas gangguan",
                        style = MaterialTheme.typography.labelSmall,
                        color = subtleColor
                    )
                }
                IconButton(onClick = { showTypography = !showTypography }) {
                    Icon(Icons.Filled.TextFields, contentDescription = "Pengaturan tipografi", tint = textColor)
                }
            }

            if (showTypography) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = subtleColor.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReaderTheme.entries.forEach { t ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (settings.theme == t) MaterialTheme.colorScheme.secondary else Color(t.bgHex),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clickable { onUpdateSettings { it.copy(theme = t) } }
                                ) {
                                    Text(
                                        text = t.label,
                                        color = if (settings.theme == t) Color.Black else Color(t.textHex),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReaderFont.entries.forEach { f ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (settings.font == f) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    else subtleColor.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clickable { onUpdateSettings { it.copy(font = f) } }
                                ) {
                                    Text(
                                        text = f.label,
                                        color = textColor,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                        Text("Ukuran Teks: ${settings.fontSizeSp}sp", style = MaterialTheme.typography.labelSmall, color = textColor)
                        Slider(
                            value = settings.fontSizeSp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(fontSizeSp = v.toInt()) } },
                            valueRange = 13f..26f
                        )
                        Text(
                            "Jarak Baris: ${"%.1f".format(settings.lineHeightMultiplier)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor
                        )
                        Slider(
                            value = settings.lineHeightMultiplier,
                            onValueChange = { v -> onUpdateSettings { it.copy(lineHeightMultiplier = v) } },
                            valueRange = 1.2f..2.2f
                        )
                        Text(
                            "Lebar Margin: ${settings.horizontalPaddingDp}dp",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor
                        )
                        Slider(
                            value = settings.horizontalPaddingDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(horizontalPaddingDp = v.toInt()) } },
                            valueRange = 12f..48f
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = settings.horizontalPaddingDp.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = article.title,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (settings.fontSizeSp + 8).sp,
                        lineHeight = ((settings.fontSizeSp + 10) * 1.2f).sp,
                        color = textColor
                    )
                    if (article.byline.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(article.byline, style = MaterialTheme.typography.labelMedium, color = subtleColor)
                    }
                }
                items(article.blocks) { block ->
                    when (block) {
                        is ReaderBlock.Heading -> Text(
                            text = block.text,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (settings.fontSizeSp + if (block.level == 2) 4 else 2).sp,
                            color = textColor
                        )
                        is ReaderBlock.Quote -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(subtleColor.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "“${block.text}”",
                                fontFamily = bodyFamily,
                                fontStyle = FontStyle.Italic,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                                color = textColor
                            )
                        }
                        is ReaderBlock.Paragraph -> Text(
                            text = block.text,
                            fontFamily = bodyFamily,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                            color = textColor
                        )
                    }
                }
                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }
}
