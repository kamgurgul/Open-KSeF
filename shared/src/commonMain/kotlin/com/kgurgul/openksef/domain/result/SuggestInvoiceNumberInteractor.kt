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

import com.kgurgul.openksef.common.IDispatchersProvider
import com.kgurgul.openksef.data.remote.KsefApi
import com.kgurgul.openksef.data.repository.KsefRepository
import com.kgurgul.openksef.domain.ResultInteractor
import com.kgurgul.openksef.domain.invoice.InvoiceNumberSuggestion
import com.kgurgul.openksef.domain.invoice.InvoiceNumbering
import com.kgurgul.openksef.domain.model.InvoiceSubjectType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * Proposes the next invoice number (see [InvoiceNumbering]) from the invoices the seller already
 * issued in KSeF, including those sent by other systems. When KSeF cannot be queried it proposes
 * the first number of the month.
 */
class SuggestInvoiceNumberInteractor(
    dispatchersProvider: IDispatchersProvider,
    private val ksefRepository: KsefRepository,
) : ResultInteractor<SuggestInvoiceNumberInteractor.Params, InvoiceNumberSuggestion>() {

    override val dispatcher = dispatchersProvider.io

    override suspend fun doWork(params: Params): InvoiceNumberSuggestion {
        val numbers = issuedInvoiceNumbers(params.issueDate, params.today)
        return InvoiceNumberSuggestion(
            number = InvoiceNumbering.next(numbers.orEmpty(), params.issueDate),
            isBasedOnIssuedInvoices = numbers != null,
        )
    }

    /**
     * Numbers of the invoices issued in [issuedInvoicesRange], `null` when KSeF can't be queried.
     */
    private suspend fun issuedInvoiceNumbers(
        issueDate: LocalDate,
        today: LocalDate,
    ): List<String>? {
        val range = issuedInvoicesRange(issueDate, today)
        val numbers = mutableListOf<String>()
        var pageIndex = 0
        do {
            val page =
                ksefRepository
                    .getInvoices(
                        dateFrom = range.start.toString(),
                        dateTo = range.endInclusive.toString(),
                        pageSize = KsefApi.MAX_PAGE_SIZE,
                        pageIndex = pageIndex,
                        subjectType = InvoiceSubjectType.ISSUED,
                    )
                    .getOrElse {
                        return null
                    }
            numbers += page.items.map { it.invoiceNumber }
            pageIndex++
        } while (page.hasMore && pageIndex < MAX_PAGES)
        return numbers
    }

    /** @property today the last day the invoices could have been sent */
    data class Params(val issueDate: LocalDate, val today: LocalDate)

    internal companion object {
        /** Up to 5000 invoices a month, far more than this app is made for. */
        private const val MAX_PAGES = 20

        /**
         * KSeF acceptance dates that can hold the invoices of the month of [issueDate]. An invoice
         * can only be sent from its issue date on, but it can be sent later, so the range runs from
         * the first day of the month up to [today], within the longest range KSeF accepts.
         */
        fun issuedInvoicesRange(issueDate: LocalDate, today: LocalDate): ClosedRange<LocalDate> {
            val from = LocalDate(issueDate.year, issueDate.month, 1)
            val longest = from.plus(KsefRepository.MAX_DATE_RANGE_DAYS - 1, DateTimeUnit.DAY)
            return from..minOf(maxOf(today, from), longest)
        }
    }
}
