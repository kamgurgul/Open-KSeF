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

package com.kgurgul.openksef.domain.date

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DatePickerMillisTest {

    @Test
    fun fromIsoDate_returnsMidnightUtc() {
        assertEquals(0L, DatePickerMillis.fromIsoDate("1970-01-01"))
        assertEquals(1_798_675_200_000L, DatePickerMillis.fromIsoDate("2026-12-31"))
    }

    @Test
    fun fromIsoDate_blankOrInvalid_returnsNull() {
        assertNull(DatePickerMillis.fromIsoDate(""))
        assertNull(DatePickerMillis.fromIsoDate("31.12.2026"))
        assertNull(DatePickerMillis.fromIsoDate("2026-02-30"))
    }

    @Test
    fun toIsoDate_returnsTheUtcDay() {
        assertEquals("2026-12-31", DatePickerMillis.toIsoDate(1_798_675_200_000L))
        // The last millisecond of the day is still that day.
        assertEquals("2026-12-31", DatePickerMillis.toIsoDate(1_798_761_599_999L))
    }

    @Test
    fun toIsoDate_padsMonthAndDay() {
        assertEquals("2027-01-05", DatePickerMillis.toIsoDate(1_799_107_200_000L))
    }

    @Test
    fun isoDate_survivesTheRoundTrip() {
        for (date in listOf("2024-02-29", "2026-03-29", "2026-10-25", "2027-01-01")) {
            assertEquals(
                date,
                DatePickerMillis.fromIsoDate(date)?.let(DatePickerMillis::toIsoDate),
            )
        }
    }
}
