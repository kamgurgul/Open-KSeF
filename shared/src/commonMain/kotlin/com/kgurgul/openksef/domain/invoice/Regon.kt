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

/** The REGON statistical number written to the invoice footer registers (`TNrREGON`). */
object Regon {

    private val WEIGHTS_9 = intArrayOf(8, 9, 2, 3, 4, 5, 6, 7)
    private val WEIGHTS_14 = intArrayOf(2, 4, 8, 5, 0, 9, 7, 3, 6, 1, 2, 4, 8)

    /** Removes the spaces and dashes typed for readability, e.g. `364-915-157` → `364915157`. */
    fun normalize(raw: String): String = raw.filterNot { it.isWhitespace() || it == '-' }

    /** True when [raw] is a 9- or 14-digit REGON with a valid check digit. */
    fun isValid(raw: String): Boolean {
        val regon = normalize(raw)
        if (!regon.all { it in '0'..'9' }) return false
        val weights =
            when (regon.length) {
                9 -> WEIGHTS_9
                14 -> WEIGHTS_14
                else -> return false
            }
        val sum = weights.indices.sumOf { weights[it] * (regon[it] - '0') }
        // A remainder of 10 gives check digit 0.
        return sum % 11 % 10 == regon.last() - '0'
    }
}
