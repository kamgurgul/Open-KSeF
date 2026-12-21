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

package com.kgurgul.openksef.domain.pdf

import com.kgurgul.openksef.domain.model.KsefEnvironment
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.char
import org.kotlincrypto.hash.sha2.SHA256

/**
 * KSeF data printed on the official visualization next to the invoice content: the bundle's
 * `additionalData` (`nrKSeF`, `qrCode`, `acDate`).
 *
 * @property ksefNumber The KSeF number shown in the header and under the QR code.
 * @property verificationLink The invoice verification link (KOD I) encoded in the QR code. `null`
 *   leaves the "Sprawdź, czy Twoja faktura znajduje się w KSeF!" section out.
 * @property ksefNumberDate The date the KSeF number was assigned (`dd.MM.yyyy`), shown as "Data
 *   nadania numeru KSeF".
 */
data class KsefPdfDetails(
    val ksefNumber: String,
    val verificationLink: String? = null,
    val ksefNumberDate: String? = null,
) {

    companion object {

        /** `{NIP}-{yyyyMMdd}-{12 hex}-{2 hex}`; the date is the day KSeF assigned the number. */
        private val KSEF_NUMBER_REGEX =
            Regex("""\d{10}-(\d{4})(\d{2})(\d{2})-[0-9A-F]{12}-[0-9A-F]{2}""")

        /** `dd-MM-yyyy`, the issue date segment of the verification link. */
        private val LINK_DATE_FORMAT = LocalDate.Format {
            day()
            char('-')
            monthNumber()
            char('-')
            year()
        }

        /**
         * Collects everything the visualization of the invoice [ksefNumber] shows. The verification
         * link needs the [environment] the invoice was sent to; without it the QR code is left out.
         */
        fun forInvoice(
            invoiceXml: String,
            ksefNumber: String,
            environment: KsefEnvironment?,
        ): KsefPdfDetails =
            KsefPdfDetails(
                ksefNumber = ksefNumber,
                verificationLink = environment?.let { verificationLink(it, invoiceXml) },
                ksefNumberDate = ksefNumberDate(ksefNumber),
            )

        /**
         * Builds the invoice verification link (KOD I): `{verificationBaseUrl}/invoice/{seller
         * NIP}/{P_1 as dd-MM-yyyy}/{SHA-256 of the invoice file, Base64URL without padding}`.
         *
         * KSeF requires the invoice XML to be UTF-8, so hashing the UTF-8 bytes of [invoiceXml]
         * reproduces the hash of the file KSeF stores. Returns `null` when the document has no
         * seller NIP or a valid issue date (`P_1`).
         */
        @OptIn(ExperimentalEncodingApi::class)
        fun verificationLink(environment: KsefEnvironment, invoiceXml: String): String? {
            val root = runCatching { MiniXml.parse(invoiceXml) }.getOrNull() ?: return null
            val sellerNip =
                root.child("Podmiot1")?.child("DaneIdentyfikacyjne")?.childText("NIP")
                    ?: return null
            val issueDate =
                root.child("Fa")?.childText("P_1")?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                } ?: return null

            val digest = SHA256().apply { update(invoiceXml.encodeToByteArray()) }.digest()
            val hash = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(digest)
            val date = LINK_DATE_FORMAT.format(issueDate)
            return "${environment.verificationBaseUrl}/invoice/$sellerNip/$date/$hash"
        }

        /** The assignment date encoded in [ksefNumber] as `dd.MM.yyyy`, or `null` if malformed. */
        fun ksefNumberDate(ksefNumber: String): String? {
            val match = KSEF_NUMBER_REGEX.matchEntire(ksefNumber.trim()) ?: return null
            val (year, month, day) = match.destructured
            val valid = runCatching { LocalDate.parse("$year-$month-$day") }.isSuccess
            return if (valid) "$day.$month.$year" else null
        }
    }
}
