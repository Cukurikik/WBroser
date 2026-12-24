package com.example.extensions.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.HistoryEntry
import com.example.data.TabItem
import com.example.extensions.domain.AiSettings
import com.example.extensions.domain.ExtensionRecord
import com.example.extensions.domain.NativePluginTool

@Composable
fun ExtensionsHubSheetContent(
    state: ExtensionsUiState,
    activeTab: TabItem?,
    allTabs: List<TabItem>,
    history: List<HistoryEntry>,
    workspaceNames: List<String>,
    initialTab: Int = 0,
    onToggleExtension: (String) -> Unit,
    onUpdateExtension: (ExtensionRecord) -> Unit,
    onRollbackExtension: (String) -> Unit,
    onPromoteSandbox: (String) -> Unit,
    onTogglePauseAll: () -> Unit,
    onToggleTelemetryBlocker: () -> Unit,
    onAutoUpdate: () -> Unit,
    onPickSideloadFile: () -> Unit,
    onExportExtensionsBackup: () -> Unit,
    onImportExtensionsBackup: (String) -> Unit,
    onToggleUserscript: (String) -> Unit,
    onSaveUserscript: (String?, String, String, String) -> Unit,
    onDeleteUserscript: (String) -> Unit,
    onTestUserscript: (String) -> Unit,
    onUpdateAiSettings: ((AiSettings) -> AiSettings) -> Unit,
    onRunAiWithPageContext: (String, String) -> Unit,
    onAskAiCustom: (String) -> Unit,
    onOrganizeTabsAi: () -> Unit,
    onShortenTabTitlesAi: () -> Unit,
    onGenerateFlashcardsAi: () -> Unit,
    onHighlightTakeawaysAi: () -> Unit,
    onSearchNaturalHistoryAi: (String) -> Unit,
    onVisualLensActiveScreen: (String) -> Unit,
    onPickImageForAi: (String) -> Unit,
    onExtractTableCsv: () -> Unit,
    onApplyRegexToFind: (String) -> Unit,
    onSpeakPodcast: (String) -> Unit,
    onVoiceInputAi: () -> Unit,
    onAddPromptTemplate: (String, String, String) -> Unit,
    onClearAiChat: () -> Unit,
    onAutoScrollPage: (Int) -> Unit,
    onOpenPluginTool: (NativePluginTool) -> Unit,
    onRefreshWeather: () -> Unit,
    onTogglePomodoro: () -> Unit
) {
    var tabIdx by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = buildList {
        add("Ekstensi")
        add("Userscript")
        if (!state.aiSettings.zeroAiMode) add("AI Studio")
        add("Plugin")
    }
    val safeIdx = tabIdx.coerceIn(0, tabs.lastIndex)

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        TabRow(selectedTabIndex = safeIdx) {
            tabs.forEachIndexed { idx, title ->
                val label = if (idx == 0 && state.activeExtensionsCount > 0) "$title (${state.activeExtensionsCount})" else title
                Tab(selected = safeIdx == idx, onClick = { tabIdx = idx }, text = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) })
            }
        }
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (tabs[safeIdx]) {
                "Ekstensi" -> ExtensionsManagerTab(
                    state = state,
                    workspaces = workspaceNames,
                    onToggleExtension = onToggleExtension,
                    onUpdateExtension = onUpdateExtension,
                    onRollbackExtension = onRollbackExtension,
                    onPromoteSandbox = onPromoteSandbox,
                    onTogglePauseAll = onTogglePauseAll,
                    onToggleTelemetryBlocker = onToggleTelemetryBlocker,
                    onAutoUpdate = onAutoUpdate,
                    onPickSideloadFile = onPickSideloadFile,
                    onExportBackup = onExportExtensionsBackup,
                    onImportBackup = onImportExtensionsBackup
                )
                "Userscript" -> UserscriptsManagerTab(
                    scripts = state.userscripts,
                    onToggle = onToggleUserscript,
                    onSave = onSaveUserscript,
                    onDelete = onDeleteUserscript,
                    onTestOnActiveTab = onTestUserscript
                )
                "AI Studio" -> AiAssistantTab(
                    state = state,
                    activeTab = activeTab,
                    allTabs = allTabs,
                    history = history,
                    onUpdateAiSettings = onUpdateAiSettings,
                    onRunPromptWithPageContext = onRunAiWithPageContext,
                    onAskMultiTabOrCustom = onAskAiCustom,
                    onOrganizeTabs = onOrganizeTabsAi,
                    onShortenTabTitles = onShortenTabTitlesAi,
                    onGenerateFlashcards = onGenerateFlashcardsAi,
                    onHighlightKeyTakeaways = onHighlightTakeawaysAi,
                    onSearchNaturalHistory = onSearchNaturalHistoryAi,
                    onVisualLensActiveScreen = onVisualLensActiveScreen,
                    onPickImageForAi = onPickImageForAi,
                    onExtractTableCsv = onExtractTableCsv,
                    onApplyGeneratedRegexToFind = onApplyRegexToFind,
                    onSpeakPodcast = onSpeakPodcast,
                    onVoiceInput = onVoiceInputAi,
                    onAddPromptTemplate = onAddPromptTemplate,
                    onClearChat = onClearAiChat,
                    onAutoScrollPage = onAutoScrollPage
                )
                "Plugin" -> NativePluginsTab(
                    state = state,
                    onOpenTool = onOpenPluginTool,
                    onRefreshWeather = onRefreshWeather,
                    onTogglePomodoro = onTogglePomodoro
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
