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

package com.kgurgul.openksef.domain.result

import com.kgurgul.openksef.common.TestDispatchersProvider
import com.kgurgul.openksef.data.SessionHolder
import com.kgurgul.openksef.data.remote.KsefApi
import com.kgurgul.openksef.data.remote.KsefAuthenticator
import com.kgurgul.openksef.data.remote.KsefCrypto
import com.kgurgul.openksef.data.repository.KsefRepository
import com.kgurgul.openksef.domain.invoice.InvoiceNumberSuggestion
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json

class SuggestInvoiceNumberInteractorTest {

    @Test
    fun issuedInvoicesRange_runsFromTheFirstDayOfTheMonthToToday() {
        val range =
            SuggestInvoiceNumberInteractor.issuedInvoicesRange(
                issueDate = LocalDate(2026, 10, 30),
                today = LocalDate(2026, 12, 21),
            )

        assertEquals(LocalDate(2026, 10, 1)..LocalDate(2026, 12, 21), range)
    }

    @Test
    fun issuedInvoicesRange_isCappedAtTheLongestRangeKsefAccepts() {
        val range =
            SuggestInvoiceNumberInteractor.issuedInvoicesRange(
                issueDate = LocalDate(2026, 3, 15),
                today = LocalDate(2026, 12, 21),
            )

        // 100 days, both ends included.
        assertEquals(LocalDate(2026, 3, 1)..LocalDate(2026, 6, 8), range)
    }

    @Test
    fun issuedInvoicesRange_futureMonth_coversOnlyItsFirstDay() {
        val range =
            SuggestInvoiceNumberInteractor.issuedInvoicesRange(
                issueDate = LocalDate(2027, 1, 10),
                today = LocalDate(2026, 12, 21),
            )

        assertEquals(LocalDate(2027, 1, 1)..LocalDate(2027, 1, 1), range)
    }

    @Test
    fun suggestion_readsEveryPageOfIssuedInvoices() = runTest {
        val requestedPages = mutableListOf<String?>()
        val interactor = createInteractor { pageOffset ->
            requestedPages += pageOffset
            if (pageOffset == "0") {
                page(hasMore = true, "1/10/2026", "4/10/2026")
            } else {
                page(hasMore = false, "2/10/2026", "9/09/2026")
            }
        }

        val suggestion =
            interactor(
                SuggestInvoiceNumberInteractor.Params(
                    issueDate = LocalDate(2026, 10, 30),
                    today = LocalDate(2026, 12, 21),
                )
            )

        assertEquals(
            InvoiceNumberSuggestion("5/10/2026", isBasedOnIssuedInvoices = true),
            suggestion,
        )
        assertEquals(listOf<String?>("0", "1"), requestedPages)
    }

    @Test
    fun suggestion_ksefUnavailable_proposesTheFirstNumberUnchecked() = runTest {
        val interactor = createInteractor { null }

        val suggestion =
            interactor(
                SuggestInvoiceNumberInteractor.Params(
                    issueDate = LocalDate(2026, 10, 30),
                    today = LocalDate(2026, 12, 21),
                )
            )

        assertEquals(
            InvoiceNumberSuggestion("1/10/2026", isBasedOnIssuedInvoices = false),
            suggestion,
        )
    }

    private fun page(hasMore: Boolean, vararg numbers: String): String =
        """{"hasMore":$hasMore,"invoices":[""" +
            numbers.joinToString(",") { """{"ksefNumber":"K-$it","invoiceNumber":"$it"}""" } +
            "]}"

    /** [pageFor] returns the JSON page for a `pageOffset`, or `null` to fail the request. */
    private fun TestScope.createInteractor(
        pageFor: (pageOffset: String?) -> String?
    ): SuggestInvoiceNumberInteractor {
        val engine = MockEngine { request ->
            val body = pageFor(request.url.parameters["pageOffset"])
            respond(
                content = body ?: "boom",
                status =
                    if (body != null) HttpStatusCode.OK else HttpStatusCode.InternalServerError,
                headers =
                    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client =
            HttpClient(engine) {
                install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
                defaultRequest { contentType(ContentType.Application.Json) }
                expectSuccess = true
            }
        val crypto =
            object : KsefCrypto {
                override fun rsaOaepSha256Encrypt(data: ByteArray, certificateDer: ByteArray) = data

                override fun secureRandomBytes(size: Int) = ByteArray(size)

                override fun aesCbcEncrypt(data: ByteArray, key: ByteArray, iv: ByteArray) = data
            }
        val repository =
            KsefRepository(
                KsefApi(client),
                SessionHolder().apply { update(accessToken = "token") },
                crypto,
                KsefAuthenticator(client, crypto),
            )
        return SuggestInvoiceNumberInteractor(
            TestDispatchersProvider(StandardTestDispatcher(testScheduler)),
            repository,
        )
    }
}
