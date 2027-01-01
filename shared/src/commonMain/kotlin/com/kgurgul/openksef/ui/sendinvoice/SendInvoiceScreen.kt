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

package com.kgurgul.openksef.ui.sendinvoice

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgurgul.openksef.common.ObserveAsEvents
import com.kgurgul.openksef.common.UiText
import com.kgurgul.openksef.common.asString
import com.kgurgul.openksef.domain.invoice.BuyerIdType
import com.kgurgul.openksef.domain.invoice.EuVat
import com.kgurgul.openksef.domain.invoice.InvoiceNumberSuggestion
import com.kgurgul.openksef.domain.invoice.InvoiceTemplate
import com.kgurgul.openksef.domain.invoice.PaymentMethod
import com.kgurgul.openksef.domain.invoice.PaymentTerm
import com.kgurgul.openksef.domain.invoice.VatRate
import com.kgurgul.openksef.domain.money.Money
import com.kgurgul.openksef.ui.components.BackNavigationIconButton
import com.kgurgul.openksef.ui.components.BottomActionBar
import com.kgurgul.openksef.ui.components.DateField
import com.kgurgul.openksef.ui.components.FieldRow
import com.kgurgul.openksef.ui.components.FormFieldFocus
import com.kgurgul.openksef.ui.components.FormTextField
import com.kgurgul.openksef.ui.components.LoadingOverlay
import com.kgurgul.openksef.ui.components.PrimaryTopAppBar
import com.kgurgul.openksef.ui.components.SectionHeader
import com.kgurgul.openksef.ui.components.SegmentLabel
import com.kgurgul.openksef.ui.components.errorSemantics
import com.kgurgul.openksef.ui.components.formField
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.action_cancel
import openksef.shared.generated.resources.action_ok
import openksef.shared.generated.resources.address_hint
import openksef.shared.generated.resources.amount_pln
import openksef.shared.generated.resources.bank_account_number
import openksef.shared.generated.resources.bank_name
import openksef.shared.generated.resources.bank_swift
import openksef.shared.generated.resources.login_nip_label
import openksef.shared.generated.resources.payment_method_card
import openksef.shared.generated.resources.payment_method_cash
import openksef.shared.generated.resources.payment_method_cheque
import openksef.shared.generated.resources.payment_method_credit
import openksef.shared.generated.resources.payment_method_mobile
import openksef.shared.generated.resources.payment_method_transfer
import openksef.shared.generated.resources.payment_method_voucher
import openksef.shared.generated.resources.payment_status_paid
import openksef.shared.generated.resources.payment_status_partially_paid
import openksef.shared.generated.resources.payment_status_unpaid
import openksef.shared.generated.resources.place_of_issue
import openksef.shared.generated.resources.regon
import openksef.shared.generated.resources.send_invoice_add_item
import openksef.shared.generated.resources.send_invoice_address
import openksef.shared.generated.resources.send_invoice_buyer
import openksef.shared.generated.resources.send_invoice_buyer_country
import openksef.shared.generated.resources.send_invoice_buyer_eu_vat
import openksef.shared.generated.resources.send_invoice_buyer_type_eu
import openksef.shared.generated.resources.send_invoice_buyer_type_nip
import openksef.shared.generated.resources.send_invoice_delete_template
import openksef.shared.generated.resources.send_invoice_description
import openksef.shared.generated.resources.send_invoice_details
import openksef.shared.generated.resources.send_invoice_due_date
import openksef.shared.generated.resources.send_invoice_gross_value
import openksef.shared.generated.resources.send_invoice_issue_date
import openksef.shared.generated.resources.send_invoice_item_index
import openksef.shared.generated.resources.send_invoice_items
import openksef.shared.generated.resources.send_invoice_ksef_number_label
import openksef.shared.generated.resources.send_invoice_name
import openksef.shared.generated.resources.send_invoice_net_value
import openksef.shared.generated.resources.send_invoice_number
import openksef.shared.generated.resources.send_invoice_number_suggested
import openksef.shared.generated.resources.send_invoice_number_suggested_unchecked
import openksef.shared.generated.resources.send_invoice_paid_amount
import openksef.shared.generated.resources.send_invoice_payment
import openksef.shared.generated.resources.send_invoice_payment_date
import openksef.shared.generated.resources.send_invoice_payment_method
import openksef.shared.generated.resources.send_invoice_payment_term_days
import openksef.shared.generated.resources.send_invoice_quantity
import openksef.shared.generated.resources.send_invoice_reference_number_label
import openksef.shared.generated.resources.send_invoice_remove_item
import openksef.shared.generated.resources.send_invoice_reverse_charge
import openksef.shared.generated.resources.send_invoice_reverse_charge_hint
import openksef.shared.generated.resources.send_invoice_reverse_charge_required
import openksef.shared.generated.resources.send_invoice_save_template
import openksef.shared.generated.resources.send_invoice_seller
import openksef.shared.generated.resources.send_invoice_send
import openksef.shared.generated.resources.send_invoice_sent_message
import openksef.shared.generated.resources.send_invoice_sent_title
import openksef.shared.generated.resources.send_invoice_summary
import openksef.shared.generated.resources.send_invoice_template
import openksef.shared.generated.resources.send_invoice_template_name
import openksef.shared.generated.resources.send_invoice_template_none
import openksef.shared.generated.resources.send_invoice_title
import openksef.shared.generated.resources.send_invoice_total_gross
import openksef.shared.generated.resources.send_invoice_total_net
import openksef.shared.generated.resources.send_invoice_total_vat
import openksef.shared.generated.resources.send_invoice_unit
import openksef.shared.generated.resources.send_invoice_unit_price
import openksef.shared.generated.resources.send_invoice_vat
import openksef.shared.generated.resources.vat_rate_np_i
import openksef.shared.generated.resources.vat_rate_np_ii
import openksef.shared.generated.resources.vat_rate_oo
import openksef.shared.generated.resources.vat_rate_zero_domestic
import openksef.shared.generated.resources.vat_rate_zero_export
import openksef.shared.generated.resources.vat_rate_zero_intra_eu
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SendInvoiceScreen(viewModel: SendInvoiceViewModel, onNavigateBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val errorMessage = uiState.error?.asString()
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    val fieldFocus = remember { FormFieldFocus() }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is SendInvoiceEvent.InvalidForm -> fieldFocus.request(event.field)
        }
    }

    SendInvoiceScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onSellerNameChanged = viewModel::onSellerNameChanged,
        onSellerAddressChanged = viewModel::onSellerAddressChanged,
        onSellerRegonChanged = viewModel::onSellerRegonChanged,
        onBuyerIdTypeChanged = viewModel::onBuyerIdTypeChanged,
        onBuyerNipChanged = viewModel::onBuyerNipChanged,
        onBuyerEuCountryChanged = viewModel::onBuyerEuCountryChanged,
        onBuyerEuVatNumberChanged = viewModel::onBuyerEuVatNumberChanged,
        onBuyerNameChanged = viewModel::onBuyerNameChanged,
        onBuyerAddressChanged = viewModel::onBuyerAddressChanged,
        onInvoiceNumberChanged = viewModel::onInvoiceNumberChanged,
        onIssueDateChanged = viewModel::onIssueDateChanged,
        onPlaceOfIssueChanged = viewModel::onPlaceOfIssueChanged,
        onTemplateSelected = viewModel::onTemplateSelected,
        onDeleteTemplate = viewModel::onDeleteTemplate,
        onSaveTemplate = viewModel::onSaveTemplate,
        onAddItem = viewModel::addItem,
        onRemoveItem = viewModel::removeItem,
        onUpdateItem = viewModel::updateItem,
        onReverseChargeChanged = viewModel::onReverseChargeChanged,
        onPaymentMethodChanged = viewModel::onPaymentMethodChanged,
        onPaymentStatusChanged = viewModel::onPaymentStatusChanged,
        onPaymentDateChanged = viewModel::onPaymentDateChanged,
        onPaidAmountChanged = viewModel::onPaidAmountChanged,
        onDueDateChanged = viewModel::onDueDateChanged,
        onPaymentTermClick = viewModel::onPaymentTermClick,
        onBankAccountChanged = viewModel::onBankAccountChanged,
        onBankSwiftChanged = viewModel::onBankSwiftChanged,
        onBankNameChanged = viewModel::onBankNameChanged,
        onSendClick = viewModel::onSendClick,
        onConfirmSendClick = viewModel::onConfirmSendClick,
        onDismissConfirmation = viewModel::onDismissConfirmation,
        snackbarHostState = snackbarHostState,
        fieldFocus = fieldFocus,
    )
}

@Composable
fun SendInvoiceScreen(
    uiState: SendInvoiceUiState,
    onNavigateBack: () -> Unit,
    onSellerNameChanged: (String) -> Unit,
    onSellerAddressChanged: (String) -> Unit,
    onSellerRegonChanged: (String) -> Unit,
    onBuyerIdTypeChanged: (BuyerIdType) -> Unit,
    onBuyerNipChanged: (String) -> Unit,
    onBuyerEuCountryChanged: (String) -> Unit,
    onBuyerEuVatNumberChanged: (String) -> Unit,
    onBuyerNameChanged: (String) -> Unit,
    onBuyerAddressChanged: (String) -> Unit,
    onInvoiceNumberChanged: (String) -> Unit,
    onIssueDateChanged: (String) -> Unit,
    onPlaceOfIssueChanged: (String) -> Unit,
    onTemplateSelected: (InvoiceTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onSaveTemplate: (String) -> Unit,
    onAddItem: () -> Unit,
    onRemoveItem: (Int) -> Unit,
    onUpdateItem: (Int, InvoiceLineItemUi) -> Unit,
    onReverseChargeChanged: (Boolean) -> Unit,
    onPaymentMethodChanged: (PaymentMethod) -> Unit,
    onPaymentStatusChanged: (PaymentStatusOption) -> Unit,
    onPaymentDateChanged: (String) -> Unit,
    onPaidAmountChanged: (String) -> Unit,
    onDueDateChanged: (String) -> Unit,
    onPaymentTermClick: (PaymentTerm) -> Unit,
    onBankAccountChanged: (String) -> Unit,
    onBankSwiftChanged: (String) -> Unit,
    onBankNameChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onConfirmSendClick: () -> Unit,
    onDismissConfirmation: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    fieldFocus: FormFieldFocus = remember { FormFieldFocus() },
) {
    var showSaveTemplateDialog by remember { mutableStateOf(false) }

    if (showSaveTemplateDialog) {
        SaveTemplateDialog(
            onDismiss = { showSaveTemplateDialog = false },
            onConfirm = { name ->
                onSaveTemplate(name)
                showSaveTemplateDialog = false
            },
        )
    }

    if (uiState.isSent) {
        AlertDialog(
            onDismissRequest = onNavigateBack,
            title = { Text(stringResource(Res.string.send_invoice_sent_title)) },
            text = {
                Column {
                    Text(stringResource(Res.string.send_invoice_sent_message))
                    SentNumber(
                        label = stringResource(Res.string.send_invoice_reference_number_label),
                        number = uiState.sentReferenceNumber,
                    )
                    if (uiState.sentKsefNumber.isNotBlank()) {
                        SentNumber(
                            label = stringResource(Res.string.send_invoice_ksef_number_label),
                            number = uiState.sentKsefNumber,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onNavigateBack) { Text(stringResource(Res.string.action_ok)) }
            },
        )
    }

    uiState.confirmation?.let { confirmation ->
        SendInvoiceConfirmationDialog(
            confirmation = confirmation,
            onConfirm = onConfirmSendClick,
            onDismiss = onDismissConfirmation,
        )
    }

    Scaffold(
        topBar = {
            PrimaryTopAppBar(
                title = stringResource(Res.string.send_invoice_title),
                navigationIcon = { BackNavigationIconButton(onClick = onNavigateBack) },
            )
        },
        // Kept at the bottom while the form scrolls.
        bottomBar = {
            BottomActionBar(
                text = stringResource(Res.string.send_invoice_send),
                icon = Icons.AutoMirrored.Filled.Send,
                loading = uiState.isLoading,
                onClick = onSendClick,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier.fillMaxSize()
                        .padding(padding)
                        // The bottom bar already covers a part of the keyboard's height.
                        .consumeWindowInsets(padding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Template selector
                SectionHeader(stringResource(Res.string.send_invoice_template))
                TemplateSelector(
                    templates = uiState.templates,
                    selectedTemplateId = uiState.selectedTemplateId,
                    onTemplateSelected = onTemplateSelected,
                    onDeleteTemplate = onDeleteTemplate,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showSaveTemplateDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.send_invoice_save_template))
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Seller section
                SectionHeader(stringResource(Res.string.send_invoice_seller))
                FormTextField(
                    value = uiState.sellerNip,
                    onValueChange = {},
                    label = stringResource(Res.string.login_nip_label),
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FormTextField(
                    value = uiState.sellerName,
                    onValueChange = onSellerNameChanged,
                    label = stringResource(Res.string.send_invoice_name),
                    error = uiState.validationErrors[SendInvoiceViewModel.FIELD_SELLER_NAME],
                    singleLine = false,
                    modifier =
                        Modifier.fillMaxWidth()
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_SELLER_NAME),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FormTextField(
                    value = uiState.sellerAddress,
                    onValueChange = onSellerAddressChanged,
                    label = stringResource(Res.string.send_invoice_address),
                    error = uiState.validationErrors[SendInvoiceViewModel.FIELD_SELLER_ADDRESS],
                    supportingText = stringResource(Res.string.address_hint),
                    singleLine = false,
                    modifier =
                        Modifier.fillMaxWidth()
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_SELLER_ADDRESS),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FormTextField(
                    value = uiState.sellerRegon,
                    onValueChange = onSellerRegonChanged,
                    label = stringResource(Res.string.regon),
                    error = uiState.validationErrors[SendInvoiceViewModel.FIELD_SELLER_REGON],
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier =
                        Modifier.fillMaxWidth()
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_SELLER_REGON),
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Buyer section
                SectionHeader(stringResource(Res.string.send_invoice_buyer))
                BuyerIdTypeSelector(
                    selected = uiState.buyerIdType,
                    onSelected = onBuyerIdTypeChanged,
                )
                Spacer(modifier = Modifier.height(8.dp))
                when (uiState.buyerIdType) {
                    BuyerIdType.NIP ->
                        FormTextField(
                            value = uiState.buyerNip,
                            onValueChange = onBuyerNipChanged,
                            label = stringResource(Res.string.login_nip_label),
                            error = uiState.validationErrors[SendInvoiceViewModel.FIELD_BUYER_NIP],
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier =
                                Modifier.fillMaxWidth()
                                    .formField(fieldFocus, SendInvoiceViewModel.FIELD_BUYER_NIP),
                        )

                    BuyerIdType.EU_VAT ->
                        FieldRow { fieldModifier ->
                            EuCountrySelector(
                                selectedCode = uiState.buyerEuCountryCode,
                                onSelected = onBuyerEuCountryChanged,
                                error =
                                    uiState.validationErrors[
                                            SendInvoiceViewModel.FIELD_BUYER_EU_COUNTRY],
                                modifier =
                                    fieldModifier(0.4f)
                                        .formField(
                                            fieldFocus,
                                            SendInvoiceViewModel.FIELD_BUYER_EU_COUNTRY,
                                        ),
                            )
                            FormTextField(
                                value = uiState.buyerEuVatNumber,
                                onValueChange = onBuyerEuVatNumberChanged,
                                label = stringResource(Res.string.send_invoice_buyer_eu_vat),
                                error =
                                    uiState.validationErrors[
                                            SendInvoiceViewModel.FIELD_BUYER_EU_VAT],
                                keyboardOptions =
                                    KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters
                                    ),
                                modifier =
                                    fieldModifier(0.6f)
                                        .formField(
                                            fieldFocus,
                                            SendInvoiceViewModel.FIELD_BUYER_EU_VAT,
                                        ),
                            )
                        }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FormTextField(
                    value = uiState.buyerName,
                    onValueChange = onBuyerNameChanged,
                    label = stringResource(Res.string.send_invoice_name),
                    error = uiState.validationErrors[SendInvoiceViewModel.FIELD_BUYER_NAME],
                    singleLine = false,
                    modifier =
                        Modifier.fillMaxWidth()
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_BUYER_NAME),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FormTextField(
                    value = uiState.buyerAddress,
                    onValueChange = onBuyerAddressChanged,
                    label = stringResource(Res.string.send_invoice_address),
                    supportingText = stringResource(Res.string.address_hint),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Invoice details
                SectionHeader(stringResource(Res.string.send_invoice_details))
                FormTextField(
                    value = uiState.invoiceNumber,
                    onValueChange = onInvoiceNumberChanged,
                    label = stringResource(Res.string.send_invoice_number),
                    error = uiState.validationErrors[SendInvoiceViewModel.FIELD_INVOICE_NUMBER],
                    supportingText =
                        uiState.invoiceNumberSuggestion
                            ?.takeIf { it.number == uiState.invoiceNumber }
                            ?.let { suggestionText(it) },
                    singleLine = false,
                    modifier =
                        Modifier.fillMaxWidth()
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_INVOICE_NUMBER),
                )
                Spacer(modifier = Modifier.height(8.dp))
                DateField(
                    isoDate = uiState.issueDate,
                    onDateChanged = onIssueDateChanged,
                    label = stringResource(Res.string.send_invoice_issue_date),
                    error = uiState.validationErrors[SendInvoiceViewModel.FIELD_ISSUE_DATE],
                    modifier =
                        Modifier.fillMaxWidth()
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_ISSUE_DATE),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FormTextField(
                    value = uiState.placeOfIssue,
                    onValueChange = onPlaceOfIssueChanged,
                    label = stringResource(Res.string.place_of_issue),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Line items
                SectionHeader(stringResource(Res.string.send_invoice_items))

                uiState.validationErrors[SendInvoiceViewModel.FIELD_ITEMS]?.let { itemsError ->
                    Text(
                        text = itemsError.asString(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                uiState.items.forEachIndexed { index, item ->
                    LineItemCard(
                        index = index,
                        item = item,
                        canRemove = uiState.items.size > 1,
                        onUpdate = { onUpdateItem(index, it) },
                        onRemove = { onRemoveItem(index) },
                        descriptionModifier =
                            if (index == 0) {
                                Modifier.formField(fieldFocus, SendInvoiceViewModel.FIELD_ITEMS)
                            } else {
                                Modifier
                            },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedButton(onClick = onAddItem, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.send_invoice_add_item))
                }

                Spacer(modifier = Modifier.height(8.dp))
                ReverseChargeRow(
                    checked = uiState.reverseCharge || uiState.isReverseChargeRequired,
                    isRequired = uiState.isReverseChargeRequired,
                    onCheckedChange = onReverseChargeChanged,
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Totals
                TotalsCard(items = uiState.items)

                Spacer(modifier = Modifier.height(16.dp))

                PaymentSection(
                    uiState = uiState,
                    onPaymentMethodChanged = onPaymentMethodChanged,
                    onPaymentStatusChanged = onPaymentStatusChanged,
                    onPaymentDateChanged = onPaymentDateChanged,
                    onPaidAmountChanged = onPaidAmountChanged,
                    onDueDateChanged = onDueDateChanged,
                    onPaymentTermClick = onPaymentTermClick,
                    onBankAccountChanged = onBankAccountChanged,
                    onBankSwiftChanged = onBankSwiftChanged,
                    onBankNameChanged = onBankNameChanged,
                    fieldFocus = fieldFocus,
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            LoadingOverlay(isLoading = uiState.isLoading)
        }
    }
}

@Composable
private fun LineItemCard(
    index: Int,
    item: InvoiceLineItemUi,
    canRemove: Boolean,
    onUpdate: (InvoiceLineItemUi) -> Unit,
    onRemove: () -> Unit,
    descriptionModifier: Modifier = Modifier,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.send_invoice_item_index, index + 1),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription =
                                stringResource(Res.string.send_invoice_remove_item, index + 1),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            FormTextField(
                value = item.description,
                onValueChange = { onUpdate(item.copy(description = it)) },
                label = stringResource(Res.string.send_invoice_description),
                modifier = descriptionModifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))

            FieldRow { fieldModifier ->
                FormTextField(
                    value = item.quantity,
                    onValueChange = { onUpdate(item.copy(quantity = it)) },
                    label = stringResource(Res.string.send_invoice_quantity),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = fieldModifier(1f),
                )
                FormTextField(
                    value = item.unit,
                    onValueChange = { onUpdate(item.copy(unit = it)) },
                    label = stringResource(Res.string.send_invoice_unit),
                    modifier = fieldModifier(1f),
                )
                FormTextField(
                    value = item.unitPrice,
                    onValueChange = { onUpdate(item.copy(unitPrice = it)) },
                    label = stringResource(Res.string.send_invoice_unit_price),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = fieldModifier(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            FieldRow { fieldModifier ->
                VatRateSelector(
                    selectedRate = item.vatRate,
                    onRateSelected = { onUpdate(item.copy(vatRate = it)) },
                    modifier = fieldModifier(1f),
                )
                Column(modifier = fieldModifier(1f)) {
                    Text(
                        text =
                            stringResource(
                                Res.string.send_invoice_net_value,
                                item.netValue.toFormattedString(),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text =
                            stringResource(
                                Res.string.send_invoice_gross_value,
                                item.grossValue.toFormattedString(),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VatRateSelector(
    selectedRate: VatRate,
    onRateSelected: (VatRate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedRate.label(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.send_invoice_vat)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier =
                Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            singleLine = true,
        )
        // The descriptions of the special rates need more room than the anchor gives.
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            matchAnchorWidth = false,
            modifier = Modifier.widthIn(max = 340.dp),
        ) {
            VatRate.entries.forEach { rate ->
                val description = rate.description()
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(rate.label())
                            if (description != null) {
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    onClick = {
                        onRateSelected(rate)
                        expanded = false
                    },
                    modifier = Modifier.semantics { selected = rate == selectedRate },
                )
            }
        }
    }
}

private fun VatRate.label(): String =
    when (this) {
        VatRate.RATE_23,
        VatRate.RATE_8,
        VatRate.RATE_5 -> "$percent%"

        VatRate.ZERO_DOMESTIC -> "0% KR"
        VatRate.ZERO_INTRA_EU -> "0% WDT"
        VatRate.ZERO_EXPORT -> "0% EX"
        VatRate.NOT_SUBJECT_ABROAD,
        VatRate.NOT_SUBJECT_EU_SERVICES,
        VatRate.DOMESTIC_REVERSE_CHARGE -> code
    }

@Composable
private fun VatRate.description(): String? =
    when (this) {
        VatRate.RATE_23,
        VatRate.RATE_8,
        VatRate.RATE_5 -> null

        VatRate.ZERO_DOMESTIC -> stringResource(Res.string.vat_rate_zero_domestic)
        VatRate.ZERO_INTRA_EU -> stringResource(Res.string.vat_rate_zero_intra_eu)
        VatRate.ZERO_EXPORT -> stringResource(Res.string.vat_rate_zero_export)
        VatRate.NOT_SUBJECT_ABROAD -> stringResource(Res.string.vat_rate_np_i)
        VatRate.NOT_SUBJECT_EU_SERVICES -> stringResource(Res.string.vat_rate_np_ii)
        VatRate.DOMESTIC_REVERSE_CHARGE -> stringResource(Res.string.vat_rate_oo)
    }

@Composable
private fun BuyerIdTypeSelector(selected: BuyerIdType, onSelected: (BuyerIdType) -> Unit) {
    val options = BuyerIdType.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onSelected(type) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                SegmentLabel(
                    stringResource(
                        when (type) {
                            BuyerIdType.NIP -> Res.string.send_invoice_buyer_type_nip
                            BuyerIdType.EU_VAT -> Res.string.send_invoice_buyer_type_eu
                        }
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EuCountrySelector(
    selectedCode: String,
    onSelected: (String) -> Unit,
    error: UiText?,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedCode,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.send_invoice_buyer_country)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = error != null,
            supportingText = error?.let { { Text(it.asString()) } },
            modifier =
                Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .errorSemantics(error?.asString())
                    .fillMaxWidth(),
            singleLine = true,
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            EuVat.COUNTRY_CODES.forEach { code ->
                DropdownMenuItem(
                    text = { Text(code) },
                    onClick = {
                        onSelected(code)
                        expanded = false
                    },
                    modifier = Modifier.semantics { selected = code == selectedCode },
                )
            }
        }
    }
}

@Composable
private fun ReverseChargeRow(
    checked: Boolean,
    isRequired: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier.fillMaxWidth()
                .toggleable(
                    value = checked,
                    enabled = !isRequired,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ),
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = !isRequired)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(stringResource(Res.string.send_invoice_reverse_charge))
            Text(
                text =
                    stringResource(
                        if (isRequired) Res.string.send_invoice_reverse_charge_required
                        else Res.string.send_invoice_reverse_charge_hint
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaymentSection(
    uiState: SendInvoiceUiState,
    onPaymentMethodChanged: (PaymentMethod) -> Unit,
    onPaymentStatusChanged: (PaymentStatusOption) -> Unit,
    onPaymentDateChanged: (String) -> Unit,
    onPaidAmountChanged: (String) -> Unit,
    onDueDateChanged: (String) -> Unit,
    onPaymentTermClick: (PaymentTerm) -> Unit,
    onBankAccountChanged: (String) -> Unit,
    onBankSwiftChanged: (String) -> Unit,
    onBankNameChanged: (String) -> Unit,
    fieldFocus: FormFieldFocus,
) {
    val errors = uiState.validationErrors
    val upperCase = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)

    SectionHeader(stringResource(Res.string.send_invoice_payment))
    PaymentStatusSelector(selected = uiState.paymentStatus, onSelected = onPaymentStatusChanged)
    when (uiState.paymentStatus) {
        PaymentStatusOption.UNPAID -> Unit
        PaymentStatusOption.PAID -> {
            Spacer(modifier = Modifier.height(8.dp))
            DateField(
                isoDate = uiState.paymentDate,
                onDateChanged = onPaymentDateChanged,
                label = stringResource(Res.string.send_invoice_payment_date),
                error = errors[SendInvoiceViewModel.FIELD_PAYMENT_DATE],
                modifier =
                    Modifier.fillMaxWidth()
                        .formField(fieldFocus, SendInvoiceViewModel.FIELD_PAYMENT_DATE),
            )
        }

        PaymentStatusOption.PARTIALLY_PAID -> {
            Spacer(modifier = Modifier.height(8.dp))
            FieldRow { fieldModifier ->
                FormTextField(
                    value = uiState.paidAmount,
                    onValueChange = onPaidAmountChanged,
                    label = stringResource(Res.string.send_invoice_paid_amount),
                    error = errors[SendInvoiceViewModel.FIELD_PAID_AMOUNT],
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier =
                        fieldModifier(1f)
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_PAID_AMOUNT),
                )
                DateField(
                    isoDate = uiState.paymentDate,
                    onDateChanged = onPaymentDateChanged,
                    label = stringResource(Res.string.send_invoice_payment_date),
                    error = errors[SendInvoiceViewModel.FIELD_PAYMENT_DATE],
                    modifier =
                        fieldModifier(1f)
                            .formField(fieldFocus, SendInvoiceViewModel.FIELD_PAYMENT_DATE),
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    DateField(
        isoDate = uiState.dueDate,
        onDateChanged = onDueDateChanged,
        label = stringResource(Res.string.send_invoice_due_date),
        error = errors[SendInvoiceViewModel.FIELD_DUE_DATE],
        clearable = true,
        modifier =
            Modifier.fillMaxWidth().formField(fieldFocus, SendInvoiceViewModel.FIELD_DUE_DATE),
    )
    PaymentTermSelector(selected = uiState.paymentTerm, onClick = onPaymentTermClick)
    Spacer(modifier = Modifier.height(8.dp))
    PaymentMethodSelector(
        selectedMethod = uiState.paymentMethod,
        onSelected = onPaymentMethodChanged,
    )
    if (uiState.paymentMethod == PaymentMethod.TRANSFER) {
        Spacer(modifier = Modifier.height(8.dp))
        FormTextField(
            value = uiState.bankAccount,
            onValueChange = onBankAccountChanged,
            label = stringResource(Res.string.bank_account_number),
            error = errors[SendInvoiceViewModel.FIELD_BANK_ACCOUNT],
            keyboardOptions = upperCase,
            modifier =
                Modifier.fillMaxWidth()
                    .formField(fieldFocus, SendInvoiceViewModel.FIELD_BANK_ACCOUNT),
        )
        Spacer(modifier = Modifier.height(8.dp))
        FieldRow { fieldModifier ->
            FormTextField(
                value = uiState.bankSwift,
                onValueChange = onBankSwiftChanged,
                label = stringResource(Res.string.bank_swift),
                error = errors[SendInvoiceViewModel.FIELD_BANK_SWIFT],
                keyboardOptions = upperCase,
                modifier =
                    fieldModifier(1f).formField(fieldFocus, SendInvoiceViewModel.FIELD_BANK_SWIFT),
            )
            FormTextField(
                value = uiState.bankName,
                onValueChange = onBankNameChanged,
                label = stringResource(Res.string.bank_name),
                modifier = fieldModifier(1f),
            )
        }
    }
}

@Composable
private fun PaymentTermSelector(selected: PaymentTerm?, onClick: (PaymentTerm) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        PaymentTerm.entries.forEach { term ->
            FilterChip(
                selected = term == selected,
                onClick = { onClick(term) },
                label = {
                    Text(stringResource(Res.string.send_invoice_payment_term_days, term.days))
                },
            )
        }
    }
}

@Composable
private fun PaymentStatusSelector(
    selected: PaymentStatusOption,
    onSelected: (PaymentStatusOption) -> Unit,
) {
    val options = PaymentStatusOption.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, status ->
            SegmentedButton(
                selected = status == selected,
                onClick = { onSelected(status) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                SegmentLabel(
                    text =
                        stringResource(
                            when (status) {
                                PaymentStatusOption.UNPAID -> Res.string.payment_status_unpaid
                                PaymentStatusOption.PAID -> Res.string.payment_status_paid
                                PaymentStatusOption.PARTIALLY_PAID ->
                                    Res.string.payment_status_partially_paid
                            }
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentMethodSelector(
    selectedMethod: PaymentMethod,
    onSelected: (PaymentMethod) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = stringResource(selectedMethod.labelResource()),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.send_invoice_payment_method)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier =
                Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            singleLine = true,
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PaymentMethod.entries.forEach { method ->
                DropdownMenuItem(
                    text = { Text(stringResource(method.labelResource())) },
                    onClick = {
                        onSelected(method)
                        expanded = false
                    },
                    modifier = Modifier.semantics { selected = method == selectedMethod },
                )
            }
        }
    }
}

internal fun PaymentMethod.labelResource(): StringResource =
    when (this) {
        PaymentMethod.CASH -> Res.string.payment_method_cash
        PaymentMethod.CARD -> Res.string.payment_method_card
        PaymentMethod.VOUCHER -> Res.string.payment_method_voucher
        PaymentMethod.CHEQUE -> Res.string.payment_method_cheque
        PaymentMethod.CREDIT -> Res.string.payment_method_credit
        PaymentMethod.TRANSFER -> Res.string.payment_method_transfer
        PaymentMethod.MOBILE -> Res.string.payment_method_mobile
    }

/** Where the proposed invoice number comes from. */
@Composable
private fun suggestionText(suggestion: InvoiceNumberSuggestion): String =
    stringResource(
        if (suggestion.isBasedOnIssuedInvoices) {
            Res.string.send_invoice_number_suggested
        } else {
            Res.string.send_invoice_number_suggested_unchecked
        }
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateSelector(
    templates: List<InvoiceTemplate>,
    selectedTemplateId: String?,
    onTemplateSelected: (InvoiceTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val noneLabel = stringResource(Res.string.send_invoice_template_none)
    val selectedName = templates.firstOrNull { it.id == selectedTemplateId }?.name ?: noneLabel

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (templates.isNotEmpty()) expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            enabled = templates.isNotEmpty(),
            label = { Text(stringResource(Res.string.send_invoice_template)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier =
                Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            singleLine = true,
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            templates.forEach { template ->
                DropdownMenuItem(
                    text = { Text(template.name) },
                    onClick = {
                        onTemplateSelected(template)
                        expanded = false
                    },
                    modifier = Modifier.semantics { selected = template.id == selectedTemplateId },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onDeleteTemplate(template.id)
                                expanded = false
                            }
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription =
                                    stringResource(
                                        Res.string.send_invoice_delete_template,
                                        template.name,
                                    ),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SaveTemplateDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.send_invoice_save_template)) },
        text = {
            FormTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(Res.string.send_invoice_template_name),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
    )
}

@Composable
private fun TotalsCard(items: List<InvoiceLineItemUi>) {
    val totalNet = Money.sum(items.map { it.netValue })
    val totalGross = Money.sum(items.map { it.grossValue })
    val totalVat = totalGross - totalNet

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.send_invoice_summary),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(8.dp))
            TotalRow(stringResource(Res.string.send_invoice_total_net), totalNet)
            TotalRow(stringResource(Res.string.send_invoice_total_vat), totalVat)
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            TotalRow(
                label = stringResource(Res.string.send_invoice_total_gross),
                value = totalGross,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** A total, read together with its label. */
@Composable
private fun TotalRow(label: String, value: Money, fontWeight: FontWeight? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = label, fontWeight = fontWeight)
        Text(
            text = stringResource(Res.string.amount_pln, value.toFormattedString()),
            fontWeight = fontWeight,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A number given to the sent invoice, read together with its label. */
@Composable
private fun SentNumber(label: String, number: String) {
    Column(modifier = Modifier.padding(top = 8.dp).semantics(mergeDescendants = true) {}) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(
            text = number,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
