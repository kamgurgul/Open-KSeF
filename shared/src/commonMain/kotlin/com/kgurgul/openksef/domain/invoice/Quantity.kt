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

/** Parses the quantity of an invoice line (`P_8B`) as the user typed it. */
object Quantity {

    /**
     * Reads [raw] with either a comma or a dot as the decimal separator, ignoring spaces: `1,5` and
     * `1.5` are both 1.5. Returns `null` when it is not a finite number.
     */
    fun parse(raw: String): Double? =
        raw.filterNot { it.isWhitespace() }
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it.isFinite() }
}
