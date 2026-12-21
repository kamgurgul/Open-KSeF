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

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/**
 * A proposed invoice number.
 *
 * @property isBasedOnIssuedInvoices whether it continues the invoices already issued in KSeF, or is
 *   the first number of the month because they could not be checked
 */
data class InvoiceNumberSuggestion(val number: String, val isBasedOnIssuedInvoices: Boolean)

/** Monthly invoice numbering: `{number within the month}/{month}/{year}`, e.g. `3/10/2026`. */
object InvoiceNumbering {

    /** Spaces around the slashes are tolerated, the month may have a leading zero. */
    private val NUMBER_REGEX = Regex("""\s*(\d+)\s*/\s*(\d{1,2})\s*/\s*(\d{4})\s*""")

    /**
     * The number after the highest of [existingNumbers] in the month of [issueDate], or the first
     * number of that month. Numbers in other formats are ignored. The month keeps a leading zero
     * (`1/01/2027`) when the existing numbering uses one.
     */
    fun next(existingNumbers: Collection<String>, issueDate: LocalDate): String {
        val month = issueDate.month.number
        val numbers = existingNumbers.mapNotNull { NUMBER_REGEX.matchEntire(it)?.destructured }
        val highest =
            numbers
                .filter { (_, m, year) -> m.toInt() == month && year.toInt() == issueDate.year }
                .maxOfOrNull { (number, _, _) -> number.toLongOrNull() ?: 0L } ?: 0L
        val isMonthPadded = numbers.any { (_, m, _) -> m.length == 2 && m.startsWith('0') }
        val monthText = if (isMonthPadded) month.toString().padStart(2, '0') else month.toString()
        return "${highest + 1}/$monthText/${issueDate.year}"
    }
}
