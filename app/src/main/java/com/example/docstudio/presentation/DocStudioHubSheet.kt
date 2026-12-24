package com.example.docstudio.presentation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.docstudio.domain.DocStudioUiState
import com.example.docstudio.domain.RenderedPdfPageCacheKey

@Composable
fun DocStudioHubSheetContent(
    initialTab: Int = 0,
    docState: DocStudioUiState,
    renderedBitmaps: Map<RenderedPdfPageCacheKey, Bitmap>,
    comicBitmap: Bitmap?,
    activeTitle: String,
    activeUrl: String,
    viewModel: DocStudioViewModel,
    onPickPdfFile: () -> Unit,
    onExportPdfBytes: (suggestedName: String, bytes: ByteArray) -> Unit,
    onDispatchPrintJob: () -> Unit,
    onSaveCleanArticlePdf: () -> Unit,
    onSaveFullSingleLongPdf: () -> Unit,
    onPickAnyDocument: () -> Unit,
    onExportTextFile: (suggestedName: String, content: String) -> Unit,
    onExportMarkdownPdf: (title: String, html: String) -> Unit,
    onRunWebCopyAction: (mode: String) -> Unit,
    onRunWebTextareaReplace: (find: String, replace: String) -> Unit,
    onCopyToClipboard: (text: String, banner: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val titles = listOf("PDF Studio", "Cetak Pro", "Pembaca", "Teks & Dev")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Studio Dokumen, PDF, Cetak & Utilitas Teks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "PDF Native • Cetak N-up & Margin • EPUB/CBZ/Markdown • Dekoder & Teks",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("docstudio_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup studio dokumen")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("docstudio_tab_$idx")
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> PdfStudioPanel(
                docState = docState,
                renderedBitmaps = renderedBitmaps,
                viewModel = viewModel,
                onPickPdfFile = onPickPdfFile,
                onExportPdfBytes = onExportPdfBytes
            )
            1 -> PrintProPanel(
                docState = docState,
                activeTitle = activeTitle,
                activeUrl = activeUrl,
                viewModel = viewModel,
                onDispatchPrintJob = onDispatchPrintJob,
                onSaveCleanArticlePdf = onSaveCleanArticlePdf,
                onSaveFullSingleLongPdf = onSaveFullSingleLongPdf
            )
            2 -> DocumentInspectorsPanel(
                docState = docState,
                comicBitmap = comicBitmap,
                viewModel = viewModel,
                onPickAnyDocument = onPickAnyDocument,
                onCopyText = onCopyToClipboard,
                onExportTextFile = onExportTextFile,
                onExportMarkdownPdf = onExportMarkdownPdf
            )
            else -> TextDevUtilitiesPanel(
                docState = docState,
                viewModel = viewModel,
                onRunWebCopyAction = onRunWebCopyAction,
                onRunWebTextareaReplace = onRunWebTextareaReplace,
                onCopyToClipboard = onCopyToClipboard
            )
        }
    }
}
