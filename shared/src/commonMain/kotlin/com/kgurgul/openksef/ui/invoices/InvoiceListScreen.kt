/*
 * Copyright KG Soft
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.kgurgul.openksef.ui.invoices

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgurgul.openksef.common.ObserveAsEvents
import com.kgurgul.openksef.common.PlatformVerticalScrollbar
import com.kgurgul.openksef.common.asString
import com.kgurgul.openksef.common.isPullToRefreshEnabled
import com.kgurgul.openksef.domain.date.DateFormatter
import com.kgurgul.openksef.domain.model.InvoiceSubjectType
import com.kgurgul.openksef.ui.components.InvoiceCard
import com.kgurgul.openksef.ui.components.InvoiceCardContentPadding
import com.kgurgul.openksef.ui.components.appTopAppBarColors
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.action_cancel
import openksef.shared.generated.resources.action_clear_filter
import openksef.shared.generated.resources.action_collapse_filters
import openksef.shared.generated.resources.action_expand_filters
import openksef.shared.generated.resources.action_ok
import openksef.shared.generated.resources.action_refresh
import openksef.shared.generated.resources.action_send_invoice
import openksef.shared.generated.resources.action_settings
import openksef.shared.generated.resources.invoices_count
import openksef.shared.generated.resources.invoices_date_range
import openksef.shared.generated.resources.invoices_empty_description
import openksef.shared.generated.resources.invoices_empty_filtered_description
import openksef.shared.generated.resources.invoices_empty_filtered_title
import openksef.shared.generated.resources.invoices_empty_title
import openksef.shared.generated.resources.invoices_filter_placeholder
import openksef.shared.generated.resources.invoices_tab_issued
import openksef.shared.generated.resources.invoices_tab_received
import openksef.shared.generated.resources.invoices_title
import openksef.shared.generated.resources.invoices_truncated
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun InvoiceListScreen(
    viewModel: InvoiceListViewModel,
    onInvoiceClick: (String) -> Unit,
    onSendInvoiceClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingError by remember { mutableStateOf<com.kgurgul.openksef.common.UiText?>(null) }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is InvoiceListEvent.ShowError -> pendingError = event.message
        }
    }
    val errorMessage = pendingError?.asString()
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            pendingError = null
        }
    }

    InvoiceListScreen(
        uiState = uiState,
        onInvoiceClick = onInvoiceClick,
        onSendInvoiceClick = onSendInvoiceClick,
        onSettingsClick = onSettingsClick,
        onRefreshClick = viewModel::onRefreshClicked,
        onSubjectTypeChanged = viewModel::onSubjectTypeChanged,
        onDateFromChanged = viewModel::onDateFromChanged,
        onDateToChanged = viewModel::onDateToChanged,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onLoadNextPage = viewModel::onLoadNextPage,
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceListScreen(
    uiState: InvoiceListUiState,
    onInvoiceClick: (String) -> Unit,
    onSendInvoiceClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSubjectTypeChanged: (InvoiceSubjectType) -> Unit,
    onDateFromChanged: (String) -> Unit,
    onDateToChanged: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onLoadNextPage: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val listState = rememberLazyListState()
    var showDateFromPicker by remember { mutableStateOf(false) }
    var showDateToPicker by remember { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }

    // Request the next page when the end of the list gets close. The state is keyed on the values
    // read from uiState, otherwise the derived state would keep using the first snapshot.
    val displayedCount = uiState.displayedInvoices.size
    // Paging is paused while the local filter is active: a short filtered list would otherwise
    // pull every remaining page and exhaust the (low) KSeF limit of metadata queries.
    val canLoadMore = uiState.canLoadMore && !uiState.isLoading && uiState.searchQuery.isBlank()
    val shouldLoadMore by
        remember(displayedCount, canLoadMore) {
            derivedStateOf {
                val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                canLoadMore &&
                    lastVisibleItem >= displayedCount + LIST_HEADER_ITEMS - LOAD_MORE_THRESHOLD
            }
        }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadNextPage()
        }
    }

    if (showDateFromPicker) {
        val datePickerState =
            rememberDatePickerState(initialSelectedDateMillis = uiState.dateFrom.toEpochMillis())
        DatePickerDialog(
            onDismissRequest = { showDateFromPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateFromChanged(millis.toLocalDateString())
                        }
                        showDateFromPicker = false
                    }
                ) {
                    Text(stringResource(Res.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateFromPicker = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDateToPicker) {
        val datePickerState =
            rememberDatePickerState(initialSelectedDateMillis = uiState.dateTo.toEpochMillis())
        DatePickerDialog(
            onDismissRequest = { showDateToPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateToChanged(millis.toLocalDateString())
                        }
                        showDateToPicker = false
                    }
                ) {
                    Text(stringResource(Res.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateToPicker = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // The list scrolls under the header, which then shows where it ends.
    val isListScrolled by remember { derivedStateOf { listState.canScrollBackward } }

    Scaffold(
        topBar = {
            InvoiceListHeader(
                uiState = uiState,
                isListScrolled = isListScrolled,
                filtersExpanded = filtersExpanded,
                onFiltersExpandedChange = { filtersExpanded = it },
                onRefreshClick = onRefreshClick,
                onSettingsClick = onSettingsClick,
                onSubjectTypeChanged = onSubjectTypeChanged,
                onDateFromClick = { showDateFromPicker = true },
                onDateToClick = { showDateToPicker = true },
                onSearchQueryChanged = onSearchQueryChanged,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onSendInvoiceClick) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(Res.string.action_send_invoice),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .padding(
                        top = padding.calculateTopPadding(),
                        start = padding.calculateStartPadding(LocalLayoutDirection.current),
                        end = padding.calculateEndPadding(LocalLayoutDirection.current),
                    )
        ) {
            if (uiState.isLoading && uiState.invoices.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.displayedInvoices.isEmpty()) {
                val isFiltered = uiState.searchQuery.isNotBlank() && uiState.invoices.isNotEmpty()
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text =
                                if (isFiltered) {
                                    stringResource(Res.string.invoices_empty_filtered_title)
                                } else {
                                    stringResource(Res.string.invoices_empty_title)
                                },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text =
                                if (isFiltered) {
                                    stringResource(
                                        Res.string.invoices_empty_filtered_description,
                                        uiState.searchQuery,
                                    )
                                } else {
                                    stringResource(Res.string.invoices_empty_description)
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefreshClick,
                    enabled = isPullToRefreshEnabled,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                start = ListHorizontalPadding,
                                top = 12.dp,
                                end = ListHorizontalPadding,
                                bottom = padding.calculateBottomPadding() + 88.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "count") {
                            val countText =
                                if (uiState.hasMore) {
                                    "${uiState.totalCount}+"
                                } else {
                                    uiState.totalCount.toString()
                                }
                            Text(
                                text =
                                    pluralStringResource(
                                        Res.plurals.invoices_count,
                                        uiState.totalCount,
                                        countText,
                                    ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = InvoiceCardContentPadding),
                            )
                        }
                        items(
                            items = uiState.displayedInvoices,
                            key = { it.ksefReferenceNumber },
                        ) { invoice ->
                            InvoiceCard(
                                invoice = invoice,
                                onClick = { onInvoiceClick(invoice.ksefReferenceNumber) },
                            )
                        }

                        if (uiState.isTruncated && uiState.hasMore) {
                            item(key = "truncated") {
                                Text(
                                    text = stringResource(Res.string.invoices_truncated),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                )
                            }
                        }

                        if (uiState.isLoading && !uiState.isRefreshing) {
                            item(key = "loading") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }
                    PlatformVerticalScrollbar(listState)
                }
            }
        }
    }
}

/**
 * The top bar, the tabs and the date filter as one block on the surface, the status bar included.
 * While the list is scrolled under it, the header takes the container color and shows its bottom
 * edge, so the invoices pass under a clean edge instead of being cut off mid-screen.
 */
@Composable
private fun InvoiceListHeader(
    uiState: InvoiceListUiState,
    isListScrolled: Boolean,
    filtersExpanded: Boolean,
    onFiltersExpandedChange: (Boolean) -> Unit,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSubjectTypeChanged: (InvoiceSubjectType) -> Unit,
    onDateFromClick: () -> Unit,
    onDateToClick: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
) {
    val containerColor by
        animateColorAsState(
            targetValue =
                if (isListScrolled) {
                    MaterialTheme.colorScheme.surfaceContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
            label = "headerContainerColor",
        )
    val edgeAlpha by
        animateFloatAsState(targetValue = if (isListScrolled) 1f else 0f, label = "headerEdge")

    Surface(color = containerColor) {
        Column {
            TopAppBar(
                title = { Text(stringResource(Res.string.invoices_title)) },
                actions = {
                    IconButton(onClick = onRefreshClick) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(Res.string.action_refresh),
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(Res.string.action_settings),
                        )
                    }
                },
                // The header surface draws the background, so the bar's color animates with it.
                colors =
                    appTopAppBarColors()
                        .copy(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                        ),
            )
            Column(
                modifier =
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    )
            ) {
                InvoiceFilterBar(
                    subjectType = uiState.subjectType,
                    dateFrom = uiState.dateFrom,
                    dateTo = uiState.dateTo,
                    datesExpanded = filtersExpanded,
                    onSubjectTypeChanged = onSubjectTypeChanged,
                    onDatesExpandedChange = onFiltersExpandedChange,
                )
                AnimatedVisibility(visible = filtersExpanded) {
                    DateFilterFields(
                        uiState = uiState,
                        onDateFromClick = onDateFromClick,
                        onDateToClick = onDateToClick,
                        onSearchQueryChanged = onSearchQueryChanged,
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.alpha(edgeAlpha),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}

/** Which invoices the list shows, in the order of the segmented button. */
private val SUBJECT_TYPES =
    listOf(
        InvoiceSubjectType.ISSUED to Res.string.invoices_tab_issued,
        InvoiceSubjectType.RECEIVED to Res.string.invoices_tab_received,
    )

/**
 * The invoice choice, a segmented button with its selected side filled and checked, and the date
 * range, which expands to the date pickers and the search. They share one line when they fit and
 * wrap otherwise, e.g. with a larger font; every line is centered.
 */
@Composable
private fun InvoiceFilterBar(
    subjectType: InvoiceSubjectType,
    dateFrom: String,
    dateTo: String,
    datesExpanded: Boolean,
    onSubjectTypeChanged: (InvoiceSubjectType) -> Unit,
    onDatesExpandedChange: (Boolean) -> Unit,
) {
    FlowRow(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = ListHorizontalPadding)
                .padding(top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        SingleChoiceSegmentedButtonRow {
            SUBJECT_TYPES.forEachIndexed { index, (type, label) ->
                SegmentedButton(
                    selected = subjectType == type,
                    onClick = { onSubjectTypeChanged(type) },
                    shape =
                        SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = SUBJECT_TYPES.size,
                        ),
                    colors =
                        SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                ) {
                    Text(stringResource(label), maxLines = 1)
                }
            }
        }
        val currentYear = remember {
            Clock.System.todayIn(TimeZoneContext.System.currentTimeZone()).year
        }
        OutlinedButton(
            onClick = { onDatesExpandedChange(!datesExpanded) },
            contentPadding = PaddingValues(start = 12.dp, end = 8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Icon(
                Icons.Default.DateRange,
                contentDescription = stringResource(Res.string.invoices_date_range),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = DateFormatter.formatRange(dateFrom, dateTo, currentYear),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector =
                    if (datesExpanded) {
                        Icons.Default.KeyboardArrowUp
                    } else {
                        Icons.Default.KeyboardArrowDown
                    },
                contentDescription =
                    stringResource(
                        if (datesExpanded) {
                            Res.string.action_collapse_filters
                        } else {
                            Res.string.action_expand_filters
                        }
                    ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** The date pickers and the search through the loaded invoices, under the invoice choice. */
@Composable
private fun DateFilterFields(
    uiState: InvoiceListUiState,
    onDateFromClick: () -> Unit,
    onDateToClick: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(start = ListHorizontalPadding, end = ListHorizontalPadding, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onDateFromClick,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    DateFormatter.format(uiState.dateFrom),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(" — ", modifier = Modifier.padding(horizontal = 4.dp))
            OutlinedButton(
                onClick = onDateToClick,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    DateFormatter.format(uiState.dateTo),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(stringResource(Res.string.invoices_filter_placeholder))
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = stringResource(Res.string.action_clear_filter),
                        )
                    }
                }
            },
            singleLine = true,
        )
    }
}

/** Space between the screen edges and the invoice cards. */
private val ListHorizontalPadding = 16.dp

/** Items the list shows above the invoices: the invoice count. */
private const val LIST_HEADER_ITEMS = 1

/** The next page is requested when this many items (or fewer) remain below the viewport. */
private const val LOAD_MORE_THRESHOLD = 10

private fun String.toEpochMillis(): Long? = runCatching {
    LocalDate.parse(this).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
}
    .getOrNull()

private fun Long.toLocalDateString(): String =
    Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date.toString()
