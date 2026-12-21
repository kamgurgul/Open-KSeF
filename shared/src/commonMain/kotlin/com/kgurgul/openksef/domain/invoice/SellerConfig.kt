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

/**
 * The user's own seller details, used to pre-fill the seller section of new invoices.
 *
 * @property address The address, one part per line: the street, then the postal code and town.
 * @property bankAccount The account number buyers pay to, as typed (it may contain spaces).
 * @property bankSwift The optional SWIFT/BIC code, needed for payments from abroad.
 * @property placeOfIssue The optional default place of issue (`P_1M`), usually the seller's town.
 * @property regon The optional REGON, printed with the seller's full name in the footer registers.
 */
data class SellerConfig(
    val name: String = "",
    val address: String = "",
    val bankAccount: String = "",
    val bankSwift: String = "",
    val bankName: String = "",
    val placeOfIssue: String = "",
    val regon: String = "",
)
