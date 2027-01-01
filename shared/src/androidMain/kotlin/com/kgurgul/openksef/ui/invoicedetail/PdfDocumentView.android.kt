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

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.kgurgul.openksef.ui.components.LoadingIndicator
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.action_zoom_in
import openksef.shared.generated.resources.action_zoom_out
import openksef.shared.generated.resources.pdf_page
import openksef.shared.generated.resources.pdf_preview_error
import org.jetbrains.compose.resources.stringResource

/** Android PDF preview. Pages are rasterized on demand, only when they are scrolled into view. */
@Composable
actual fun PdfDocumentView(pdfBytes: ByteArray, modifier: Modifier) {
    val context = LocalContext.current
    val preview by
        produceState<PdfPreview>(initialValue = PdfPreview.Loading, pdfBytes) {
            var document: PdfPreviewDocument? = null
            try {
                withContext(pdfDispatcher) { document = PdfPreviewDocument.open(context, pdfBytes) }
                value = document?.let { PdfPreview.Loaded(it) } ?: PdfPreview.Failed
                awaitCancellation()
            } finally {
                document?.close()
            }
        }

    Box(modifier = modifier) {
        when (val current = preview) {
            PdfPreview.Loading -> LoadingIndicator(modifier = Modifier.align(Alignment.Center))

            PdfPreview.Failed ->
                Text(
                    text = stringResource(Res.string.pdf_preview_error),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )

            is PdfPreview.Loaded ->
                PdfPages(document = current.document, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun PdfPages(document: PdfPreviewDocument, modifier: Modifier = Modifier) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun zoomBy(zoomChange: Float, centroid: Offset, panChange: Offset) {
        val newScale = (scale * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val appliedZoom = newScale / scale
        val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
        val maxX = containerSize.width * (newScale - 1f) / 2f
        val maxY = containerSize.height * (newScale - 1f) / 2f
        val zoomedOffset = (centroid - center) * (1f - appliedZoom) + offset * appliedZoom
        scale = newScale
        offset =
            Offset(
                x = (zoomedOffset.x + panChange.x).coerceIn(-maxX, maxX),
                y = (zoomedOffset.y + panChange.y).coerceIn(-maxY, maxY),
            )
    }

    /** Zooms for users who can't pinch; `false` at the end of the zoom range. */
    fun zoomStep(zoomChange: Float): Boolean {
        val previousScale = scale
        zoomBy(
            zoomChange = zoomChange,
            centroid = Offset(containerSize.width / 2f, containerSize.height / 2f),
            panChange = Offset.Zero,
        )
        return scale != previousScale
    }

    val transformableState = rememberTransformableState { centroid, zoomChange, panChange, _ ->
        zoomBy(zoomChange, centroid, panChange)
    }
    val zoomInLabel = stringResource(Res.string.action_zoom_in)
    val zoomOutLabel = stringResource(Res.string.action_zoom_out)
    val zoomActions =
        remember(zoomInLabel, zoomOutLabel) {
            listOf(
                CustomAccessibilityAction(zoomInLabel) { zoomStep(ZOOM_STEP) },
                CustomAccessibilityAction(zoomOutLabel) { zoomStep(1f / ZOOM_STEP) },
            )
        }

    Box(
        modifier =
            modifier
                .clipToBounds()
                .onSizeChanged { containerSize = it }
                .transformable(transformableState)
    ) {
        LazyColumn(
            modifier =
                Modifier.matchParentSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        ) {
            items(count = document.pageCount, key = { it }, contentType = { PAGE_CONTENT_TYPE }) {
                index ->
                PdfPage(document = document, index = index, zoomActions = zoomActions)
            }
        }
    }
}

@Composable
private fun PdfPage(
    document: PdfPreviewDocument,
    index: Int,
    zoomActions: List<CustomAccessibilityAction>,
) {
    val page by
        produceState(initialValue = document.cachedPage(index), document, index) {
            if (value == null) value = document.renderPage(index)
        }
    val pageLabel = stringResource(Res.string.pdf_page, index + 1, document.pageCount)
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .aspectRatio(document.aspectRatio(index))
                .background(Color.White)
                .semantics {
                    role = Role.Image
                    contentDescription =
                        listOfNotNull(pageLabel, page?.text?.ifBlank { null }).joinToString("\n")
                    customActions = zoomActions
                }
    ) {
        page?.let {
            Image(
                bitmap = it.image,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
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

/** A rasterized page and the text on it, which is empty where Android can't extract it. */
private class PdfPageContent(val image: ImageBitmap, val text: String)

/**
 * An open [PdfRenderer] document. The renderer is not thread-safe and opens one page at a time, so
 * everything runs in order on [pdfDispatcher].
 */
private class PdfPreviewDocument
private constructor(private val file: File, private val renderer: PdfRenderer) {

    private val aspectRatios: List<Float> =
        (0 until renderer.pageCount).map { index ->
            renderer.openPage(index).use { it.width.toFloat() / it.height }
        }

    /** Recently shown pages, so scrolling back doesn't rasterize them again. */
    private val pages = LruCache<Int, PdfPageContent>(MAX_CACHED_PAGES)

    private var isClosed = false

    val pageCount: Int
        get() = aspectRatios.size

    fun aspectRatio(index: Int): Float = aspectRatios[index]

    fun cachedPage(index: Int): PdfPageContent? = pages[index]

    /** Rasterizes page [index]; `null` if it cannot be rendered. */
    suspend fun renderPage(index: Int): PdfPageContent? =
        withContext(pdfDispatcher) {
            if (isClosed) return@withContext null
            try {
                    renderer.openPage(index).use { page ->
                        val width = TARGET_WIDTH_PX
                        val height = (width / aspectRatios[index]).toInt().coerceAtLeast(1)
                        val bitmap = createBitmap(width, height)
                        bitmap.eraseColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        PdfPageContent(image = bitmap.asImageBitmap(), text = page.extractText())
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                ?.also { pages.put(index, it) }
        }

    /** Closes the document after any page that is currently rendering. */
    fun close() {
        pdfScope.launch {
            isClosed = true
            renderer.close()
            file.delete()
        }
    }

    companion object {
        /** Opens the document from a temporary file; `null` if it is not a readable PDF. */
        fun open(context: Context, bytes: ByteArray): PdfPreviewDocument? {
            var file: File? = null
            var descriptor: ParcelFileDescriptor? = null
            return try {
                file = File.createTempFile("preview", ".pdf", context.cacheDir)
                file.writeBytes(bytes)
                descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                // The renderer owns the descriptor from now on and closes it.
                PdfPreviewDocument(file, PdfRenderer(descriptor))
            } catch (_: Exception) {
                descriptor?.close()
                file?.delete()
                null
            }
        }
    }
}

private fun PdfRenderer.Page.extractText(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        textContents.joinToString(" ") { it.text }
    } else {
        ""
    }

private val pdfDispatcher = Dispatchers.IO.limitedParallelism(1)
private val pdfScope = CoroutineScope(SupervisorJob() + pdfDispatcher)

private const val PAGE_CONTENT_TYPE = "page"
private const val TARGET_WIDTH_PX = 1240
private const val MAX_CACHED_PAGES = 4
private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 5f
private const val ZOOM_STEP = 1.5f
