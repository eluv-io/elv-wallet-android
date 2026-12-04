package app.eluvio.wallet.screens.property.rows

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.eluvio.wallet.data.AspectRatio
import app.eluvio.wallet.data.entities.v2.CardSize
import app.eluvio.wallet.screens.common.Overscan
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.CarouselItem
import app.eluvio.wallet.screens.property.items.CarouselItemCard
import app.eluvio.wallet.screens.property.items.cardAspectRatio
import app.eluvio.wallet.util.compose.thenIf
import app.eluvio.wallet.util.compose.thenIfNotNull
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.floor
import kotlin.math.roundToInt

/** One row of a grid: its cards, all drawn at the same height. */
@Immutable
data class GridRow(
    val items: List<CarouselItem>,
    val cardHeightPx: Int,
)

/**
 * Sizes a section's grid cards the way web does (GridContentColumns and MediaGrid in
 * elv-media-wallet): the card size picks a column count, as the window's width divided by the
 * size's target width, rounded. The columns share [rowWidthPx] evenly, and every card is as tall as
 * a column-wide slot shaped by the section's [forcedAspectRatio], or 16:9 when the section mixes
 * them.
 *
 * Unlike web, which centers narrower cards in their column, each row then takes as many cards as
 * fit at their own width. A grid of one aspect ratio comes out in web's columns, and square or
 * portrait cards in a mixed grid share rows with more cards.
 *
 * [windowWidthPx] stands in for web's window width.
 */
fun webGridRows(
    items: List<CarouselItem>,
    rowWidthPx: Int,
    spacingPx: Int,
    cardSize: CardSize,
    forcedAspectRatio: Float?,
    windowWidthPx: Int,
    density: Density,
): List<GridRow> {
    val columns = webGridColumns(cardSize, forcedAspectRatio, density.webPx(windowWidthPx))
    val columnWidthPx = minOf(
        (rowWidthPx - spacingPx * (columns - 1)) / columns,
        with(density) { WebMaxCardWidth.roundToPx() },
    )
    // Rounded down, so the card's own width (rounded from its height) can't outgrow its column.
    val cardHeightPx = floor(columnWidthPx / (forcedAspectRatio ?: AspectRatio.WIDE)).toInt()
    // Rounded like Modifier.aspectRatio rounds, so the rows match what's drawn.
    val widths = items.map { (cardHeightPx * it.cardAspectRatio).roundToInt() }
    return packRows(widths, rowWidthPx, spacingPx).map { range ->
        GridRow(items.subList(range.first, range.last + 1), cardHeightPx)
    }
}

/**
 * Splits cards of [widths] into rows, in order, each taking as many as fit in [rowWidth] with
 * [spacing] between them. A card wider than the row gets a row of its own.
 */
internal fun packRows(widths: List<Int>, rowWidth: Int, spacing: Int): List<IntRange> {
    val rows = mutableListOf<IntRange>()
    var rowStart = 0
    var usedWidth = 0
    widths.forEachIndexed { index, width ->
        if (index > rowStart && usedWidth + spacing + width > rowWidth) {
            rows += rowStart until index
            rowStart = index
            usedWidth = width
        } else {
            usedWidth += if (index > rowStart) spacing + width else width
        }
    }
    if (rowStart < widths.size) rows += rowStart until widths.size
    return rows
}

/**
 * Web's column count for a grid (GridContentColumns): the window's width divided by the card
 * size's target width, rounded. Square and portrait cards target 2/3 of that width.
 */
internal fun webGridColumns(cardSize: CardSize, forcedAspectRatio: Float?, windowWidthWebPx: Float): Int {
    if (windowWidthWebPx < 500) return 1
    var targetWidth = minOf(0.75f * windowWidthWebPx, cardSize.webTargetWidth)
    if (forcedAspectRatio == AspectRatio.SQUARE || forcedAspectRatio == AspectRatio.POSTER) {
        targetWidth = targetWidth * 2 / 3
    }
    return maxOf(1, (windowWidthWebPx / targetWidth).roundToInt())
}

/** Web's card widths per size, in its CSS px (--property-section-card-width-* in variables.css). */
private val CardSize.webTargetWidth: Float
    get() = when (this) {
        CardSize.EXTRA_SMALL -> 250f
        CardSize.SMALL -> 300f
        CardSize.MEDIUM -> 400f
        CardSize.LARGE -> 500f
        CardSize.EXTRA_LARGE -> 550f
    }

/** Web caps a grid card's width at 1000 of its px: 600dp, with [webPx]'s scale. */
private val WebMaxCardWidth = 600.dp

/**
 * [px] in web's CSS px. A TV screen is 960dp wide, and lays out like web does in a 1600px window,
 * which gives medium landscape cards 4 columns.
 */
internal fun Density.webPx(px: Int): Float = px / density * 5 / 3

/** Draws a [GridRow], aligned in the width by [alignment]. */
@Composable
fun GridRowCards(
    row: GridRow,
    spacing: Dp,
    alignment: Alignment.Horizontal,
    titleAlign: TextAlign?,
    modifier: Modifier = Modifier,
    cardModifier: @Composable (indexInRow: Int) -> Modifier = { Modifier },
) {
    val density = LocalDensity.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing, alignment),
        // Fills the width, so a row that doesn't has room to align in.
        modifier = modifier.fillMaxWidth()
    ) {
        row.items.forEachIndexed { index, item ->
            key(item) {
                CarouselItemCard(
                    carouselItem = item,
                    cardHeight = with(density) { row.cardHeightPx.toDp() },
                    titleAlign = titleAlign,
                    modifier = cardModifier(index)
                )
            }
        }
    }
}

/** Space between cards in a row of a section's grid. */
internal val GridCardSpacing = 20.dp

/** Space between rows of a section's grid. */
internal val GridRowSpacing = 16.dp

/**
 * A section's grid, built all at once, for where it can't be split into the page's lazy list.
 * See [webGridRows].
 */
@Composable
internal fun SectionItemGrid(
    items: ImmutableList<CarouselItem>,
    startPadding: Dp,
    cardSize: CardSize,
    forcedAspectRatio: Float?,
    titleAlign: TextAlign?,
    alignment: Alignment.Horizontal,
    firstItemFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) = BoxWithConstraints {
    // Restores the card focused last when re-entering the grid. See ItemRow for why this isn't
    // Compose's focusRestorer(). Cards are tracked by hasFocus, not isFocused: some (e.g. page
    // links) put the modifier on a wrapper around their focusable part.
    var lastFocusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val restoreFocusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val rowWidthPx = constraints.maxWidth -
        with(density) { (startPadding + Overscan.horizontalPadding).roundToPx() }
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val rows = remember(items, cardSize, forcedAspectRatio, rowWidthPx, windowWidthPx, density) {
        webGridRows(
            items,
            rowWidthPx = rowWidthPx,
            spacingPx = with(density) { GridCardSpacing.roundToPx() },
            cardSize = cardSize,
            forcedAspectRatio = forcedAspectRatio,
            windowWidthPx = windowWidthPx,
            density = density,
        )
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(GridRowSpacing),
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { onEnter = { restoreFocusRequester.requestFocus() } }
            // Unlike lazy layouts, a Column isn't a focus group on its own, and onEnter needs one.
            .focusGroup()
            .padding(start = startPadding, end = Overscan.horizontalPadding)
    ) {
        var rowStart = 0
        rows.forEach { row ->
            val firstIndex = rowStart
            GridRowCards(
                row,
                spacing = GridCardSpacing,
                alignment = alignment,
                titleAlign = titleAlign,
                cardModifier = { indexInRow ->
                    val index = firstIndex + indexInRow
                    Modifier
                        .onFocusChanged { if (it.hasFocus) lastFocusedIndex = index }
                        .thenIf(index == lastFocusedIndex.coerceAtMost(items.lastIndex)) {
                            focusRequester(restoreFocusRequester)
                        }
                        .thenIfNotNull(firstItemFocusRequester.takeIf { index == 0 }) {
                            focusRequester(it)
                        }
                }
            )
            rowStart += row.items.size
        }
    }
}
