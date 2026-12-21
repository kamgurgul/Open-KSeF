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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RegonTest {

    @Test
    fun isValid_nineDigitsWithValidCheckDigit() {
        assertTrue(Regon.isValid("123456785"))
        assertTrue(Regon.isValid("364915157"))
    }

    @Test
    fun isValid_fourteenDigitsWithValidCheckDigit() {
        assertTrue(Regon.isValid("12345678512347"))
    }

    @Test
    fun isValid_ignoresSpacesAndDashes() {
        assertTrue(Regon.isValid(" 364-915-157 "))
    }

    @Test
    fun isValid_wrongCheckDigit_isFalse() {
        assertFalse(Regon.isValid("123456784"))
        assertFalse(Regon.isValid("12345678512346"))
    }

    @Test
    fun isValid_wrongLengthOrCharacters_isFalse() {
        assertFalse(Regon.isValid(""))
        assertFalse(Regon.isValid("12345678"))
        assertFalse(Regon.isValid("1234567855"))
        assertFalse(Regon.isValid("12345678A"))
    }

    @Test
    fun normalize_removesSeparators() {
        assertEquals("364915157", Regon.normalize("364 915-157"))
    }
}
