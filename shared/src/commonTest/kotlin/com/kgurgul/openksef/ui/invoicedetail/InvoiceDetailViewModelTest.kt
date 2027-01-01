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

package com.kgurgul.openksef.ui.invoicedetail

import com.kgurgul.openksef.common.TestDispatchersProvider
import com.kgurgul.openksef.data.SessionHolder
import com.kgurgul.openksef.data.remote.KsefApi
import com.kgurgul.openksef.data.remote.KsefAuthenticator
import com.kgurgul.openksef.data.remote.KsefCrypto
import com.kgurgul.openksef.data.repository.KsefRepository
import com.kgurgul.openksef.domain.model.KsefEnvironment
import com.kgurgul.openksef.domain.pdf.InvoicePdfExporter
import com.kgurgul.openksef.domain.pdf.InvoicePdfSharer
import com.kgurgul.openksef.domain.pdf.KsefPdfDetails
import com.kgurgul.openksef.domain.pdf.KsefWebPdfRenderer
import com.kgurgul.openksef.domain.pdf.PdfExportResult
import com.kgurgul.openksef.domain.result.GetInvoiceInteractor
import com.kgurgul.openksef.domain.result.GetSessionEnvironmentInteractor
import com.kgurgul.openksef.ui.navigation.InvoiceDetailKey
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
class InvoiceDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_carriesKsefReferenceNumber() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-ABC-001",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
            )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals("KSEF-ABC-001", state.ksefReferenceNumber)
    }

    @Test
    fun loadOnSubscribe_success_emitsInvoiceXml() = runTest {
        val xml = "<Faktura><Naglowek/></Faktura>"
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-XYZ-007",
                responseStatus = HttpStatusCode.OK,
                responseBody = xml,
            )

        val state = viewModel.uiState.first { it.invoiceXml != null }

        assertEquals(xml, state.invoiceXml)
        assertEquals(false, state.isLoading)
        assertEquals("KSEF-XYZ-007", state.ksefReferenceNumber)
    }

    @Test
    fun loadOnSubscribe_failure_emitsErrorEvent_andClearsLoading() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-FAIL-001",
                responseStatus = HttpStatusCode.InternalServerError,
                responseBody = "boom",
            )

        // Keep uiState collected so the load coroutine actually runs.
        backgroundScope.launch { viewModel.uiState.collect {} }

        val event = viewModel.events.first()
        assertEquals(true, event is InvoiceDetailEvent.ShowError)

        val state = viewModel.uiState.first { !it.isLoading && it.ksefReferenceNumber.isNotEmpty() }
        assertNull(state.invoiceXml)
        assertEquals("KSEF-FAIL-001", state.ksefReferenceNumber)
    }

    @Test
    fun onRetryClick_afterFailure_loadsTheInvoice() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                firstResponseStatus = HttpStatusCode.InternalServerError,
            )
        backgroundScope.launch { viewModel.uiState.collect {} }
        assertTrue(viewModel.events.first() is InvoiceDetailEvent.ShowError)
        assertNull(viewModel.uiState.first { !it.isLoading }.invoiceXml)

        viewModel.onRetryClick()

        val state = viewModel.uiState.first { it.invoiceXml != null }
        assertEquals("<Faktura/>", state.invoiceXml)
        assertEquals(false, state.isLoading)
    }

    @Test
    fun uiState_canExportPdf_reflectsSupportedExporter() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                exporter = FakeInvoicePdfExporter(isSupported = true),
            )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(true, state.canExportPdf)
    }

    @Test
    fun uiState_canExportPdf_falseForUnsupportedExporter() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                exporter = FakeInvoicePdfExporter(isSupported = false),
            )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(false, state.canExportPdf)
    }

    @Test
    fun uiState_canPreviewPdf_reflectsSupportedWebRenderer() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                webRenderer = FakeKsefWebPdfRenderer(isSupported = true),
            )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(true, state.canPreviewPdf)
    }

    @Test
    fun uiState_canPreviewPdf_falseForUnsupportedWebRenderer() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                webRenderer = FakeKsefWebPdfRenderer(isSupported = false),
            )

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(false, state.canPreviewPdf)
    }

    @Test
    fun load_renderSuccess_setsPdfBytes() = runTest {
        val bytes = byteArrayOf(1, 2, 3)
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                webRenderer = FakeKsefWebPdfRenderer(isSupported = true, result = bytes),
            )
        backgroundScope.launch { viewModel.uiState.collect {} }

        val state = viewModel.uiState.first { it.pdfBytes != null }

        assertEquals(false, state.isPdfLoading)
        assertEquals(false, state.isPdfError)
        assertTrue(state.canDownload)
        assertEquals(bytes.toList(), state.pdfBytes?.toList())
    }

    @Test
    fun load_render_passesKsefNumberDateAndVerificationLinkOfTheSessionEnvironment() = runTest {
        val renderer = FakeKsefWebPdfRenderer(isSupported = true, result = byteArrayOf(1))
        val viewModel =
            createViewModel(
                ksefRef = KSEF_NUMBER,
                responseStatus = HttpStatusCode.OK,
                responseBody = INVOICE_XML,
                webRenderer = renderer,
                environment = KsefEnvironment.PRODUCTION,
            )
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.uiState.first { it.pdfBytes != null }

        val details = renderer.renderedDetails.single()
        assertEquals(KSEF_NUMBER, details.ksefNumber)
        assertEquals("23.10.2026", details.ksefNumberDate)
        assertEquals(
            KsefPdfDetails.verificationLink(KsefEnvironment.PRODUCTION, INVOICE_XML),
            details.verificationLink,
        )
        assertTrue(
            details.verificationLink
                .orEmpty()
                .startsWith("https://qr.ksef.mf.gov.pl/invoice/1111111111/21-10-2026/"),
            details.verificationLink,
        )
    }

    @Test
    fun load_render_documentWithoutSellerNip_rendersWithoutVerificationLink() = runTest {
        val renderer = FakeKsefWebPdfRenderer(isSupported = true, result = byteArrayOf(1))
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                webRenderer = renderer,
            )
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.uiState.first { it.pdfBytes != null }

        assertEquals(KsefPdfDetails(ksefNumber = "KSEF-1"), renderer.renderedDetails.single())
    }

    @Test
    fun load_renderFailure_setsPdfErrorAndEmitsEvent() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                webRenderer =
                    FakeKsefWebPdfRenderer(
                        isSupported = true,
                        error = IllegalStateException("render boom"),
                    ),
            )
        backgroundScope.launch { viewModel.uiState.collect {} }

        val event = viewModel.events.first()
        assertTrue(event is InvoiceDetailEvent.ShowError)

        val state = viewModel.uiState.first { it.isPdfError }
        assertNull(state.pdfBytes)
        assertEquals(false, state.isPdfLoading)
    }

    @Test
    fun onDownloadClick_success_emitsPdfSaved() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                webRenderer = FakeKsefWebPdfRenderer(isSupported = true, result = byteArrayOf(9)),
                sharer = FakeInvoicePdfSharer(PdfExportResult.Success("invoice.pdf")),
            )
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.uiState.first { it.pdfBytes != null }

        viewModel.onDownloadClick()

        assertEquals(InvoiceDetailEvent.PdfSaved, viewModel.events.first())
    }

    @Test
    fun onDownloadClick_failure_emitsShowError() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-1",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                webRenderer = FakeKsefWebPdfRenderer(isSupported = true, result = byteArrayOf(9)),
                sharer = FakeInvoicePdfSharer(PdfExportResult.Failure("disk full")),
            )
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.uiState.first { it.pdfBytes != null }

        viewModel.onDownloadClick()

        assertTrue(viewModel.events.first() is InvoiceDetailEvent.ShowError)
    }

    @Test
    fun onExportPdfClick_success_emitsPdfExportedEvent() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-OK",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                exporter = FakeInvoicePdfExporter(result = PdfExportResult.Success("invoice.pdf")),
            )
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.uiState.first { it.invoiceXml != null }

        viewModel.onExportPdfClick()

        assertEquals(InvoiceDetailEvent.PdfExported, viewModel.events.first())
    }

    @Test
    fun onExportPdfClick_failure_emitsShowErrorEvent() = runTest {
        val viewModel =
            createViewModel(
                ksefRef = "KSEF-ERR",
                responseStatus = HttpStatusCode.OK,
                responseBody = "<Faktura/>",
                exporter = FakeInvoicePdfExporter(result = PdfExportResult.Failure("disk full")),
            )
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.uiState.first { it.invoiceXml != null }

        viewModel.onExportPdfClick()

        assertEquals(true, viewModel.events.first() is InvoiceDetailEvent.ShowError)
    }

    private fun createViewModel(
        ksefRef: String,
        responseStatus: HttpStatusCode,
        responseBody: String,
        exporter: InvoicePdfExporter = FakeInvoicePdfExporter(),
        webRenderer: KsefWebPdfRenderer = FakeKsefWebPdfRenderer(isSupported = false),
        sharer: InvoicePdfSharer = FakeInvoicePdfSharer(),
        environment: KsefEnvironment = KsefEnvironment.TEST,
        firstResponseStatus: HttpStatusCode = responseStatus,
    ): InvoiceDetailViewModel {
        var requestCount = 0
        val engine = MockEngine { _ ->
            respond(
                content = responseBody,
                status = if (requestCount++ == 0) firstResponseStatus else responseStatus,
                headers =
                    headersOf(HttpHeaders.ContentType, ContentType.Application.Xml.toString()),
            )
        }
        val client =
            HttpClient(engine) {
                install(ContentNegotiation) {
                    json(
                        Json {
                            ignoreUnknownKeys = true
                            isLenient = true
                        }
                    )
                }
                defaultRequest { contentType(ContentType.Application.Json) }
                expectSuccess = true
            }
        val sessionHolder =
            SessionHolder().apply {
                update(accessToken = "test-token", baseUrl = environment.baseUrl)
            }
        val api = KsefApi(client)
        val crypto =
            object : KsefCrypto {
                override fun rsaOaepSha256Encrypt(data: ByteArray, certificateDer: ByteArray) = data

                override fun secureRandomBytes(size: Int) = ByteArray(size)

                override fun aesCbcEncrypt(data: ByteArray, key: ByteArray, iv: ByteArray) = data
            }
        val repository =
            KsefRepository(api, sessionHolder, crypto, KsefAuthenticator(client, crypto))
        val dispatchers = TestDispatchersProvider(testDispatcher)
        return InvoiceDetailViewModel(
            key = InvoiceDetailKey(ksefRef),
            getInvoiceInteractor = GetInvoiceInteractor(dispatchers, repository),
            getSessionEnvironmentInteractor =
                GetSessionEnvironmentInteractor(dispatchers, sessionHolder),
            pdfExporter = exporter,
            webPdfRenderer = webRenderer,
            pdfSharer = sharer,
        )
    }

    private class FakeInvoicePdfExporter(
        override val isSupported: Boolean = true,
        private val result: PdfExportResult = PdfExportResult.Success("invoice.pdf"),
    ) : InvoicePdfExporter {
        override suspend fun export(
            invoiceXml: String,
            ksefReferenceNumber: String,
        ): PdfExportResult = result
    }

    private class FakeKsefWebPdfRenderer(
        override val isSupported: Boolean = true,
        private val result: ByteArray = ByteArray(0),
        private val error: Throwable? = null,
    ) : KsefWebPdfRenderer {
        val renderedDetails = mutableListOf<KsefPdfDetails>()

        override suspend fun render(invoiceXml: String, details: KsefPdfDetails): ByteArray {
            renderedDetails += details
            error?.let { throw it }
            return result
        }
    }

    private class FakeInvoicePdfSharer(
        private val result: PdfExportResult = PdfExportResult.Success("invoice.pdf")
    ) : InvoicePdfSharer {
        override suspend fun share(
            pdfBytes: ByteArray,
            ksefReferenceNumber: String,
        ): PdfExportResult = result
    }

    private companion object {
        const val KSEF_NUMBER = "1111111111-20261023-A0CB4D400000-EE"

        const val INVOICE_XML =
            """<Faktura xmlns="http://crd.gov.pl/wzor/2025/06/25/13775/">""" +
                "<Podmiot1><DaneIdentyfikacyjne><NIP>1111111111</NIP></DaneIdentyfikacyjne>" +
                "</Podmiot1><Fa><P_1>2026-10-21</P_1></Fa></Faktura>"
    }
}
