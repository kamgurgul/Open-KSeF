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

package com.kgurgul.openksef.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.kgurgul.openksef.common.UiText
import com.kgurgul.openksef.domain.model.InvoiceKind
import com.kgurgul.openksef.domain.model.InvoiceSummary
import com.kgurgul.openksef.domain.money.Money
import com.kgurgul.openksef.ui.components.FormFieldFocus
import com.kgurgul.openksef.ui.components.FormTextField
import com.kgurgul.openksef.ui.components.InvoiceCard
import com.kgurgul.openksef.ui.components.LoadingIndicator
import com.kgurgul.openksef.ui.components.formField
import com.kgurgul.openksef.ui.invoicedetail.InvoiceDetailScreen
import com.kgurgul.openksef.ui.invoicedetail.InvoiceDetailUiState
import com.kgurgul.openksef.ui.invoices.InvoiceListScreen
import com.kgurgul.openksef.ui.invoices.InvoiceListUiState
import com.kgurgul.openksef.ui.login.LoginScreen
import com.kgurgul.openksef.ui.login.LoginUiState
import com.kgurgul.openksef.ui.theme.OpenKsefTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What TalkBack and VoiceOver get from the screens. */
@OptIn(ExperimentalTestApi::class)
class ScreenReaderSemanticsTest {

    private val systemLocale = Locale.getDefault()

    @BeforeTest
    fun setup() {
        Locale.setDefault(Locale.ENGLISH)
    }

    @AfterTest
    fun tearDown() {
        Locale.setDefault(systemLocale)
    }

    @Test
    fun invoiceCard_isOneButtonReadInTheOrderOfImportance() = runComposeUiTest {
        var clicks = 0
        setContent { OpenKsefTheme { InvoiceCard(invoice = INVOICE, onClick = { clicks++ }) } }

        val node = onNode(hasClickAction()).fetchSemanticsNode()

        assertEquals(
            "FV/1/12/2026, Correction, 10.12.2026, Seller ACME, 5265877635, " +
                "Buyer Jan Kowalski, 6808208874, Gross 123,00 EUR, Net 100,00 EUR, " +
                "VAT 98,90 PLN, KSeF no. $KSEF_NUMBER",
            node.config[SemanticsProperties.ContentDescription].single(),
        )
        assertEquals(null, node.config.getOrNull(SemanticsProperties.Text))
        assertEquals(Role.Button, node.config[SemanticsProperties.Role])
        assertEquals("Open invoice", node.config[SemanticsActions.OnClick].label)

        onNode(hasClickAction()).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun loadingIndicator_announcesItself() = runComposeUiTest {
        setContent { OpenKsefTheme { LoadingIndicator() } }

        val node = onNodeWithContentDescription("Loading").fetchSemanticsNode()

        assertEquals(LiveRegionMode.Polite, node.config[SemanticsProperties.LiveRegion])
    }

    @Test
    fun formTextField_exposesItsOwnErrorMessage() = runComposeUiTest {
        setContent {
            OpenKsefTheme {
                FormTextField(
                    value = "123",
                    onValueChange = {},
                    label = "NIP",
                    error = UiText.Raw("Enter 10 digits"),
                    supportingText = "A hint",
                )
            }
        }

        val node = onNode(hasText("NIP")).fetchSemanticsNode()

        assertEquals("Enter 10 digits", node.config[SemanticsProperties.Error])
        onNodeWithText("A hint").assertDoesNotExist()
    }

    @Test
    fun formFieldFocus_movesFocusToTheRequestedField() = runComposeUiTest {
        val focus = FormFieldFocus()
        setContent {
            OpenKsefTheme {
                Column {
                    listOf("first", "second").forEach { field ->
                        FormTextField(
                            value = "",
                            onValueChange = {},
                            label = field,
                            modifier = Modifier.formField(focus, field),
                        )
                    }
                }
            }
        }

        runOnIdle { focus.request("second") }
        onNodeWithText("second").assertIsFocused()

        // A field the form doesn't show is ignored.
        runOnIdle { focus.request("missing") }
        onNodeWithText("second").assertIsFocused()
    }

    @Test
    fun invoiceList_hasHeadingAndStatefulFilterButton() = runComposeUiTest {
        setInvoiceList(InvoiceListUiState(dateFrom = "2026-12-01", dateTo = "2026-12-31"))

        onNode(isHeading() and hasText("Invoices")).assertExists()
        onNode(hasContentDescription("Send invoice") and hasClickAction()).assertExists()
        val filters = onNodeWithContentDescription("Date range")
        assertEquals("Collapsed", filters.stateDescription())
        assertEquals("Expand filters", filters.clickLabel())

        filters.performClick()

        assertEquals("Expanded", filters.stateDescription())
        assertEquals("Collapse filters", filters.clickLabel())
        onNodeWithContentDescription("Date from: 01.12.2026").assertExists()
        onNodeWithContentDescription("Date to: 31.12.2026").assertExists()
        onNodeWithText("Filter invoices").assertExists()
        onNodeWithText("Issued").assertIsSelected()
    }

    @Test
    fun invoiceList_failedPage_waitsForTheUserToRetry() = runComposeUiTest {
        var loadedPages = 0
        var retries = 0
        setInvoiceList(
            InvoiceListUiState(
                invoices = listOf(INVOICE),
                displayedInvoices = listOf(INVOICE),
                totalCount = 1,
                hasMore = true,
                isNextPageError = true,
            ),
            onLoadNextPage = { loadedPages++ },
            onRetryNextPageClick = { retries++ },
        )

        onNodeWithText("Retry").performClick()

        assertEquals(1, retries)
        assertEquals(0, loadedPages)
    }

    @Test
    fun invoiceList_filtered_countsTheShownInvoices() = runComposeUiTest {
        setInvoiceList(
            InvoiceListUiState(
                invoices = listOf(INVOICE, INVOICE.copy(ksefReferenceNumber = "other")),
                displayedInvoices = listOf(INVOICE),
                searchQuery = "acme",
                totalCount = 2,
                hasMore = true,
            )
        )

        onNodeWithText("1 invoice").assertExists()
    }

    @Test
    fun invoiceDetail_loadFailure_offersRetry() = runComposeUiTest {
        var retries = 0
        setContent {
            OpenKsefTheme {
                InvoiceDetailScreen(
                    uiState = InvoiceDetailUiState(ksefReferenceNumber = KSEF_NUMBER),
                    onNavigateBack = {},
                    onExportPdfClick = {},
                    onDownloadClick = {},
                    onRetryClick = { retries++ },
                    onRetryPdfClick = {},
                )
            }
        }

        onNode(isHeading() and hasText(KSEF_NUMBER)).assertExists()
        onNodeWithText("Failed to load invoice").assertExists()
        onNodeWithText("Retry").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun login_checkboxIsReadWithItsLabel() = runComposeUiTest {
        var remember: Boolean? = null
        setContent {
            OpenKsefTheme {
                LoginScreen(
                    uiState = LoginUiState(),
                    onNipChanged = {},
                    onTokenChanged = {},
                    onEnvironmentChanged = {},
                    onRememberChanged = { remember = it },
                    onRequireBiometricsChanged = {},
                    onLoginClick = {},
                    onUnlockClick = {},
                    onUseCredentialsClick = {},
                )
            }
        }

        val checkbox = onNodeWithText("Remember credentials")
        val config = checkbox.fetchSemanticsNode().config
        assertEquals(Role.Checkbox, config[SemanticsProperties.Role])
        assertEquals(ToggleableState.Off, config[SemanticsProperties.ToggleableState])

        checkbox.performClick()

        assertEquals(true, remember)
    }

    private fun ComposeUiTest.setInvoiceList(
        uiState: InvoiceListUiState,
        onLoadNextPage: () -> Unit = {},
        onRetryNextPageClick: () -> Unit = {},
    ) {
        setContent {
            OpenKsefTheme {
                InvoiceListScreen(
                    uiState = uiState,
                    onInvoiceClick = {},
                    onSendInvoiceClick = {},
                    onSettingsClick = {},
                    onRefreshClick = {},
                    onSubjectTypeChanged = {},
                    onDateFromChanged = {},
                    onDateToChanged = {},
                    onSearchQueryChanged = {},
                    onLoadNextPage = onLoadNextPage,
                    onRetryNextPageClick = onRetryNextPageClick,
                )
            }
        }
    }

    private fun SemanticsNodeInteraction.stateDescription(): String =
        fetchSemanticsNode().config[SemanticsProperties.StateDescription]

    private fun SemanticsNodeInteraction.clickLabel(): String? =
        fetchSemanticsNode().config[SemanticsActions.OnClick].label

    private companion object {
        const val KSEF_NUMBER = "5265877635-20261210-000000000000-A1"

        val INVOICE =
            InvoiceSummary(
                ksefReferenceNumber = KSEF_NUMBER,
                invoiceNumber = "FV/1/12/2026",
                invoicingDate = "2026-12-10T00:00:00Z",
                issueDate = "2026-12-10",
                sellerNip = "5265877635",
                sellerName = "ACME",
                buyerNip = "6808208874",
                buyerName = "Jan Kowalski",
                net = Money.fromMajorUnits(100),
                vat = Money.fromMajorUnits(98, 90),
                gross = Money.fromMajorUnits(123),
                currency = "EUR",
                kind = InvoiceKind.CORRECTION,
            )
    }
}
