package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.HorizontalDivider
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
            // Minimalist Editorial Reader Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Keluar mode baca", tint = textColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = article.siteName.ifBlank { "Mode Baca" },
                        style = MaterialTheme.typography.titleSmall,
                        color = textColor
                    )
                    Text(
                        text = "${article.readMinutes} mnt baca · bebas gangguan",
                        style = MaterialTheme.typography.labelSmall,
                        color = subtleColor
                    )
                }
                IconButton(onClick = { showTypography = !showTypography }) {
                    Icon(Icons.Filled.TextFields, contentDescription = "Pengaturan tipografi", tint = textColor)
                }
            }
            HorizontalDivider(thickness = 0.6.dp, color = subtleColor.copy(alpha = 0.22f))

            if (showTypography) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = subtleColor.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .border(0.8.dp, subtleColor.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReaderTheme.entries.forEach { t ->
                                val selected = settings.theme == t
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(t.bgHex),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .border(
                                            if (selected) 1.5.dp else 0.7.dp,
                                            if (selected) textColor else subtleColor.copy(alpha = 0.35f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onUpdateSettings { it.copy(theme = t) } }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                        Text(
                                            text = t.label,
                                            color = Color(t.textHex),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReaderFont.entries.forEach { f ->
                                val selected = settings.font == f
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) textColor.copy(alpha = 0.12f) else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .border(
                                            0.8.dp,
                                            if (selected) textColor else subtleColor.copy(alpha = 0.28f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onUpdateSettings { it.copy(font = f) } }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                        Text(
                                            text = f.label,
                                            color = textColor,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                        Text("UKURAN TEKS · ${settings.fontSizeSp}SP", style = MaterialTheme.typography.labelSmall, color = subtleColor)
                        Slider(
                            value = settings.fontSizeSp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(fontSizeSp = v.toInt()) } },
                            valueRange = 13f..26f
                        )
                        Text(
                            "JARAK BARIS · ${"%.1f".format(settings.lineHeightMultiplier)}X",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleColor
                        )
                        Slider(
                            value = settings.lineHeightMultiplier,
                            onValueChange = { v -> onUpdateSettings { it.copy(lineHeightMultiplier = v) } },
                            valueRange = 1.2f..2.2f
                        )
                        Text(
                            "MARGIN · ${settings.horizontalPaddingDp}DP",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleColor
                        )
                        Slider(
                            value = settings.horizontalPaddingDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(horizontalPaddingDp = v.toInt()) } },
                            valueRange = 12f..48f
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = settings.horizontalPaddingDp.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = article.title,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (settings.fontSizeSp + 10).sp,
                            lineHeight = ((settings.fontSizeSp + 11) * 1.18f).sp,
                            letterSpacing = (-0.6).sp,
                            color = textColor
                        )
                        if (article.byline.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(article.byline, style = MaterialTheme.typography.labelMedium, color = subtleColor)
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(thickness = 0.6.dp, color = subtleColor.copy(alpha = 0.25f))
                    }
                    items(article.blocks) { block ->
                        when (block) {
                            is ReaderBlock.Heading -> Text(
                                text = block.text,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (settings.fontSizeSp + if (block.level == 2) 5 else 2).sp,
                                letterSpacing = (-0.25).sp,
                                color = textColor,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            is ReaderBlock.Quote -> Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(48.dp)
                                        .background(subtleColor.copy(alpha = 0.45f))
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = block.text,
                                    fontFamily = bodyFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = settings.fontSizeSp.sp,
                                    lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                                    color = textColor.copy(alpha = 0.88f)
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
                    item { Spacer(Modifier.height(40.dp)) }
                }
            }
        }
    }
}
