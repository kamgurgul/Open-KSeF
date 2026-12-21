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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class InvoiceNumberingTest {

    private val october = LocalDate(2026, 10, 30)

    @Test
    fun next_continuesTheHighestNumberOfTheIssueMonth() {
        val numbers = listOf("1/10/2026", "3/10/2026", "2/10/2026")

        assertEquals("4/10/2026", InvoiceNumbering.next(numbers, october))
    }

    @Test
    fun next_ignoresOtherMonthsYearsAndFormats() {
        val numbers = listOf("7/09/2026", "9/10/2025", "FV/12/10/2026", "11/2026", "abc")

        assertEquals("1/10/2026", InvoiceNumbering.next(numbers, october))
    }

    @Test
    fun next_withoutInvoices_startsTheMonthAtOne() {
        assertEquals("1/1/2027", InvoiceNumbering.next(emptyList(), LocalDate(2027, 1, 4)))
    }

    @Test
    fun next_keepsTheLeadingZeroOfAPaddedNumbering() {
        val numbers = listOf("12/09/2026")

        assertEquals("1/01/2027", InvoiceNumbering.next(numbers, LocalDate(2027, 1, 4)))
    }

    @Test
    fun next_readsPaddedMonthsAndSpacesAsTheSameMonth() {
        val numbers = listOf(" 4 / 01 / 2027 ", "5/1/2027")

        assertEquals("6/01/2027", InvoiceNumbering.next(numbers, LocalDate(2027, 1, 20)))
    }
}
