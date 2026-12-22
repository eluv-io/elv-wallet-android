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
import app.eluvio.wallet.util.compose.thenIf
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.eluvio.wallet.data.entities.MediaEntity
import app.eluvio.wallet.data.entities.RedeemableOfferEntity
import app.eluvio.wallet.data.entities.v2.CardSize
import app.eluvio.wallet.data.permissions.PermissionContext
import app.eluvio.wallet.screens.common.DelayedFullscreenLoader
import app.eluvio.wallet.screens.common.Overscan
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.CarouselItem
import app.eluvio.wallet.screens.property.rows.GridRowCards
import app.eluvio.wallet.screens.property.rows.SectionFilterRow
import app.eluvio.wallet.screens.property.rows.TitleIcon
import app.eluvio.wallet.screens.property.rows.alignment
import app.eluvio.wallet.screens.property.rows.rememberFilteredItems
import app.eluvio.wallet.screens.property.rows.webGridRows
import app.eluvio.wallet.theme.EluvioThemePreview
import app.eluvio.wallet.theme.body_32
import app.eluvio.wallet.util.compose.fromHex
import app.eluvio.wallet.util.subscribeToState
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.toImmutableList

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
        // Starts on "All", even when there's no tab for it.
        var selectedFilterValue by remember(filter) { mutableStateOf("") }
        val firstCardFocusRequester = remember { FocusRequester() }
        val allItems = remember(state.items) { state.items.toImmutableList() }
        val filteredItems = rememberFilteredItems(allItems, filter, selectedFilterValue)

        // Split into rows ourselves, so they can be laid out lazily.
        // Rounds like layout does, so the rows match what's drawn to the pixel.
        val density = LocalDensity.current
        val rowWidthPx = constraints.maxWidth - with(density) { horizPadding.roundToPx() } * 2
        val windowWidthPx = LocalWindowInfo.current.containerSize.width
        val rows = remember(filteredItems, state, rowWidthPx, windowWidthPx, density) {
            webGridRows(
                filteredItems,
                rowWidthPx = rowWidthPx,
                spacingPx = with(density) { horizCardSpacing.roundToPx() },
                // Like web, a media list's grid has medium cards.
                cardSize = state.cardSize ?: CardSize.MEDIUM,
                forcedAspectRatio = state.forcedAspectRatio,
                windowWidthPx = windowWidthPx,
                density = density,
            )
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
                    // The grid's padding is the same on both sides, so this centers on the
                    // screen.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Like a row's, the icon only shows next to a title.
                        state.titleIconUrl?.let { url -> TitleIcon(url) }
                        Text(
                            text = it,
                            // A page title, not a row's.
                            style = MaterialTheme.typography.body_32
                                .copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            if (filter != null) {
                item(contentType = "filter") {
                    SectionFilterRow(
                        filter = filter,
                        selectedValue = selectedFilterValue,
                        onValueSelected = { selectedFilterValue = it },
                        focusItems = { firstCardFocusRequester.requestFocus() },
                        // The grid already has its own padding, so line up with it, but draw
                        // into it so the focused tab isn't clipped.
                        startPadding = 0.dp,
                        horizontalBleed = horizPadding,
                        modifier = Modifier.fillMaxWidth(),
                        centered = true,
                    )
                }
                if (filteredItems.isEmpty()) {
                    item(contentType = "empty") {
                        Text(
                            text = "Nothing to display",
                            style = MaterialTheme.typography.body_32,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            itemsIndexed(rows, contentType = { _, _ -> "row" }) { rowIndex, row ->
                GridRowCards(
                    row,
                    spacing = horizCardSpacing,
                    alignment = state.justification.alignment,
                    titleAlign = state.titleAlign,
                    cardModifier = { indexInRow ->
                        Modifier.thenIf(rowIndex == 0 && indexInRow == 0) {
                            focusRequester(firstCardFocusRequester)
                        }
                    },
                )
            }
        }
    }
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
