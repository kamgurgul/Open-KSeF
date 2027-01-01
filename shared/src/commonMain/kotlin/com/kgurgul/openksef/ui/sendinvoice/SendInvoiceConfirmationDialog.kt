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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kgurgul.openksef.domain.date.DateFormatter
import com.kgurgul.openksef.domain.invoice.BuyerTaxId
import com.kgurgul.openksef.domain.invoice.InvoiceData
import com.kgurgul.openksef.domain.invoice.PaymentStatus
import com.kgurgul.openksef.domain.model.KsefEnvironment
import com.kgurgul.openksef.domain.money.Money
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.action_cancel
import openksef.shared.generated.resources.amount_pln
import openksef.shared.generated.resources.login_environment_label
import openksef.shared.generated.resources.payment_status_paid
import openksef.shared.generated.resources.payment_status_partially_paid
import openksef.shared.generated.resources.payment_status_unpaid
import openksef.shared.generated.resources.send_invoice_buyer
import openksef.shared.generated.resources.send_invoice_confirm_due_date
import openksef.shared.generated.resources.send_invoice_confirm_issue_date
import openksef.shared.generated.resources.send_invoice_confirm_message
import openksef.shared.generated.resources.send_invoice_confirm_production
import openksef.shared.generated.resources.send_invoice_confirm_title
import openksef.shared.generated.resources.send_invoice_items
import openksef.shared.generated.resources.send_invoice_number
import openksef.shared.generated.resources.send_invoice_payment
import openksef.shared.generated.resources.send_invoice_reverse_charge
import openksef.shared.generated.resources.send_invoice_send
import openksef.shared.generated.resources.send_invoice_total_gross
import openksef.shared.generated.resources.send_invoice_total_net
import openksef.shared.generated.resources.send_invoice_total_vat
import org.jetbrains.compose.resources.stringResource

/** Summary of the invoice the user confirms before it is sent; it cannot be undone. */
@Composable
internal fun SendInvoiceConfirmationDialog(
    confirmation: SendInvoiceConfirmation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val invoice = confirmation.invoice
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.send_invoice_confirm_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(Res.string.send_invoice_confirm_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                confirmation.environment?.let { EnvironmentSummary(it) }
                SummaryRow(stringResource(Res.string.send_invoice_number), invoice.invoiceNumber)
                SummaryRow(
                    stringResource(Res.string.send_invoice_confirm_issue_date),
                    DateFormatter.format(invoice.issueDate),
                )
                SummaryRow(
                    stringResource(Res.string.send_invoice_buyer),
                    "${invoice.buyerName}\n${invoice.buyerTaxId.displayText()}",
                )
                SummaryRow(
                    stringResource(Res.string.send_invoice_items),
                    invoice.items.size.toString(),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryRow(
                    stringResource(Res.string.send_invoice_total_net),
                    amount(confirmation.totalNet),
                )
                SummaryRow(
                    stringResource(Res.string.send_invoice_total_vat),
                    amount(confirmation.totalVat),
                )
                SummaryRow(
                    stringResource(Res.string.send_invoice_total_gross),
                    amount(confirmation.totalGross),
                    isEmphasized = true,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryRow(stringResource(Res.string.send_invoice_payment), paymentText(invoice))
                if (invoice.payment.dueDate.isNotBlank()) {
                    SummaryRow(
                        stringResource(Res.string.send_invoice_confirm_due_date),
                        DateFormatter.format(invoice.payment.dueDate),
                    )
                }
                if (invoice.reverseCharge) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.send_invoice_reverse_charge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(stringResource(Res.string.send_invoice_send)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
    )
}

/** The target environment; production is called out, since the invoice is legally binding there. */
@Composable
private fun EnvironmentSummary(environment: KsefEnvironment) {
    SummaryRow(stringResource(Res.string.login_environment_label), environment.name)
    if (environment == KsefEnvironment.PRODUCTION) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
            Text(
                text = stringResource(Res.string.send_invoice_confirm_production),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

/** A detail of the invoice, read together with its label. */
@Composable
private fun SummaryRow(label: String, value: String, isEmphasized: Boolean = false) {
    Row(
        modifier =
            Modifier.fillMaxWidth().padding(vertical = 2.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isEmphasized) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun amount(value: Money): String =
    stringResource(Res.string.amount_pln, value.toFormattedString())

@Composable
private fun paymentText(invoice: InvoiceData): String {
    val status =
        stringResource(
            when (invoice.payment.status) {
                PaymentStatus.Unpaid -> Res.string.payment_status_unpaid
                is PaymentStatus.Paid -> Res.string.payment_status_paid
                is PaymentStatus.PartiallyPaid -> Res.string.payment_status_partially_paid
            }
        )
    val method = invoice.payment.method?.let { stringResource(it.labelResource()) }
    return listOfNotNull(method, status).joinToString(" · ")
}

private fun BuyerTaxId.displayText(): String =
    when (this) {
        is BuyerTaxId.Nip -> "NIP $nip"
        is BuyerTaxId.EuVat -> "VAT-UE $countryCode $number"
    }
