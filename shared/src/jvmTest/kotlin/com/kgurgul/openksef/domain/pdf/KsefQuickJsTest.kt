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
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/**
 * Covers the browser environment the desktop QuickJS engine provides for the official KSeF bundle.
 * Expected values come from Node.js with full ICU and `TZ=Europe/Warsaw`, i.e. what a browser
 * renders.
 */
class KsefQuickJsTest {

    @Test
    fun intlDateTimeFormat_matchesIcuPolishFormatAcrossDaylightSavingChanges() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    (() => {
                        const base = { timeZone: "Europe/Warsaw", year: "numeric", month: "2-digit", day: "2-digit" };
                        const withTime = { ...base, hour: "2-digit", minute: "2-digit" };
                        const withSeconds = { ...withTime, second: "2-digit" };
                        return ${jsStringArray(DATE_INPUTS)}.map((input) => {
                            const date = new Date(input);
                            return [input, base, withTime, withSeconds]
                                .map((o, i) => i === 0 ? o : new Intl.DateTimeFormat("pl-PL", o).format(date))
                                .join(" | ");
                        }).join("\n");
                    })()
                    """
            )
        }

        assertEquals(
            """
            2025-03-30T00:59:59Z | 30.03.2025 | 30.03.2025, 01:59 | 30.03.2025, 01:59:59
            2025-03-30T01:00:00Z | 30.03.2025 | 30.03.2025, 03:00 | 30.03.2025, 03:00:00
            2025-10-26T00:59:59Z | 26.10.2025 | 26.10.2025, 02:59 | 26.10.2025, 02:59:59
            2025-10-26T01:00:00Z | 26.10.2025 | 26.10.2025, 02:00 | 26.10.2025, 02:00:00
            2025-08-08T22:30:00Z | 09.08.2025 | 09.08.2025, 00:30 | 09.08.2025, 00:30:00
            2025-12-31T23:30:00Z | 01.01.2026 | 01.01.2026, 00:30 | 01.01.2026, 00:30:00
            2025-08-08 | 08.08.2025 | 08.08.2025, 02:00 | 08.08.2025, 02:00:00
            2025-08-08T10:15:00 | 08.08.2025 | 08.08.2025, 10:15 | 08.08.2025, 10:15:00
            2026-02-28T23:59:59.999Z | 01.03.2026 | 01.03.2026, 00:59 | 01.03.2026, 00:59:59
            2025-08-08T09:30:00+02:00 | 08.08.2025 | 08.08.2025, 09:30 | 08.08.2025, 09:30:00
            """
                .trimIndent(),
            actual,
        )
    }

    @Test
    fun intlDateTimeFormat_supportsOtherPolishShapes() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    (() => {
                        const date = new Date("2025-08-08T07:05:09Z");
                        const f = (o) => new Intl.DateTimeFormat("pl-PL", o).format(date);
                        return [
                            f(),
                            f({ year: "numeric", month: "numeric", day: "numeric" }),
                            f({ hour: "2-digit", minute: "2-digit" }),
                            f({ hour: "2-digit", minute: "2-digit", second: "2-digit", timeZone: "UTC" }),
                        ].join(" | ");
                    })()
                    """
            )
        }

        assertEquals("8.08.2025 | 8.08.2025 | 09:05 | 07:05:09", actual)
    }

    @Test
    fun intl_rejectsWhatTheShimCannotReproduce() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    [
                        () => new Intl.DateTimeFormat("pl-PL", { month: "long" }),
                        () => new Intl.DateTimeFormat("pl-PL", { weekday: "short" }),
                        () => new Intl.DateTimeFormat("en-US", { year: "numeric", month: "2-digit", day: "2-digit" }),
                        () => new Intl.DateTimeFormat("pl-PL", { timeZone: "Mars/Base" }).format(new Date(0)),
                        () => new Intl.NumberFormat("pl-PL"),
                    ].map((create) => {
                        try { create(); return "created"; } catch (e) { return e instanceof Error ? "error" : "?"; }
                    }).join(",")
                    """
            )
        }

        assertEquals("error,error,error,error,error", actual)
    }

    @Test
    fun intlPluralRules_followPolishAndEnglishRules() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    [
                        [0, 1, 2, 5, 12, 22, 25, 1.5].map((n) => new Intl.PluralRules("pl").select(n)).join(" "),
                        [0, 1, 2, 1.5].map((n) => new Intl.PluralRules("en").select(n)).join(" "),
                    ].join(" / ")
                    """
            )
        }

        assertEquals("many one few many many few many other / other one other other", actual)
    }

    @Test
    fun date_parsesOffsetLessDateTimesInTheHostZone() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    [
                        "2025-08-08T10:15:00",
                        "2025-01-15T10:15:00",
                        "2025-08-08T10:15",
                        "2026-03-22T03:27:54.0792168",
                        "2025-08-08",
                        "2025-08-08T10:15:00Z",
                        "2025-08-08T10:15:00+05:00",
                    ].map((s) => new Date(s).toISOString()).join(" ")
                    """
            )
        }

        assertEquals(
            "2025-08-08T08:15:00.000Z 2025-01-15T09:15:00.000Z 2025-08-08T08:15:00.000Z " +
                "2026-03-22T02:27:54.079Z 2025-08-08T00:00:00.000Z 2025-08-08T10:15:00.000Z " +
                "2025-08-08T05:15:00.000Z",
            actual,
        )
    }

    @Test
    fun date_resolvesDaylightSavingGapAndOverlapLikeEcmaScript() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    [new Date("2025-03-30T02:30:00"), new Date("2025-10-26T02:30:00")]
                        .map((d) => d.toISOString()).join(" ")
                    """
            )
        }

        assertEquals("2025-03-30T01:30:00.000Z 2025-10-26T00:30:00.000Z", actual)
    }

    @Test
    fun date_localConstructorAndGettersUseTheHostZone() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    (() => {
                        const newYear = new Date("2025-12-31T23:30:00Z");
                        return JSON.stringify([
                            new Date(2025, 7, 8, 10, 15).toISOString(),
                            new Date(2025, 0, 15).toISOString(),
                            new Date(2025, 12, 1).toISOString(),
                            Date.parse("2025-08-08T10:15:00"),
                            new Date("2025-08-08T08:15:00Z").getHours(),
                            new Date("2025-01-15T08:15:00Z").getHours(),
                            new Date("2025-01-15T00:00:00Z").getTimezoneOffset(),
                            new Date("2025-08-08T00:00:00Z").getTimezoneOffset(),
                            [newYear.getDate(), newYear.getMonth(), newYear.getFullYear(), newYear.getDay()],
                            new Date(NaN).getHours(),
                            new Date() instanceof Date,
                            typeof Date(),
                        ]);
                    })()
                    """
            )
        }

        assertEquals(
            """["2025-08-08T08:15:00.000Z","2025-01-14T23:00:00.000Z","2025-12-31T23:00:00.000Z",""" +
                """1754640900000,10,9,-60,-120,[1,0,2026,4],null,true,"string"]""",
            actual,
        )
    }

    @Test
    fun date_followsTheConfiguredZone() = runTest {
        val actual =
            withEnvironment(ZoneId.of("America/New_York")) { js ->
                js.evaluate<String>(
                    """new Date("2025-08-08T10:15:00").toISOString() + " " + new Date(0).getHours()"""
                )
            }

        assertEquals("2025-08-08T14:15:00.000Z 19", actual)
    }

    @Test
    fun textEncoding_roundTripsUnicodeAndDecodesOtherEncodings() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    (() => {
                        const text = "Zażółć gęślą jaźń 😀 <x/>";
                        const bytes = new TextEncoder().encode(text);
                        return JSON.stringify([
                            bytes.length,
                            new TextDecoder().decode(bytes) === text,
                            new TextDecoder("utf-8").decode(new Uint8Array([0xef, 0xbb, 0xbf, 0x41])),
                            new TextDecoder("utf-16le").decode(new Uint8Array([0xff, 0xfe, 0x3c, 0, 0x7a, 0x01])),
                            new TextDecoder("utf-16be").decode(new Uint8Array([0, 0x3c, 0x01, 0x7a])),
                            new TextDecoder("ascii").decode(new Uint8Array([0x41, 0x42])),
                            atob(btoa("abÿc")) === "abÿc",
                        ]);
                    })()
                    """
            )
        }

        assertEquals("""[36,true,"A","<ź","<ź","AB",true]""", actual)
    }

    @Test
    fun fileReader_readsBlobSlicesAndText() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    await (async () => {
                        const file = new File(["<a>zażółć</a>"], "invoice.xml", { type: "application/xml" });
                        const head = Array.from(new Uint8Array(await file.slice(0, 4).arrayBuffer()));
                        const text = await new Promise((resolve, reject) => {
                            const reader = new FileReader();
                            reader.onload = (event) => resolve(event.target.result);
                            reader.onerror = reject;
                            reader.readAsText(file, "utf-8");
                        });
                        return JSON.stringify([file.name, file.size, file.type, head, text]);
                    })()
                    """
            )
        }

        assertEquals(
            """["invoice.xml",17,"application/xml",[60,97,62,122],"<a>zażółć</a>"]""",
            actual,
        )
    }

    @Test
    fun setTimeout_runsCallbacksAfterTheDelayAndHonoursClearTimeout() = runTest {
        val actual = withEnvironment { js ->
            js.evaluate<String>(
                """
                    await new Promise((resolve) => {
                        const calls = [];
                        const cancelled = setTimeout(() => calls.push("cancelled"), 5);
                        clearTimeout(cancelled);
                        setTimeout((value) => calls.push(value), 20, "late");
                        setTimeout(() => calls.push("early"), 0);
                        setTimeout(() => resolve(calls.join(",")), 60);
                    })
                    """
            )
        }

        assertEquals("early,late", actual)
    }

    private suspend fun <T> withEnvironment(
        zone: ZoneId = WARSAW,
        block: suspend (QuickJs) -> T,
    ): T {
        val dispatcher = KsefQuickJs.newDispatcher()
        return try {
            withContext(dispatcher) {
                KsefQuickJs.create(dispatcher, zone).use { js -> block(js) }
            }
        } finally {
            dispatcher.close()
        }
    }

    private fun jsStringArray(values: List<String>): String =
        values.joinToString(prefix = "[", postfix = "]") { jsStringLiteral(it) }

    private companion object {
        val WARSAW: ZoneId = ZoneId.of("Europe/Warsaw")

        val DATE_INPUTS =
            listOf(
                "2025-03-30T00:59:59Z",
                "2025-03-30T01:00:00Z",
                "2025-10-26T00:59:59Z",
                "2025-10-26T01:00:00Z",
                "2025-08-08T22:30:00Z",
                "2025-12-31T23:30:00Z",
                "2025-08-08",
                "2025-08-08T10:15:00",
                "2026-02-28T23:59:59.999Z",
                "2025-08-08T09:30:00+02:00",
            )
    }
}
