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
import kotlin.test.assertNull

class PaymentTermTest {

    @Test
    fun entries_areTheTypicalTerms() {
        assertEquals(listOf(7, 10, 14, 30), PaymentTerm.entries.map { it.days })
    }

    @Test
    fun dueDate_countsFromIssueDate() {
        assertEquals("2026-11-27", PaymentTerm.DAYS_7.dueDate("2026-11-20"))
        assertEquals("2026-11-30", PaymentTerm.DAYS_10.dueDate("2026-11-20"))
    }

    @Test
    fun dueDate_crossesMonthAndYear() {
        assertEquals("2027-01-14", PaymentTerm.DAYS_14.dueDate("2026-12-31"))
        assertEquals("2028-03-01", PaymentTerm.DAYS_30.dueDate("2028-01-31"))
    }

    @Test
    fun dueDate_invalidIssueDate_isNull() {
        assertNull(PaymentTerm.DAYS_7.dueDate(""))
        assertNull(PaymentTerm.DAYS_7.dueDate("2026-11-"))
        assertNull(PaymentTerm.DAYS_7.dueDate("+999999999-12-31"))
    }
}
