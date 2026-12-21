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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KsefPdfDetailsTest {

    @Test
    fun verificationLink_usesSellerNipIssueDateAndUrlSafeHashOfUtf8Bytes() {
        val link = KsefPdfDetails.verificationLink(KsefEnvironment.TEST, INVOICE_XML)

        // The hash was computed independently (Python hashlib + urlsafe_b64encode); its standard
        // Base64 form contains '/', so this also checks the URL-safe alphabet and no padding.
        assertEquals(
            "https://qr-test.ksef.mf.gov.pl/invoice/1111111111/01-02-2026/" +
                "BfA5DWMXZh0b648Su_iQkTjC5oB1mJGE_bYYshqyl70",
            link,
        )
    }

    @Test
    fun verificationLink_usesTheDomainOfEachEnvironment() {
        val path = "/invoice/1111111111/01-02-2026/BfA5DWMXZh0b648Su_iQkTjC5oB1mJGE_bYYshqyl70"

        assertEquals(
            "https://qr-demo.ksef.mf.gov.pl$path",
            KsefPdfDetails.verificationLink(KsefEnvironment.DEMO, INVOICE_XML),
        )
        assertEquals(
            "https://qr.ksef.mf.gov.pl$path",
            KsefPdfDetails.verificationLink(KsefEnvironment.PRODUCTION, INVOICE_XML),
        )
    }

    @Test
    fun verificationLink_readsPrefixedElements() {
        val xml =
            """<tns:Faktura xmlns:tns="http://crd.gov.pl/wzor/2025/06/25/13775/">""" +
                "<tns:Podmiot1><tns:DaneIdentyfikacyjne><tns:NIP>2222222222</tns:NIP>" +
                "</tns:DaneIdentyfikacyjne></tns:Podmiot1>" +
                "<tns:Fa><tns:P_1>2026-12-31</tns:P_1></tns:Fa></tns:Faktura>"

        val link = KsefPdfDetails.verificationLink(KsefEnvironment.TEST, xml)

        assertEquals(
            true,
            link?.startsWith("https://qr-test.ksef.mf.gov.pl/invoice/2222222222/31-12-2026/"),
            link,
        )
    }

    @Test
    fun verificationLink_withoutSellerNipOrIssueDate_isNull() {
        val noNip = INVOICE_XML.replace("<NIP>1111111111</NIP>", "")
        val noDate = INVOICE_XML.replace("<P_1>2026-02-01</P_1>", "")
        val badDate = INVOICE_XML.replace("2026-02-01", "01.02.2026")

        assertNull(KsefPdfDetails.verificationLink(KsefEnvironment.TEST, noNip))
        assertNull(KsefPdfDetails.verificationLink(KsefEnvironment.TEST, noDate))
        assertNull(KsefPdfDetails.verificationLink(KsefEnvironment.TEST, badDate))
        assertNull(KsefPdfDetails.verificationLink(KsefEnvironment.TEST, "not xml"))
    }

    @Test
    fun ksefNumberDate_readsTheAssignmentDateFromTheNumber() {
        assertEquals(
            "23.10.2026",
            KsefPdfDetails.ksefNumberDate("9999999999-20261023-A0CB4D400000-EE"),
        )
    }

    @Test
    fun ksefNumberDate_malformedNumber_isNull() {
        assertNull(KsefPdfDetails.ksefNumberDate("KSEF-ABC-001"))
        assertNull(KsefPdfDetails.ksefNumberDate("9999999999-20261323-A0CB4D400000-EE"))
        assertNull(KsefPdfDetails.ksefNumberDate(""))
    }

    @Test
    fun forInvoice_collectsNumberLinkAndDate() {
        val details =
            KsefPdfDetails.forInvoice(
                invoiceXml = INVOICE_XML,
                ksefNumber = KSEF_NUMBER,
                environment = KsefEnvironment.TEST,
            )

        assertEquals(KSEF_NUMBER, details.ksefNumber)
        assertEquals(
            KsefPdfDetails.verificationLink(KsefEnvironment.TEST, INVOICE_XML),
            details.verificationLink,
        )
        assertEquals("01.02.2026", details.ksefNumberDate)
    }

    @Test
    fun forInvoice_unknownEnvironment_leavesTheLinkOut() {
        val details = KsefPdfDetails.forInvoice(INVOICE_XML, KSEF_NUMBER, environment = null)

        assertNull(details.verificationLink)
        assertEquals("01.02.2026", details.ksefNumberDate)
    }

    @Test
    fun generateCall_passesEveryValueAsAJsLiteral() {
        val call =
            KsefPdfHtml.generateCall(
                "<a>\"x\"</a>",
                KsefPdfDetails(
                    "NR",
                    verificationLink = "https://q/x",
                    ksefNumberDate = "01.02.2026",
                ),
            )

        assertEquals(
            """window.__ksefGenerate("<a>\"x\"</a>", "NR", "https://q/x", "01.02.2026")""",
            call,
        )
    }

    @Test
    fun generateCall_withoutLinkAndDate_passesNulls() {
        val call = KsefPdfHtml.generateCall("<a/>", KsefPdfDetails("NR"))

        assertEquals("""window.__ksefGenerate("<a/>", "NR", null, null)""", call)
    }

    private companion object {
        const val KSEF_NUMBER = "1111111111-20260201-0123456789AB-CD"

        const val INVOICE_XML =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<Faktura xmlns="http://crd.gov.pl/wzor/2025/06/25/13775/">""" +
                "<Podmiot1><DaneIdentyfikacyjne><NIP>1111111111</NIP>" +
                "<Nazwa>Sprzedawca Żółć</Nazwa></DaneIdentyfikacyjne></Podmiot1>" +
                "<Fa><P_1>2026-02-01</P_1><P_2>1/02/2026</P_2></Fa></Faktura>"
    }
}
