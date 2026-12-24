package com.example.webstd.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Javascript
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
import com.example.webstd.domain.WebStandardsUiState

@Composable
fun WebStandardsHubSheetContent(
    initialTab: Int = 0,
    webStdState: WebStandardsUiState,
    viewModel: WebStandardsViewModel,
    onRunComplianceSuite: () -> Unit,
    onRunJsBenchmark: () -> Unit,
    onPollCspViolations: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val titles = listOf("Uji Standar Web", "JS, Wasm & API", "Kebijakan Keamanan")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.Javascript, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Standar Web, Mesin JS & API Modern",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "ECMAScript/Wasm • Workers/OPFS • WebCodecs/QUIC • Sanitizer/CSP/COOP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("webstd_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup pusat standar web")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("webstd_tab_$idx")
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> WebStandardsCompliancePanel(
                state = webStdState,
                viewModel = viewModel,
                onRunComplianceSuite = onRunComplianceSuite,
                onRunJsBenchmark = onRunJsBenchmark,
                onPollCspViolations = onPollCspViolations
            )
            1 -> WebStandardsApisPanel(state = webStdState, viewModel = viewModel)
            else -> WebSecurityPoliciesPanel(state = webStdState, viewModel = viewModel)
        }
    }
}
