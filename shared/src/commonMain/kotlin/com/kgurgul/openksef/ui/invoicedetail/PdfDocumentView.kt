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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Renders a PDF document on screen using the platform-native viewer:
 * - Android rasterizes pages with `PdfRenderer` and shows them in a scrollable list,
 * - iOS embeds a PDFKit `PDFView`,
 * - desktop rasterizes pages with PDFBox and shows them in a scrollable list.
 */
@Composable expect fun PdfDocumentView(pdfBytes: ByteArray, modifier: Modifier)
