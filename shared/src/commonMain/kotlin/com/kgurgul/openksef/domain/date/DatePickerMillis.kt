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

package com.kgurgul.openksef.domain.date

import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

/**
 * Converts between the ISO-8601 dates (`yyyy-MM-dd`) the app keeps and sends to KSeF and the epoch
 * milliseconds of the Material date picker. The picker counts days in UTC, whatever the time zone
 * of the device is.
 */
object DatePickerMillis {

    /** Returns the picker value of [isoDate], or `null` when it is not a valid ISO date. */
    fun fromIsoDate(isoDate: String): Long? = runCatching {
        LocalDate.parse(isoDate).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    }
        .getOrNull()

    fun toIsoDate(millis: Long): String =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date.toString()
}
