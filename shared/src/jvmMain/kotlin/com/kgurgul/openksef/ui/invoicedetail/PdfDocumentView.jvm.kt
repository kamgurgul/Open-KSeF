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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kgurgul.openksef.common.PlatformVerticalScrollbar
import com.kgurgul.openksef.ui.components.LoadingIndicator
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.pdf_page
import openksef.shared.generated.resources.pdf_preview_error
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import org.jetbrains.compose.resources.stringResource

/**
 * Desktop PDF preview. Pages are rasterized with PDFBox on demand, at the width they are shown at,
 * and listed in a scrollable column.
 */
@Composable
actual fun PdfDocumentView(pdfBytes: ByteArray, modifier: Modifier) {
    val preview by
        produceState<PdfPreview>(initialValue = PdfPreview.Loading, pdfBytes) {
            val document = PdfPreviewDocument.load(pdfBytes)
            value = document?.let { PdfPreview.Loaded(it) } ?: PdfPreview.Failed
            awaitDispose { document?.close() }
        }

    BoxWithConstraints(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        when (val current = preview) {
            PdfPreview.Loading -> LoadingIndicator(modifier = Modifier.align(Alignment.Center))

            PdfPreview.Failed ->
                Text(
                    text = stringResource(Res.string.pdf_preview_error),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )

            is PdfPreview.Loaded -> {
                val document = current.document
                val pageWidth =
                    (maxWidth - PAGE_SPACING * 2).coerceIn(MIN_PAGE_WIDTH, MAX_PAGE_WIDTH)
                val pageWidthPx = with(LocalDensity.current) { pageWidth.roundToPx() }
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(PAGE_SPACING),
                    verticalArrangement = Arrangement.spacedBy(PAGE_SPACING),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items(count = document.pageCount) { index ->
                        PdfPage(
                            document = document,
                            index = index,
                            width = pageWidth,
                            widthPx = pageWidthPx,
                        )
                    }
                }
                PlatformVerticalScrollbar(listState)
            }
        }
    }
}

@Composable
private fun PdfPage(document: PdfPreviewDocument, index: Int, width: Dp, widthPx: Int) {
    // Rendering in steps avoids re-rasterizing on every pixel while the window is being resized.
    val renderWidthPx =
        (widthPx + RENDER_WIDTH_STEP_PX - 1) / RENDER_WIDTH_STEP_PX * RENDER_WIDTH_STEP_PX
    val image by
        produceState<ImageBitmap?>(initialValue = null, document, index, renderWidthPx) {
            document.renderPage(index, renderWidthPx)?.let { value = it }
        }
    Box(
        modifier =
            Modifier.width(width)
                .aspectRatio(document.aspectRatio(index))
                .shadow(2.dp)
                .background(Color.White)
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription =
                    stringResource(Res.string.pdf_page, index + 1, document.pageCount),
                contentScale = ContentScale.FillBounds,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private sealed interface PdfPreview {
    data object Loading : PdfPreview

    data object Failed : PdfPreview

    data class Loaded(val document: PdfPreviewDocument) : PdfPreview
}

/**
 * An open PDFBox document. PDFBox documents are not thread-safe, so loading, rendering and closing
 * all run in order on [pdfDispatcher].
 */
private class PdfPreviewDocument private constructor(private val document: PDDocument) {

    private val renderer = PDFRenderer(document)

    /** Page sizes in points, as displayed (rotation applied). */
    private val pageSizes: List<Pair<Float, Float>> =
        document.pages.map { page ->
            val box = page.cropBox
            if (page.rotation % 180 == 0) box.width to box.height else box.height to box.width
        }

    private var closed = false

    val pageCount: Int
        get() = pageSizes.size

    fun aspectRatio(index: Int): Float {
        val (width, height) = pageSizes[index]
        return if (width > 0f && height > 0f) width / height else A4_ASPECT_RATIO
    }

    /** Rasterizes page [index] at [widthPx] pixels wide; `null` if it cannot be rendered. */
    suspend fun renderPage(index: Int, widthPx: Int): ImageBitmap? =
        withContext(pdfDispatcher) {
            if (closed) return@withContext null
            try {
                val scale = widthPx / pageSizes[index].first
                renderer.renderImage(index, scale, ImageType.RGB).toComposeImageBitmap()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    /** Closes the document after any page that is currently rendering. */
    fun close() {
        pdfScope.launch {
            closed = true
            document.close()
        }
    }

    companion object {
        suspend fun load(bytes: ByteArray): PdfPreviewDocument? =
            withContext(pdfDispatcher) {
                try {
                    PdfPreviewDocument(Loader.loadPDF(bytes))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
    }
}

private val pdfDispatcher = Dispatchers.IO.limitedParallelism(1)
private val pdfScope = CoroutineScope(SupervisorJob() + pdfDispatcher)

private val PAGE_SPACING = 16.dp
private val MIN_PAGE_WIDTH = 120.dp
private val MAX_PAGE_WIDTH = 960.dp
private const val RENDER_WIDTH_STEP_PX = 128
private const val A4_ASPECT_RATIO = 595f / 842f
