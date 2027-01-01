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

package com.kgurgul.openksef.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.kgurgul.openksef.common.Constants.DEFAULT_CURRENCY_CODE
import com.kgurgul.openksef.domain.date.DateFormatter
import com.kgurgul.openksef.domain.model.InvoiceKind
import com.kgurgul.openksef.domain.model.InvoiceSummary
import com.kgurgul.openksef.domain.money.Money
import com.kgurgul.openksef.ui.theme.Blue100
import com.kgurgul.openksef.ui.theme.Blue600
import com.kgurgul.openksef.ui.theme.ErrorContainerRed
import com.kgurgul.openksef.ui.theme.LocalMonoFontFamily
import com.kgurgul.openksef.ui.theme.Neutral100
import com.kgurgul.openksef.ui.theme.Neutral600
import com.kgurgul.openksef.ui.theme.OnErrorContainerRed
import com.kgurgul.openksef.ui.theme.OnSuccessContainer
import com.kgurgul.openksef.ui.theme.OnWarningContainer
import com.kgurgul.openksef.ui.theme.SuccessContainer
import com.kgurgul.openksef.ui.theme.WarningContainer
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.amount_with_currency
import openksef.shared.generated.resources.invoice_card_buyer
import openksef.shared.generated.resources.invoice_card_gross
import openksef.shared.generated.resources.invoice_card_ksef_number
import openksef.shared.generated.resources.invoice_card_net
import openksef.shared.generated.resources.invoice_card_seller
import openksef.shared.generated.resources.invoice_card_vat
import openksef.shared.generated.resources.invoice_kind_advance
import openksef.shared.generated.resources.invoice_kind_correction
import openksef.shared.generated.resources.invoice_kind_settlement
import openksef.shared.generated.resources.invoice_kind_simplified
import openksef.shared.generated.resources.invoices_open
import openksef.shared.generated.resources.state_loading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Spinner announced by screen readers, which would otherwise stay silent about the loading. */
@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.state_loading)
    CircularProgressIndicator(
        modifier =
            modifier.semantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Polite
            }
    )
}

/** Covers the screen while it is busy and keeps touches away from the content below. */
@Composable
fun LoadingOverlay(isLoading: Boolean) {
    if (isLoading) {
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            LoadingIndicator()
        }
    }
}

/**
 * Content of a button whose [text] gives way to a spinner while [loading]. The button keeps its
 * name for screen readers.
 */
@Composable
fun LoadingButtonContent(text: String, loading: Boolean, icon: ImageVector? = null) {
    if (loading) {
        val loadingLabel = stringResource(Res.string.state_loading)
        CircularProgressIndicator(
            modifier =
                Modifier.size(22.dp).semantics { contentDescription = "$text, $loadingLabel" },
            strokeWidth = 2.dp,
        )
    } else {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, textAlign = TextAlign.Center)
    }
}

/**
 * Lays form fields out next to each other, or below each other once the font is too large for the
 * columns. Every field applies the modifier returned for its weight.
 */
@Composable
fun FieldRow(
    modifier: Modifier = Modifier,
    content: @Composable (fieldModifier: (weight: Float) -> Modifier) -> Unit,
) {
    if (isLargeFont()) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content { Modifier.fillMaxWidth() }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content { weight -> Modifier.weight(weight) }
        }
    }
}

/** True when the font is too large for texts that are normally laid out next to each other. */
@Composable private fun isLargeFont(): Boolean = LocalDensity.current.fontScale > LARGE_FONT_SCALE

private const val LARGE_FONT_SCALE = 1.3f

/** One-line label of a segmented button. It shrinks when it is too wide, not to be cut off. */
@Composable
fun SegmentLabel(text: String, style: TextStyle = LocalTextStyle.current) {
    val lineHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        autoSize =
            TextAutoSize.StepBased(
                minFontSize = MIN_SEGMENT_FONT_SIZE,
                maxFontSize = style.fontSize,
            ),
        style = style,
        // Only the width may shrink the text. The height is that of the full-size line, so that all
        // buttons of a row are equally high, and the shrunk text is centered in it.
        modifier =
            Modifier.leaveRoomForCheckMark().height(lineHeight).wrapContentHeight(unbounded = true),
    )
}

private val MIN_SEGMENT_FONT_SIZE = 6.sp

/**
 * Material lets the label of a segmented button take the whole width, so a long one would be cut
 * off by the check mark next to it. The space is always reserved: the label keeps its size when it
 * gets selected.
 */
private fun Modifier.leaveRoomForCheckMark(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.offset(horizontal = -CheckMarkSpace.roundToPx()))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** Width of the check mark and its spacing (26 dp) without the half of the padding it may use. */
private val CheckMarkSpace = 14.dp

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(vertical = 8.dp).semantics { heading() },
    )
}

/** Inner padding of [InvoiceCard]; content placed above a list of cards lines up with it. */
val InvoiceCardContentPadding = 16.dp

@Composable
fun InvoiceCard(invoice: InvoiceSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isLargeFont = isLargeFont()
    val openLabel = stringResource(Res.string.invoices_open)
    val number = invoice.invoiceNumber.ifBlank { invoice.ksefReferenceNumber }
    // Shown unless it already stands in for a missing invoice number.
    val ksefNumber = invoice.ksefReferenceNumber.takeIf { it != number && it.isNotBlank() }
    val kind = invoice.kind.labelResource()?.let { stringResource(it) }
    val date = DateFormatter.format(invoice.issueDate.ifBlank { invoice.invoicingDate })
    val net = amount(invoice.net, invoice.currency)
    // KSeF always reports the VAT total in PLN, whatever the invoice currency is.
    val vat = amount(invoice.vat, DEFAULT_CURRENCY_CODE)
    val gross = amount(invoice.gross, invoice.currency)
    val sellerLabel = stringResource(Res.string.invoice_card_seller)
    val buyerLabel = stringResource(Res.string.invoice_card_buyer)
    val netLabel = stringResource(Res.string.invoice_card_net)
    val vatLabel = stringResource(Res.string.invoice_card_vat)
    val grossLabel = stringResource(Res.string.invoice_card_gross)
    val ksefNumberLabel = stringResource(Res.string.invoice_card_ksef_number)

    Card(
        onClick = onClick,
        modifier =
            modifier.fillMaxWidth().semantics {
                role = Role.Button
                onClick(label = openLabel, action = null)
            },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier =
                Modifier.padding(InvoiceCardContentPadding)
                    // Read as one sentence with the most important details first. VoiceOver would
                    // otherwise stop after the first 5 texts, before the parties and the amounts.
                    .clearAndSetSemantics {
                        contentDescription =
                            listOfNotNull(
                                    number,
                                    kind,
                                    date,
                                    spokenParty(sellerLabel, invoice.sellerName, invoice.sellerNip),
                                    spokenParty(buyerLabel, invoice.buyerName, invoice.buyerNip),
                                    "$grossLabel $gross",
                                    "$netLabel $net",
                                    "$vatLabel $vat",
                                    ksefNumber?.let { "$ksefNumberLabel $it" },
                                )
                                .joinToString()
                    }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InvoiceAvatar(invoice.sellerName.ifBlank { invoice.sellerNip })
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = number,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = if (isLargeFont) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (kind != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            InvoiceKindBadge(
                                text = kind,
                                isCorrection = invoice.kind == InvoiceKind.CORRECTION,
                            )
                        }
                    }
                    if (isLargeFont) InvoiceDate(date)
                }
                if (!isLargeFont) {
                    Spacer(modifier = Modifier.width(8.dp))
                    InvoiceDate(date)
                }
            }

            if (ksefNumber != null) {
                Spacer(modifier = Modifier.height(8.dp))
                KsefNumberLine(label = ksefNumberLabel, ksefNumber = ksefNumber)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PartyColumn(
                    label = sellerLabel,
                    name = invoice.sellerName,
                    taxId = invoice.sellerNip,
                    modifier = Modifier.weight(1f),
                )
                PartyColumn(
                    label = buyerLabel,
                    name = invoice.buyerName,
                    taxId = invoice.buyerNip,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AmountColumn(label = netLabel, amount = net)
                AmountColumn(label = vatLabel, amount = vat)
                AmountColumn(label = grossLabel, amount = gross, emphasized = true)
            }
        }
    }
}

@Composable
private fun amount(value: Money, currency: String): String =
    stringResource(Res.string.amount_with_currency, value.toFormattedString(), currency)

/** "Seller ACME, 5265877635"; `null` when nothing is known about the party. */
private fun spokenParty(label: String, name: String, taxId: String): String? =
    listOf(name, taxId)
        .filter { it.isNotBlank() }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(prefix = "$label ")

@Composable
private fun InvoiceDate(date: String) {
    Text(
        text = date,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LocalMonoFontFamily.current),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The KSeF number in full: in the card's width it fits on one line unless the font is large. */
@Composable
private fun KsefNumberLine(label: String, ksefNumber: String) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = ksefNumber,
            style =
                MaterialTheme.typography.labelSmall.copy(fontFamily = LocalMonoFontFamily.current),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PartyColumn(label: String, name: String, taxId: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = name.ifBlank { taxId },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (name.isNotBlank() && taxId.isNotBlank()) {
            Text(
                text = taxId,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = LocalMonoFontFamily.current
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

private fun InvoiceKind.labelResource(): StringResource? =
    when (this) {
        InvoiceKind.STANDARD -> null
        InvoiceKind.CORRECTION -> Res.string.invoice_kind_correction
        InvoiceKind.ADVANCE -> Res.string.invoice_kind_advance
        InvoiceKind.SETTLEMENT -> Res.string.invoice_kind_settlement
        InvoiceKind.SIMPLIFIED -> Res.string.invoice_kind_simplified
    }

@Composable
private fun InvoiceKindBadge(text: String, isCorrection: Boolean) {
    val container =
        if (isCorrection) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.secondaryContainer
    val content =
        if (isCorrection) MaterialTheme.colorScheme.onErrorContainer
        else MaterialTheme.colorScheme.onSecondaryContainer
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        maxLines = 1,
        modifier =
            Modifier.clip(RoundedCornerShape(6.dp))
                .background(container)
                .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun AmountColumn(label: String, amount: String, emphasized: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = amount,
            style =
                MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = LocalMonoFontFamily.current,
                    fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
                ),
            color =
                if (emphasized) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
    }
}

/**
 * Avatar color pairs derived from the design-system semantic status palette. The background/content
 * pair is picked deterministically from the initials so the same contractor always renders in the
 * same color.
 */
private data class AvatarColors(val container: Color, val content: Color)

private val avatarPalette =
    listOf(
        AvatarColors(Blue100, Blue600),
        AvatarColors(SuccessContainer, OnSuccessContainer),
        AvatarColors(WarningContainer, OnWarningContainer),
        AvatarColors(ErrorContainerRed, OnErrorContainerRed),
        AvatarColors(Neutral100, Neutral600),
    )

@Composable
private fun InvoiceAvatar(name: String) {
    val initials = name.toInitials()
    val colors = avatarPalette[initials.colorIndex(avatarPalette.size)]
    Box(
        modifier =
            Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(colors.container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style =
                MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily,
                    fontWeight = FontWeight.Bold,
                ),
            color = colors.content,
            textAlign = TextAlign.Center,
        )
    }
}

private fun String.colorIndex(size: Int): Int {
    // Stable, non-negative index regardless of hashCode sign (incl. Int.MIN_VALUE).
    return ((hashCode() % size) + size) % size
}

private val whitespace = Regex("\\s+")

private fun String.toInitials(): String {
    val words = trim().split(whitespace).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

/**
 * The main action of a screen, kept at the bottom while the content scrolls. Use it as the
 * `bottomBar` of a `Scaffold`: its surface runs under the system navigation bar (and the home
 * indicator on iOS), edge to edge, while the button stays clear of it and of display cutouts at the
 * sides.
 */
@Composable
fun BottomActionBar(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Button(
            onClick = onClick,
            enabled = enabled && !loading,
            modifier =
                Modifier.fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.systemBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    )
                    .padding(16.dp)
                    .heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            LoadingButtonContent(text = text, loading = loading, icon = icon)
        }
    }
}
