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

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay

/**
 * Sets up the embedded QuickJS engine that runs the official KSeF visualization bundle on desktop.
 *
 * QuickJS is a bare ECMAScript engine, so [ENV_RESOURCE] supplies the browser APIs the bundle
 * touches (`File`, `FileReader`, `TextDecoder`, timers, a narrow `Intl`, ...). Date and time-zone
 * logic is delegated to `java.time` through `__host*` functions, using [ZoneId] as the local zone.
 */
internal object KsefQuickJs {

    private const val ENV_RESOURCE = "/ksefpdf/quickjs-env.js"

    /** Native stack of the JS thread; only reserved address space until used. */
    private const val JS_THREAD_STACK_BYTES = 16L * 1024 * 1024

    /** QuickJS raises a `RangeError` past this depth, well before the thread stack runs out. */
    private const val JS_MAX_STACK_BYTES = 4L * 1024 * 1024

    /**
     * A single daemon thread with a large native stack. All QuickJS work (evaluation and the
     * runtime's async jobs) runs on it, so deeply nested layouts cannot overflow a small pool
     * stack.
     */
    fun newDispatcher(): ExecutorCoroutineDispatcher =
        Executors.newSingleThreadExecutor { task ->
                Thread(null, task, "ksef-pdf-js", JS_THREAD_STACK_BYTES).apply { isDaemon = true }
            }
            .asCoroutineDispatcher()

    /**
     * Creates a QuickJS runtime with the browser environment installed. Call it on [dispatcher],
     * which also runs the runtime's async jobs. The caller owns (and must close) the result.
     */
    suspend fun create(dispatcher: CoroutineDispatcher, zone: ZoneId): QuickJs {
        val js = QuickJs.create(dispatcher)
        try {
            js.maxStackSize = JS_MAX_STACK_BYTES
            js.asyncFunction("__hostDelay") { args -> delay(args.long(0).milliseconds) }
            js.function("__hostFormatDate") { args ->
                formatDate(args.long(0), args[1] as String, args[2] as String, zone)
            }
            js.function("__hostZoneOffset") { args -> zoneOffsetMinutes(args.long(0), zone) }
            js.function("__hostLocalToEpoch") { args -> localToEpochMillis(args.long(0), zone) }
            js.evaluate<Any?>(environmentJs, "quickjs-env.js")
        } catch (e: Throwable) {
            js.close()
            throw e
        }
        return js
    }

    private val environmentJs: String by lazy {
        val stream =
            KsefQuickJs::class.java.getResourceAsStream(ENV_RESOURCE)
                ?: error("Missing $ENV_RESOURCE on the classpath")
        stream.use { it.readBytes().decodeToString() }
    }

    /** Formats [epochMillis] with a `java.time` [pattern]; an empty [timeZone] means [zone]. */
    private fun formatDate(
        epochMillis: Long,
        timeZone: String,
        pattern: String,
        zone: ZoneId,
    ): String =
        DateTimeFormatter.ofPattern(pattern, Locale.ROOT)
            .withZone(if (timeZone.isEmpty()) zone else ZoneId.of(timeZone))
            .format(Instant.ofEpochMilli(epochMillis))

    /** `Date#getTimezoneOffset` semantics: minutes to add to local time to get UTC. */
    private fun zoneOffsetMinutes(epochMillis: Long, zone: ZoneId): Int =
        -zone.rules.getOffset(Instant.ofEpochMilli(epochMillis)).totalSeconds / 60

    /**
     * Converts a local wall-clock time (encoded as if it were UTC) to an epoch instant. Gaps
     * resolve forward and overlaps to the earlier offset, as ECMAScript requires.
     */
    private fun localToEpochMillis(wallMillis: Long, zone: ZoneId): Double {
        val wall = LocalDateTime.ofInstant(Instant.ofEpochMilli(wallMillis), ZoneOffset.UTC)
        return wall.atZone(zone).toInstant().toEpochMilli().toDouble()
    }

    private fun Array<Any?>.long(index: Int): Long = (this[index] as Number).toLong()
}
