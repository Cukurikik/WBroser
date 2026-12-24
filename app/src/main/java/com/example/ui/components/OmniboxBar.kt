package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.ContentPasteSearch
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.omniboxpro.domain.OmniboxProEngine
import com.example.omniboxpro.domain.OmniboxProUiState
import com.example.omniboxpro.domain.SecurityBadgeLevel
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess
import com.example.util.SmartOmniboxEngine

@OptIn(ExperimentalFoundationApi::class)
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
    modifier: Modifier = Modifier,
    proState: OmniboxProUiState? = null,
    isBookmarked: Boolean = false,
    onSelectEngine: (String) -> Unit = {},
    onRemoveSearchHistoryItem: (String) -> Unit = {},
    onClearSearchHistory: () -> Unit = {},
    onSeparateSearchQueryChange: (String) -> Unit = {},
    onSeparateSearchSubmit: (String) -> Unit = {},
    onToggleBookmark: () -> Unit = {},
    onOpenQr: () -> Unit = {},
    onOpenOmniboxHub: () -> Unit = {},
    onOpenTranslate: () -> Unit = {},
    onOpenPasswords: () -> Unit = {},
    onGoHome: () -> Unit = {},
    tabCount: Int = 1,
    onOpenTabSwitcher: () -> Unit = {},
    onOpenMenu: () -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }
    var engineMenuExpanded by remember { mutableStateOf(false) }
    val url = activeTab?.url ?: HOME_URL
    val container = DefaultContainers.byId(activeTab?.containerId ?: DefaultContainers.PERSONAL.id)
    val isSecure = url.startsWith("https://", ignoreCase = true)
    val effectiveFullUrl = if (proState != null) !proState.settings.stripProtocolDisplay || showFullUrl else showFullUrl
    val urlParts = remember(url, effectiveFullUrl) { SmartOmniboxEngine.splitUrlForDisplay(url, effectiveFullUrl) }
    val breadcrumbs = remember(url) { SmartOmniboxEngine.buildBreadcrumbs(url) }
    val securityBadge = remember(url, proState?.mixedContentBlockedOnPage) {
        OmniboxProEngine.computeSecurityBadge(url, proState?.mixedContentBlockedOnPage == true)
    }
    val isPunycode = remember(url) { OmniboxProEngine.isPunycodeOrNonAsciiHost(url) }
    val highlightedTerm = remember(url, proState?.engines, proState?.settings?.showSearchTermHighlight) {
        if (proState?.settings?.showSearchTermHighlight == true) {
            OmniboxProEngine.extractSearchTermIfMatches(url, proState.engines)
        } else null
    }
    val activeEngine = proState?.let { ps ->
        ps.engines.firstOrNull { it.id == ps.selectedEngineId } ?: ps.engines.firstOrNull { it.isDefault }
    }
    val isReadOnly = proState?.settings?.readOnlyLockMode == true

    LaunchedEffect(isFocused) {
        if (isFocused && !isReadOnly) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Screen 03 In-Browser Top Row: Home + Address Capsule + Tab Counter + Menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!isFocused && url != HOME_URL) {
                IconButton(
                    onClick = onGoHome,
                    modifier = Modifier.testTag("omnibox_home_button")
                ) {
                    Icon(
                        Icons.Filled.Home,
                        contentDescription = "Beranda",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            // Floating Architectural Address Capsule
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isFocused) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = if (isFocused) 3.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = if (isFocused) 1.2.dp else 0.85.dp,
                        color = if (isFocused) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(24.dp)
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
                    // Security / Incognito indicator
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
                                modifier = Modifier.size(16.dp)
                            )
                            isSecure -> Icon(
                                Icons.Filled.Lock,
                                contentDescription = "HTTPS",
                                tint = WbSuccess,
                                modifier = Modifier.size(14.dp)
                            )
                            url == HOME_URL -> Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            else -> Icon(
                                Icons.Filled.Public,
                                contentDescription = "HTTP",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // Active container dot
                    if (activeTab != null && activeTab.containerId != DefaultContainers.PERSONAL.id && !activeTab.isIncognito) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(container.colorHex))
                        )
                        Spacer(Modifier.width(6.dp))
                    }

                    // Multi-Engine selector badge
                    if (activeEngine != null && (isFocused || url == HOME_URL)) {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(
                                        0.6.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { engineMenuExpanded = true }
                                    .testTag("omnibox_engine_selector")
                            ) {
                                Text(
                                    text = activeEngine.iconBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = engineMenuExpanded,
                                onDismissRequest = { engineMenuExpanded = false }
                            ) {
                                proState.engines.forEach { eng ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${eng.name} (${eng.bangKeyword})", maxLines = 1)
                                        },
                                        onClick = {
                                            onSelectEngine(eng.id)
                                            engineMenuExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                                DropdownMenuItem(
                                    text = { Text("Kelola Mesin Pencari", color = MaterialTheme.colorScheme.secondary) },
                                    onClick = {
                                        engineMenuExpanded = false
                                        onOpenOmniboxHub()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                    }

                    // Security state label & Punycode warning
                    if (!isFocused && url != HOME_URL && (isPunycode || proState?.settings?.showSecurityLabel == true)) {
                        val badgeColor = when (securityBadge.level) {
                            SecurityBadgeLevel.SECURE -> WbSuccess
                            SecurityBadgeLevel.WARNING_EXPIRY, SecurityBadgeLevel.INSECURE -> MaterialTheme.colorScheme.error
                            SecurityBadgeLevel.LOCAL_FILE, SecurityBadgeLevel.INTERNAL -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = if (isPunycode) "IDN" else securityBadge.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isPunycode) MaterialTheme.colorScheme.error else badgeColor,
                            maxLines = 1,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }

                    // Editable input or precision domain readout
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .combinedClickable(
                                onClick = { if (!isFocused && !isReadOnly) onFocusToggle(true) },
                                onLongClick = { if (isFocused && !isReadOnly) onPasteAndGo() }
                            )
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
                        } else if (!highlightedTerm.isNullOrBlank()) {
                            Text(
                                text = highlightedTerm,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            val highlighted = buildAnnotatedString {
                                if (urlParts.scheme.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.sp
                                        )
                                    ) { append(urlParts.scheme) }
                                }
                                if (urlParts.subdomain.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.sp
                                        )
                                    ) { append(urlParts.subdomain) }
                                }
                                withStyle(
                                    SpanStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                ) { append(urlParts.host) }
                                if (urlParts.pathAndQuery.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f),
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

                    // Trailing minimalist actions
                    if (isFocused) {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("omnibox_clear_button")
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_url),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { onFocusToggle(false) },
                            modifier = Modifier.testTag("omnibox_cancel_button")
                        ) {
                            Text(
                                "Batal",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        if (proState?.settings?.showCameraMicActivePill == true && proState.activeCameraMicIndicator) {
                            Icon(
                                Icons.Filled.Videocam,
                                contentDescription = "Kamera atau mikrofon aktif",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(end = 4.dp).size(15.dp)
                            )
                        }
                        if (proState?.settings?.showPopupBlockedIcon == true && proState.blockedPopupCountOnPage > 0) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = "Pop-up diblokir",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(end = 4.dp).size(15.dp)
                            )
                        }
                        if (url != HOME_URL) {
                            if (activeTab != null && activeTab.pageZoomPercent != 100) {
                                Text(
                                    "${activeTab.pageZoomPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("omnibox_bookmark_star_button")
                            ) {
                                Icon(
                                    if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Tandai bookmark",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenAiQuick,
                            modifier = Modifier.testTag("omnibox_ai_button")
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = stringResource(R.string.cd_ai_search),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(17.dp)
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
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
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
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // Hairline progress indicator inside capsule bottom edge
                if (activeTab?.isLoading == true && activeTab.progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { activeTab.progress / 100f },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }
            }
        }
            if (!isFocused && url != HOME_URL) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenTabSwitcher)
                        .testTag("omnibox_tab_badge_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                RoundedCornerShape(6.dp)
                            )
                    ) {
                        Text(
                            text = if (tabCount > 99) "99+" else tabCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("omnibox_dock_menu_button")
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Alat & Fitur Browser",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Restrained utility strip (only shown when meaningful icons enabled)
        if (!isFocused && url != HOME_URL && proState != null &&
            (proState.settings.showTranslateIcon || proState.settings.showPasswordKeyIcon || proState.pwaInstallableOnPage)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp, start = 4.dp, end = 4.dp)
            ) {
                if (proState.settings.showPwaInstallIcon && proState.pwaInstallableOnPage) {
                    QuietUtilityChip("Pasang Aplikasi", Icons.Filled.InstallMobile, onOpenOmniboxHub, "omnibox_pwa_pill")
                }
                if (proState.settings.showTranslateIcon) {
                    QuietUtilityChip("Terjemah", Icons.Filled.Translate, onOpenTranslate, "omnibox_translate_pill")
                }
                if (proState.settings.showPasswordKeyIcon) {
                    QuietUtilityChip("Sandi", Icons.Filled.Key, onOpenPasswords, "omnibox_key_pill")
                }
                QuietUtilityChip("QR", Icons.Filled.QrCode2, onOpenQr, "omnibox_qr_pill")
            }
        }

        // Optional Separate Search Bar
        if (proState?.settings?.separateSearchBar == true) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .testTag("separate_search_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = proState.separateSearchQuery,
                        onValueChange = onSeparateSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (proState.separateSearchQuery.isNotBlank()) {
                                    onSeparateSearchSubmit(proState.separateSearchQuery)
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("separate_search_input"),
                        decorationBox = { inner ->
                            if (proState.separateSearchQuery.isEmpty()) {
                                Text(
                                    "Cari di ${activeEngine?.name ?: "mesin pencari"}...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    )
                    if (proState.separateSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSeparateSearchQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Bersihkan pencarian", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Breadcrumbs strip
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
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .clickable { onBreadcrumbClick(seg.fullUrl) }
                    ) {
                        Text(
                            text = seg.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    if (idx < breadcrumbs.lastIndex) {
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // Focused Omnibox Dropdown
        AnimatedVisibility(
            visible = isFocused,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .border(
                        0.8.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        if (clipboardText.isNotBlank()) {
                            QuietUtilityChip("Tempel & Buka", Icons.Filled.ContentPasteGo, onPasteAndGo, "paste_and_go_chip")
                            QuietUtilityChip("Tempel & Cari", Icons.Filled.ContentPasteSearch, onPasteAndSearch, "paste_and_search_chip")
                        }
                        QuietUtilityChip(
                            label = "ai",
                            icon = Icons.Filled.AutoAwesome,
                            onClick = { onQueryChange("ai ") },
                            tag = "kw_ai_chip",
                            accent = MaterialTheme.colorScheme.secondary
                        )
                        searchEngines.forEach { engine ->
                            QuietUtilityChip(
                                label = "${engine.keyword} · ${engine.name}",
                                icon = Icons.Filled.Search,
                                onClick = { onQueryChange("${engine.keyword} ") },
                                tag = "kw_${engine.keyword}_chip"
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(top = 4.dp),
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 264.dp)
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
                                SuggestionType.BOOKMARK -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clickable { onSuggestionClick(item) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                                }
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
                                if (item.key.startsWith("sh_")) {
                                    IconButton(
                                        onClick = { onRemoveSearchHistoryItem(item.title) },
                                        modifier = Modifier.testTag("remove_history_item_${item.key}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Hapus saran",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (suggestions.any { it.key.startsWith("sh_") }) {
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                        ) {
                            TextButton(
                                onClick = onClearSearchHistory,
                                modifier = Modifier.testTag("omnibox_clear_history_footer")
                            ) {
                                Text(
                                    "Bersihkan Riwayat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuietUtilityChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String,
    accent: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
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
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "RINGKASAN AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Tutup ringkasan AI",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            when (state) {
                is AiSearchState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Merangkum hasil untuk \"${state.query}\"...",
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
                            Spacer(Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                state.sources.take(5).forEach { src ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .border(
                                                0.6.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(999.dp)
                                            )
                                            .clickable { onOpenSource(src.url) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = src.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.heightIn(max = 20.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(11.dp)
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
