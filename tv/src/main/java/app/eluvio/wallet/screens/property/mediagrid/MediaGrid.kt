package app.eluvio.wallet.screens.property.mediagrid

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.eluvio.wallet.data.AspectRatio
import app.eluvio.wallet.data.entities.MediaEntity
import app.eluvio.wallet.data.entities.RedeemableOfferEntity
import app.eluvio.wallet.data.permissions.PermissionContext
import app.eluvio.wallet.screens.common.DelayedFullscreenLoader
import app.eluvio.wallet.screens.common.Overscan
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.CarouselItem
import app.eluvio.wallet.screens.property.items.CarouselItemCard
import app.eluvio.wallet.screens.property.items.cardAspectRatio
import app.eluvio.wallet.screens.property.rows.SectionFilterRow
import app.eluvio.wallet.screens.property.rows.rememberFilteredItems
import app.eluvio.wallet.theme.EluvioThemePreview
import app.eluvio.wallet.theme.body_32
import app.eluvio.wallet.util.compose.fromHex
import app.eluvio.wallet.util.subscribeToState
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

@Composable
fun MediaGrid(vm: MediaGridViewModel) {
    vm.subscribeToState { _, state ->
        if (state.loading) {
            DelayedFullscreenLoader()
        } else {
            MediaGrid(state)
        }
    }
}

// Not sure why this lint error is flaring up, we're obviously using [BoxWithConstraintsScope.maxWidth]
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun MediaGrid(state: MediaGridViewModel.State) {
    BoxWithConstraints {
        // Space between cards
        val horizCardSpacing = 20.dp
        // Padding on each side of the container
        val horizPadding = Overscan.horizontalPadding
        val cardHeight = remember(maxWidth) {
            calcCardHeight(
                maxWidth,
                minColumnCount = 4,
                horizCardSpacing,
                horizPadding
            )
        }
        val bgColor = state.bgColor
        val bgModifier: Modifier = remember(bgColor) {
            // BgImage will be handled separately, so don't give the grid any bg modifier.
            if (state.bgImageUrl != null) {
                Modifier
            } else if (bgColor != null) {
                Modifier.background(Color.fromHex(bgColor))
            } else {
                // Default background gradient, if no customization is provided.
                Modifier.background(
                    Brush.linearGradient(listOf(Color(0xFF16151F), Color(0xFF0C0C10)))
                )
            }
        }
        if (state.bgImageUrl != null) {
            AsyncImage(
                state.bgImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopStart,
                modifier = Modifier.matchParentSize()
            )
        }
        val filter = state.filter
        // Starts on the first tab, which is "All" when there is one.
        var selectedFilterValue by remember(filter) {
            mutableStateOf(filter?.options?.firstOrNull()?.value)
        }
        val allItems = remember(state.items) { state.items.toImmutableList() }
        val filteredItems = rememberFilteredItems(allItems, filter, selectedFilterValue)

        // Cards have varying widths, so a lazy grid with fixed columns won't do. Every card's
        // width is known up front though, so pack them into rows ourselves (like FlowRow would),
        // and lay the rows out lazily.
        // Rounds like layout does, so the rows match what's drawn to the pixel.
        val density = LocalDensity.current
        val rowWidthPx = constraints.maxWidth - with(density) { horizPadding.roundToPx() } * 2
        val rows = remember(filteredItems, cardHeight, rowWidthPx, density) {
            with(density) {
                packIntoRows(
                    filteredItems,
                    rowWidthPx = rowWidthPx,
                    spacingPx = horizCardSpacing.roundToPx(),
                    cardHeightPx = cardHeight.roundToPx(),
                )
            }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(22.dp),
            contentPadding = PaddingValues(
                horizontal = horizPadding,
                vertical = Overscan.verticalPadding
            ),
            modifier = Modifier
                .fillMaxSize()
                .then(bgModifier)
        ) {
            state.title?.let {
                item(contentType = "title") {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.body_32,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (filter != null) {
                item(contentType = "filter") {
                    SectionFilterRow(
                        filter = filter,
                        selectedValue = selectedFilterValue,
                        onValueSelected = { selectedFilterValue = it },
                        // The grid already has its own padding, so line up with it, but draw
                        // into it so the focused tab isn't clipped.
                        startPadding = 0.dp,
                        horizontalBleed = horizPadding,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (filteredItems.isEmpty()) {
                    item(contentType = "empty") {
                        Text(
                            text = "Nothing to display",
                            style = MaterialTheme.typography.body_32,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            items(rows, contentType = { "row" }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(horizCardSpacing)) {
                    row.forEach { item ->
                        CarouselItemCard(
                            carouselItem = item,
                            cardHeight = cardHeight,
                            titleAlign = state.titleAlign,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Packs [items] into rows the way [androidx.compose.foundation.layout.FlowRow] would: as many
 * cards as fit in a row, in order, before starting the next one. Card widths come from
 * [cardAspectRatio], rounded the way Modifier.aspectRatio rounds them.
 */
private fun packIntoRows(
    items: List<CarouselItem>,
    rowWidthPx: Int,
    spacingPx: Int,
    cardHeightPx: Int,
): List<List<CarouselItem>> {
    val rows = mutableListOf<MutableList<CarouselItem>>()
    var usedPx = 0
    items.forEach { item ->
        val widthPx = (cardHeightPx * item.cardAspectRatio).roundToInt()
        val row = rows.lastOrNull()
        if (row != null && usedPx + spacingPx + widthPx <= rowWidthPx) {
            row += item
            usedPx += spacingPx + widthPx
        } else {
            rows += mutableListOf(item)
            usedPx = widthPx
        }
    }
    return rows
}

/**
 * Calculates the max height we can use, to still be able to fit [minColumnCount] cards in a single
 * row, even if they all have [widestAspectRatio].
 */
private fun calcCardHeight(
    // Width of the container
    totalWidth: Dp,
    // How many "widest" cards should fit in a row
    minColumnCount: Int,
    // Space between cards
    horizCardSpacing: Dp,
    // Padding on each side of the container
    horizPadding: Dp,
    // The widest card we expect to display
    widestAspectRatio: Float = AspectRatio.WIDE,
): Dp {
    val totalPadding = horizPadding * 2
    val totalSpacing = horizCardSpacing * (minColumnCount - 1)
    // Total space left for content after accounting for space/padding
    val availableWidth = totalWidth - totalPadding - totalSpacing
    val cardMaxWidth = availableWidth / minColumnCount

    // Rounded down height for all cards, such that the widest card will still fit
    return (cardMaxWidth / widestAspectRatio).value.toInt().dp
}

@Composable
@Preview(device = Devices.TV_720p)
private fun MediaGridPreview() = EluvioThemePreview {
    MediaGrid(
        MediaGridViewModel.State(
            title = "Grid Title!",
            items = listOf(
                CarouselItem.Media(
                    permissionContext = PermissionContext(propertyId = "property1"),
                    forceDisabled = false,
                    entity = MediaEntity().apply {
                        id = "1"
                        name = "Media 1"
                        mediaType = "image"
                    },
                    playbackProgress = null,
                ),
                CarouselItem.RedeemableOffer(
                    permissionContext = PermissionContext(propertyId = "property1"),
                    forceDisabled = false,
                    offerId = "1",
                    name = "Offer 1",
                    fulfillmentState = RedeemableOfferEntity.FulfillmentState.AVAILABLE,
                    contractAddress = "0x123",
                    tokenId = "1",
                    imageUrl = null,
                    animation = null
                )
            )
        )
    )
}
