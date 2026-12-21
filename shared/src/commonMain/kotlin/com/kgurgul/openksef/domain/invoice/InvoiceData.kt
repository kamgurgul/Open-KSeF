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

package com.kgurgul.openksef.domain.invoice

import com.kgurgul.openksef.domain.money.Money

/**
 * @property placeOfIssue The optional place of issue (`P_1M`), e.g. the seller's town.
 * @property sellerAddress The seller's address. The first line goes to `AdresL1` and any further
 *   lines to `AdresL2`, e.g. the street, then the postal code and town.
 * @property sellerRegon The optional REGON written to the footer registers (`Stopka/Rejestry`).
 * @property buyerAddress The buyer's address, split into lines like [sellerAddress].
 * @property reverseCharge Adds the "odwrotne obciążenie" annotation (`P_18`). Lines with a rate
 *   that [requires it][VatRate.requiresReverseCharge] add it regardless of this flag.
 */
data class InvoiceData(
    val invoiceNumber: String,
    val issueDate: String,
    val placeOfIssue: String = "",
    val sellerNip: String,
    val sellerName: String,
    val sellerAddress: String = "",
    val sellerRegon: String = "",
    val buyerTaxId: BuyerTaxId,
    val buyerName: String,
    val buyerAddress: String = "",
    val currency: String = "PLN",
    val items: List<InvoiceLineItem>,
    val reverseCharge: Boolean = false,
    val payment: InvoicePayment = InvoicePayment(),
)

data class InvoiceLineItem(
    val description: String,
    val quantity: Double,
    val unit: String = "szt.",
    val unitPrice: Money,
    val vatRate: VatRate,
    val netValue: Money,
    val grossValue: Money,
)
