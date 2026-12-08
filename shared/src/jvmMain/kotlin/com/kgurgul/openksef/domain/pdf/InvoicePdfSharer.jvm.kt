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

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.pdf_save_dialog_title
import org.jetbrains.compose.resources.getString

/**
 * Desktop download for a rendered invoice PDF: asks for a location with the native save dialog and
 * writes the file there. The PDF is already previewed in the app, so it is not opened again.
 */
actual suspend fun shareInvoicePdf(
    pdfBytes: ByteArray,
    ksefReferenceNumber: String,
): PdfExportResult {
    val title = getString(Res.string.pdf_save_dialog_title)
    val target =
        withContext(Dispatchers.Swing) {
            chooseSaveLocation(title, invoicePdfFileName(ksefReferenceNumber))
        } ?: return PdfExportResult.Cancelled
    return try {
        withContext(Dispatchers.IO) { target.writeBytes(pdfBytes) }
        PdfExportResult.Success(target.absolutePath)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        PdfExportResult.Failure(e.message)
    }
}

/** Default file name offered in the save dialog, e.g. `invoice_5265877635-20250808-....pdf`. */
internal fun invoicePdfFileName(ksefReferenceNumber: String): String {
    val base = ksefReferenceNumber.trim().ifBlank { "invoice" }.replace(UNSAFE_FILE_CHARS, "_")
    return "invoice_$base.pdf"
}

private fun chooseSaveLocation(title: String, defaultName: String): File? {
    val dialog =
        FileDialog(null as Frame?, title, FileDialog.SAVE).apply {
            file = defaultName
            isVisible = true
        }
    val directory = dialog.directory ?: return null
    val fileName = dialog.file ?: return null
    val selected = File(directory, fileName)
    return if (selected.extension.equals("pdf", ignoreCase = true)) {
        selected
    } else {
        File(selected.parentFile, "${selected.name}.pdf")
    }
}

private val UNSAFE_FILE_CHARS = Regex("[^A-Za-z0-9._-]")
