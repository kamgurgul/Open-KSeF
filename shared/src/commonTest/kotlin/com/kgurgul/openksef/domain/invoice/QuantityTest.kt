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

class QuantityTest {

    @Test
    fun parse_acceptsCommaAndDotDecimalSeparators() {
        assertEquals(1.5, Quantity.parse("1,5"))
        assertEquals(1.5, Quantity.parse("1.5"))
        assertEquals(69.0, Quantity.parse("69"))
    }

    @Test
    fun parse_ignoresSpaces() {
        assertEquals(1000.0, Quantity.parse(" 1 000 "))
    }

    @Test
    fun parse_invalidInput_isNull() {
        assertNull(Quantity.parse(""))
        assertNull(Quantity.parse("abc"))
        assertNull(Quantity.parse("1,5,0"))
        assertNull(Quantity.parse("NaN"))
    }
}
