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

package com.kgurgul.openksef.domain.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MoneyTest {

    @Test
    fun withVatRate_roundsHalfGroszUp() {
        // 23% of 1.50 is 0.345, 5% of 0.10 is 0.005.
        assertEquals(Money.fromMinorUnits(185), Money.fromMinorUnits(150).withVatRate(23))
        assertEquals(Money.fromMinorUnits(431), Money.fromMinorUnits(350).withVatRate(23))
        assertEquals(Money.fromMinorUnits(11), Money.fromMinorUnits(10).withVatRate(5))
    }

    @Test
    fun withVatRate_roundsBelowHalfGroszDown() {
        // 23% of 0.02 is 0.0046, 8% of 0.06 is 0.0048.
        assertEquals(Money.fromMinorUnits(2), Money.fromMinorUnits(2).withVatRate(23))
        assertEquals(Money.fromMinorUnits(6), Money.fromMinorUnits(6).withVatRate(8))
    }

    @Test
    fun withVatRate_exactAndZeroRates() {
        assertEquals(Money.fromMajorUnits(123), Money.fromMajorUnits(100).withVatRate(23))
        assertEquals(Money.fromMinorUnits(12399), Money.fromMinorUnits(12399).withVatRate(0))
    }

    @Test
    fun withVatRate_negativeAmountMirrorsThePositiveOne() {
        assertEquals(Money.fromMinorUnits(-185), Money.fromMinorUnits(-150).withVatRate(23))
        assertEquals(Money.fromMinorUnits(-2), Money.fromMinorUnits(-2).withVatRate(23))
    }

    @Test
    fun timesDecimal_roundsHalfGroszUp() {
        assertEquals(Money.fromMinorUnits(13), Money.fromMinorUnits(25) * 0.5)
        assertEquals(Money.fromMinorUnits(-13), Money.fromMinorUnits(-25) * 0.5)
        assertEquals(Money.fromMinorUnits(-13), Money.fromMinorUnits(25) * -0.5)
        assertEquals(Money.fromMinorUnits(12), Money.fromMinorUnits(24) * 0.5)
    }

    @Test
    fun timesDecimal_isNotAffectedByBinaryError() {
        // As doubles, 1.00 * 1.005 is 100.49999999999999 grosze.
        assertEquals(Money.fromMinorUnits(101), Money.fromMajorUnits(1) * 1.005)
        assertEquals(Money.fromMinorUnits(3333), Money.fromMajorUnits(100) * 0.333333)
    }

    @Test
    fun timesDecimal_keepsLargeAmountsExact() {
        assertEquals(
            Money.fromMinorUnits(150_000_000_000_000),
            Money.fromMajorUnits(1_000_000_000) * 1_500.0,
        )
        assertEquals(
            Money.fromMinorUnits(149_999_999_999),
            Money.fromMinorUnits(99_999_999_999) * 1.5,
        )
    }

    @Test
    fun fromFormattedString_acceptsSeparators() {
        for (text in listOf("2000,99", "2000.99", "2 000,99", "2\u00A0000,99", "2,000.99")) {
            assertEquals(Money.fromMajorUnits(2000, 99), Money.fromFormattedString(text), text)
        }
    }

    @Test
    fun fromFormattedString_roundsHalfGroszUp() {
        assertEquals(Money.fromMinorUnits(13), Money.fromFormattedString("0,125"))
        assertEquals(Money.fromMinorUnits(101), Money.fromFormattedString("1.005"))
        assertEquals(Money.fromMinorUnits(100), Money.fromFormattedString("1.0049"))
        assertEquals(Money.fromMinorUnits(-13), Money.fromFormattedString("-0,125"))
    }

    @Test
    fun fromFormattedString_invalidInputIsZero() {
        assertEquals(Money.ZERO, Money.fromFormattedString(""))
        assertEquals(Money.ZERO, Money.fromFormattedString("abc"))
    }

    @Test
    fun fromDouble_readsApiAmounts() {
        assertEquals(Money.fromMinorUnits(12399), Money.fromDouble(123.99))
        assertEquals(Money.fromMinorUnits(-1292), Money.fromDouble(-12.92))
        assertEquals(Money.fromMinorUnits(29), Money.fromDouble(0.29))
    }

    @Test
    fun sum_addsExactly() {
        assertEquals(Money.fromMajorUnits(1), Money.sum(List(10) { Money.fromMinorUnits(10) }))
        assertEquals(Money.ZERO, Money.sum(emptyList()))
    }

    @Test
    fun toPlainString_alwaysHasTwoFractionDigits() {
        assertEquals("123.99", Money.fromMinorUnits(12399).toPlainString())
        assertEquals("5.00", Money.fromMajorUnits(5).toPlainString())
        assertEquals("-0.05", Money.fromMinorUnits(-5).toPlainString())
    }

    @Test
    fun toFormattedString_currencyDoesNotLeakIntoPlainAmounts() {
        val amount = Money.fromMinorUnits(12399)

        assertEquals("123,99", amount.toFormattedString())
        assertTrue(
            "€" in amount.toFormattedString(currencyCode = "EUR", hideCurrencySymbol = false)
        )
        assertEquals("123,99", amount.toFormattedString())
        assertEquals("-0,50", Money.fromMinorUnits(-50).toFormattedString())
    }
}
