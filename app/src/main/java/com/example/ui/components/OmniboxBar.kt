package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.ContentPasteSearch
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiSearchState
import com.example.data.DefaultContainers
import com.example.data.HOME_URL
import com.example.data.OmniboxSuggestion
import com.example.data.SearchEngine
import com.example.data.SuggestionType
import com.example.data.TabItem
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess
import com.example.util.SmartOmniboxEngine

@Composable
fun OmniboxBar(
    activeTab: TabItem?,
    isFocused: Boolean,
    query: String,
    showFullUrl: Boolean,
    showBreadcrumbs: Boolean,
    searchEngines: List<SearchEngine>,
    suggestions: List<OmniboxSuggestion>,
    clipboardText: String,
    onFocusToggle: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: (String, Boolean) -> Unit,
    onSuggestionClick: (OmniboxSuggestion) -> Unit,
    onPasteAndGo: () -> Unit,
    onPasteAndSearch: () -> Unit,
    onToggleBreadcrumbs: () -> Unit,
    onBreadcrumbClick: (String) -> Unit,
    onReload: (Boolean) -> Unit,
    onStop: () -> Unit,
    onOpenAiQuick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val url = activeTab?.url ?: HOME_URL
    val container = DefaultContainers.byId(activeTab?.containerId ?: DefaultContainers.PERSONAL.id)
    val isSecure = url.startsWith("https://", ignoreCase = true)
    val urlParts = remember(url, showFullUrl) { SmartOmniboxEngine.splitUrlForDisplay(url, showFullUrl) }
    val breadcrumbs = remember(url) { SmartOmniboxEngine.buildBreadcrumbs(url) }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    // Container/security indicator pill
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { if (url != HOME_URL) onToggleBreadcrumbs() }
                            .testTag("omnibox_security_button")
                    ) {
                        when {
                            activeTab?.isIncognito == true -> Icon(
                                Icons.Outlined.VisibilityOff,
                                contentDescription = stringResource(R.string.label_incognito),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            isSecure -> Icon(
                                Icons.Filled.Lock,
                                contentDescription = "HTTPS",
                                tint = WbSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            url == HOME_URL -> Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            else -> Icon(
                                Icons.Filled.Public,
                                contentDescription = "HTTP",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Active container dot badge
                    if (activeTab != null && activeTab.containerId != DefaultContainers.PERSONAL.id && !activeTab.isIncognito) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(container.colorHex))
                        )
                        Spacer(Modifier.width(6.dp))
                    }

                    // Editable omnibox or domain-highlighted readout
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { if (!isFocused) onFocusToggle(true) }
                            .testTag("omnibox_input_area")
                    ) {
                        if (isFocused) {
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { onSubmit(query, false) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("omnibox_text_field"),
                                decorationBox = { inner ->
                                    if (query.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.hint_omnibox),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            )
                        } else if (url == HOME_URL) {
                            Text(
                                text = stringResource(R.string.hint_omnibox),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            // Domain Highlighting (anti-phishing)
                            val highlighted = buildAnnotatedString {
                                if (urlParts.scheme.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.sp
                                        )
                                    ) { append(urlParts.scheme) }
                                }
                                if (urlParts.subdomain.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.sp
                                        )
                                    ) { append(urlParts.subdomain) }
                                }
                                withStyle(
                                    SpanStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                ) { append(urlParts.host) }
                                if (urlParts.pathAndQuery.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.sp
                                        )
                                    ) { append(urlParts.pathAndQuery) }
                                }
                            }
                            Text(
                                text = highlighted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Trailing controls: clear / AI spark / reload-stop
                    if (isFocused) {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("omnibox_clear_button")
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_url),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { onFocusToggle(false) },
                            modifier = Modifier.testTag("omnibox_cancel_button")
                        ) {
                            Text("Batal", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        IconButton(
                            onClick = onOpenAiQuick,
                            modifier = Modifier.testTag("omnibox_ai_button")
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = stringResource(R.string.cd_ai_search),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (activeTab?.isLoading == true) {
                            IconButton(
                                onClick = onStop,
                                modifier = Modifier.testTag("omnibox_stop_button")
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_stop),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (url != HOME_URL) {
                            IconButton(
                                onClick = { onReload(false) },
                                modifier = Modifier.testTag("omnibox_reload_button")
                            ) {
                                Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.cd_reload),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Loading progress bar inside omnibox bottom edge
                if (activeTab?.isLoading == true && activeTab.progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { activeTab.progress / 100f },
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                }
            }
        }

        // Clickable URL Path Breadcrumbs
        AnimatedVisibility(
            visible = !isFocused && showBreadcrumbs && breadcrumbs.isNotEmpty(),
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp, start = 4.dp, end = 4.dp)
            ) {
                breadcrumbs.forEachIndexed { idx, seg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onBreadcrumbClick(seg.fullUrl) }
                    ) {
                        Text(
                            text = seg.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    if (idx < breadcrumbs.lastIndex) {
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Focused Omnibox Dropdown: Paste & Go/Search, Keywords, Autocomplete, Calculator, AI
        AnimatedVisibility(
            visible = isFocused,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    // Quick keyword chips + Paste & Go / Paste & Search
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        if (clipboardText.isNotBlank()) {
                            QuickPill(
                                label = "Tempel & Buka",
                                icon = Icons.Filled.ContentPasteGo,
                                onClick = onPasteAndGo,
                                tag = "paste_and_go_chip"
                            )
                            QuickPill(
                                label = "Tempel & Cari",
                                icon = Icons.Filled.ContentPasteSearch,
                                onClick = onPasteAndSearch,
                                tag = "paste_and_search_chip"
                            )
                        }
                        QuickPill(
                            label = "ai",
                            icon = Icons.Filled.AutoAwesome,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { onQueryChange("ai ") },
                            tag = "kw_ai_chip"
                        )
                        searchEngines.forEach { engine ->
                            QuickPill(
                                label = "${engine.keyword} · ${engine.name}",
                                icon = Icons.Filled.Search,
                                onClick = { onQueryChange("${engine.keyword} ") },
                                tag = "kw_${engine.keyword}_chip"
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(suggestions, key = { it.key }) { item ->
                            val icon = when (item.type) {
                                SuggestionType.CALC -> Icons.Filled.Calculate
                                SuggestionType.CONVERTER -> Icons.Filled.SwapHoriz
                                SuggestionType.AI_SEARCH -> Icons.Filled.AutoAwesome
                                SuggestionType.OPEN_TAB -> Icons.Filled.Tab
                                SuggestionType.BOOKMARK -> Icons.Filled.Bookmark
                                SuggestionType.HISTORY -> Icons.Filled.History
                                SuggestionType.SEARCH_ENGINE -> Icons.Filled.Search
                                SuggestionType.SEARCH_QUERY -> Icons.Filled.Search
                            }
                            val tint = when (item.type) {
                                SuggestionType.CALC, SuggestionType.CONVERTER -> WbSuccess
                                SuggestionType.AI_SEARCH -> MaterialTheme.colorScheme.secondary
                                SuggestionType.BOOKMARK -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onSuggestionClick(item) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = if (item.type == SuggestionType.CALC || item.type == SuggestionType.CONVERTER) {
                                            MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily)
                                        } else MaterialTheme.typography.bodyMedium,
                                        color = if (item.type == SuggestionType.AI_SEARCH) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AiGroundedAnswerCard(
    state: AiSearchState,
    onOpenSource: (String) -> Unit,
    onDismiss: () -> Unit,
    onRetry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state is AiSearchState.Idle) return

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Ringkasan Pencarian AI",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup ringkasan AI", modifier = Modifier.size(18.dp))
                }
            }

            when (state) {
                is AiSearchState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Mencari informasi terkini untuk \"${state.query}\"...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is AiSearchState.Streaming -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.heightIn(max = 180.dp)
                    )
                }
                is AiSearchState.Success -> {
                    Column(modifier = Modifier.heightIn(max = 220.dp)) {
                        Text(
                            text = state.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.sources.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                state.sources.take(5).forEach { src ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { onOpenSource(src.url) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = src.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.heightIn(max = 20.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is AiSearchState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { onRetry(state.query) }) {
                        Text("Coba lagi")
                    }
                }
                AiSearchState.Idle -> Unit
            }
        }
    }
}
