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
import java.time.ZoneId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper

/**
 * Renders the official sample invoice from CIRFMF/ksef-pdf-generator (`assets/invoice.xml`) with
 * the real bundle in QuickJS. The expected texts are what the same bundle produces in a browser.
 */
class JvmKsefWebPdfRendererTest {

    private val renderer = JvmKsefWebPdfRenderer(zone = ZoneId.of("Europe/Warsaw"))

    @AfterTest
    fun tearDown() {
        renderer.close()
    }

    @Test
    fun render_producesTheOfficialVisualizationOfTheSampleInvoice() =
        runTest(timeout = TIMEOUT) {
            val pdf = renderer.render(sampleInvoice(), KsefPdfDetails(KSEF_NUMBER))

            Loader.loadPDF(pdf).use { document ->
                assertEquals(3, document.numberOfPages)
                assertTrue(document.documentInformation.producer.contains("ksef-pdf-generator"))
                val text = PDFTextStripper().getText(document)
                listOf(
                        "Krajowy System e-Faktur",
                        "FA/YUCFO-4342344706/03/2026",
                        "Numer KSeF: $KSEF_NUMBER",
                        "Nazwa: Bartkowiak, Dróżdż and Górecki",
                        "Data wystawienia, z zastrzeżeniem art. 106na ust. 1 ustawy: 31.10.2025",
                        "03.10.2025",
                        "20,41 1 szt. 23% 20,41",
                        "Data zapłaty: 31.10.2025",
                        "Forma płatności: Mobilna",
                        "Wytworzona w: Generator danych (ksef-pdf-generator",
                    )
                    .forEach { expected ->
                        assertTrue(expected in text, "Missing \"$expected\" in:\n$text")
                    }
                // Without a verification link the bundle leaves the QR code section out.
                assertFalse(QR_HEADER in text, text)
                assertFalse("Data nadania numeru KSeF" in text, text)
            }
        }

    @Test
    fun render_withDetails_addsTheVerificationQrCodeAndTheKsefNumberDate() =
        runTest(timeout = TIMEOUT) {
            val xml = sampleInvoice()
            val details = KsefPdfDetails.forInvoice(xml, KSEF_NUMBER, KsefEnvironment.TEST)

            val pdf = renderer.render(xml, details)

            Loader.loadPDF(pdf).use { document ->
                val text = PDFTextStripper().getText(document)
                listOf(
                        "Data nadania numeru KSeF: 08.08.2025",
                        QR_HEADER,
                        "https://qr-test.ksef.mf.gov.pl/invoice/",
                    )
                    .forEach { expected ->
                        assertTrue(expected in text, "Missing \"$expected\" in:\n$text")
                    }
            }
        }

    @Test
    fun render_reportsTheBundleErrorForUnknownDocumentsAndKeepsWorking() =
        runTest(timeout = TIMEOUT) {
            val error =
                assertFailsWith<IllegalStateException> {
                    renderer.render("<Dokument/>", KsefPdfDetails(KSEF_NUMBER))
                }
            assertEquals("Unknown XML Version: undefined", error.message)

            val pdf = renderer.render(sampleInvoice(), KsefPdfDetails(KSEF_NUMBER))

            assertEquals("%PDF-", pdf.copyOfRange(0, 5).decodeToString())
        }

    @Test
    fun render_recoversAfterACancelledRender() =
        runTest(timeout = TIMEOUT) {
            // Load the bundle first so the timeout below interrupts the render itself.
            renderer.render(sampleInvoice(), KsefPdfDetails(KSEF_NUMBER))
            val cancelled =
                withContext(Dispatchers.Default) {
                    withTimeoutOrNull(100.milliseconds) {
                        renderer.render(sampleInvoice(), KsefPdfDetails(KSEF_NUMBER))
                    }
                }
            assertNull(cancelled)

            val pdf = renderer.render(sampleInvoice(), KsefPdfDetails(KSEF_NUMBER))

            assertEquals("%PDF-", pdf.copyOfRange(0, 5).decodeToString())
        }

    @Test
    fun invoicePdfFileName_sanitizesTheKsefNumber() {
        assertEquals(
            "invoice_5265877635-20250808-9231003CA67B-BE.pdf",
            invoicePdfFileName(KSEF_NUMBER),
        )
        assertEquals("invoice_a_b_c.pdf", invoicePdfFileName("a/b\\c"))
        assertEquals("invoice_invoice.pdf", invoicePdfFileName(" "))
    }

    private fun sampleInvoice(): String =
        checkNotNull(javaClass.getResourceAsStream("/ksefpdf/official-sample-invoice.xml")).use {
            it.readBytes().decodeToString()
        }

    private companion object {
        const val KSEF_NUMBER = "5265877635-20250808-9231003CA67B-BE"
        const val QR_HEADER = "Sprawdź, czy Twoja faktura znajduje się w KSeF!"
        val TIMEOUT = 60.seconds
    }
}
