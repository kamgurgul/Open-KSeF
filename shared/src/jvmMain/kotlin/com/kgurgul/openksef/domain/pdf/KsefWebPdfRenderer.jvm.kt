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
import com.dokar.quickjs.QuickJsException
import com.dokar.quickjs.QuickJsInterruptedException
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Desktop [KsefWebPdfRenderer]. Runs the official Ministry of Finance JS bundle in an embedded
 * QuickJS engine (see [KsefQuickJs]) through the same `__ksefGenerate` bridge the mobile web views
 * use, so desktop produces the same PDF as Android and iOS.
 *
 * Loading the bundle takes a couple of seconds, so the runtime is created on the first render and
 * reused afterwards. Renders are serialized; a cancelled or interrupted render discards the runtime
 * so the next one starts from a clean state.
 *
 * @param zone local time zone of the JS engine (dates without an offset, `Date#getHours`).
 */
class JvmKsefWebPdfRenderer(private val zone: ZoneId = ZoneId.systemDefault()) :
    KsefWebPdfRenderer, AutoCloseable {

    override val isSupported: Boolean = true

    private val dispatcher = KsefQuickJs.newDispatcher()
    private val mutex = Mutex()
    private var runtime: QuickJs? = null

    override suspend fun render(invoiceXml: String, ksefReferenceNumber: String): ByteArray =
        mutex.withLock {
            withContext(dispatcher) {
                val js = runtime ?: createRuntime().also { runtime = it }
                val base64 =
                    try {
                        js.evaluate<String>(
                            renderScript(invoiceXml, ksefReferenceNumber),
                            RENDER_FILE,
                        )
                    } catch (e: QuickJsInterruptedException) {
                        discardRuntime()
                        throw e
                    } catch (e: QuickJsException) {
                        // The bundle rejected the document; the runtime itself is still usable.
                        throw IllegalStateException(e.scriptErrorMessage(), e)
                    } catch (e: Throwable) {
                        discardRuntime()
                        throw e
                    }
                decodePdfBase64(base64)
            }
        }

    /** Releases the JS runtime and its thread. Not needed for the app-wide singleton. */
    override fun close() {
        runBlocking { mutex.withLock { withContext(dispatcher) { discardRuntime() } } }
        dispatcher.close()
    }

    private suspend fun createRuntime(): QuickJs {
        val js = KsefQuickJs.create(dispatcher, zone)
        try {
            js.evaluate<Any?>(KsefPdfHtml.bundleJs(), BUNDLE_FILE)
            js.evaluate<Any?>(KsefPdfHtml.BRIDGE_JS, BRIDGE_FILE)
        } catch (e: Throwable) {
            js.close()
            throw e
        }
        return js
    }

    private fun discardRuntime() {
        runtime?.close()
        runtime = null
    }

    private fun renderScript(invoiceXml: String, ksefReferenceNumber: String): String =
        """
        await new Promise((resolve, reject) => {
            window.__ksefResult = resolve;
            window.__ksefError = (message) => reject(new Error(message));
            window.__ksefGenerate(
                ${jsStringLiteral(invoiceXml)}, ${jsStringLiteral(ksefReferenceNumber)}, null);
        })
        """

    /** First line of a QuickJS error without the `Error: ` prefix and the JS stack trace. */
    private fun QuickJsException.scriptErrorMessage(): String =
        message.orEmpty().lineSequence().first().removePrefix("Error: ").ifBlank {
            "KSeF visualization failed"
        }

    private companion object {
        const val BUNDLE_FILE = "ksef-fe-invoice-converter.umd.js"
        const val BRIDGE_FILE = "bridge.js"
        const val RENDER_FILE = "render.js"
    }
}

actual fun defaultKsefWebPdfRenderer(): KsefWebPdfRenderer = JvmKsefWebPdfRenderer()
