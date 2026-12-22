package app.eluvio.wallet.screens.property.rows

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.eluvio.wallet.data.FabricUrl
import app.eluvio.wallet.data.entities.v2.CardSize
import app.eluvio.wallet.data.entities.v2.DisplayFormat
import app.eluvio.wallet.data.entities.v2.TextJustification
import app.eluvio.wallet.data.entities.v2.display.DisplaySettings
import app.eluvio.wallet.navigation.LocalNavigator
import app.eluvio.wallet.navigation.NavigationEvent
import app.eluvio.wallet.screens.common.Overscan
import app.eluvio.wallet.screens.common.spacer
import app.eluvio.wallet.screens.property.DynamicPageLayoutState
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.CarouselItem
import app.eluvio.wallet.screens.property.items.CarouselItemCard
import app.eluvio.wallet.screens.property.items.aspectRatio
import app.eluvio.wallet.screens.property.items.cardHeight
import app.eluvio.wallet.theme.body_32
import app.eluvio.wallet.theme.button_24
import app.eluvio.wallet.theme.label_24
import app.eluvio.wallet.util.cast
import app.eluvio.wallet.util.compose.LocalCardTheme
import app.eluvio.wallet.util.compose.cardTitleAlign
import app.eluvio.wallet.util.compose.focusTrap
import app.eluvio.wallet.util.compose.fromHex
import app.eluvio.wallet.util.compose.thenIf
import app.eluvio.wallet.util.compose.thenIfNotNull
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Dimension
import coil3.size.Size
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CarouselSection(
    item: DynamicPageLayoutState.Section.Carousel,
    /** The list can suggest padding, but carousel might decide to not use it
     * if the first element is a full-bleed banner. */
    preferredTopPadding: Dp,
    /** Space above the section's title, on top of [preferredTopPadding]. */
    spacingAbove: Dp = 40.dp,
    /**
     * Lays the items out as a grid of this many columns, whatever the section's display format,
     * with the cards sized to fill the width.
     */
    gridColumns: Int? = null,
    /** Attached to the first card, so the page can send focus straight to it. */
    firstItemFocusRequester: FocusRequester? = null,
) {
    val display = item.displaySettings
    if (display == null || item.items.isEmpty()) {
        return
    }
    CompositionLocalProvider(LocalCardTheme provides item.cardTheme) {
        CarouselSectionContent(
            item,
            display,
            preferredTopPadding + spacingAbove,
            gridColumns,
            firstItemFocusRequester
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CarouselSectionContent(
    item: DynamicPageLayoutState.Section.Carousel,
    display: DisplaySettings,
    /** Includes the space above the section. */
    preferredTopPadding: Dp,
    gridColumns: Int?,
    firstItemFocusRequester: FocusRequester?,
) {
    // Individual cards resolve their own height, but we need an approximation for the parts of the
    // section that are laid out next to the cards, rather than as part of the card row.
    val approximateCardHeight = display.cardSize.cardHeight(display.forcedAspectRatio)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .thenIfNotNull(display.inlineBackgroundColor) { background(Color.fromHex(it)) }
    ) {
        if (display.inlineBackgroundImageUrl != null) {
            AsyncImage(
                model = display.inlineBackgroundImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopStart,
                modifier = Modifier.matchParentSize()
            )
        }
        // If the first item is a full-bleed banner, we want to remove the top padding.
        val isFirstItemFullBleed = item.items.firstOrNull()
            ?.cast<CarouselItem.BannerWrapper>()
            ?.fullBleed == true
        val topPadding = if (isFirstItemFullBleed) 0.dp else preferredTopPadding
        Row(modifier = Modifier.padding(top = topPadding)) {
            // We want to align the logo with the cards row, but they are in separate containers,
            // so we need to measure the row and use that to set the padding on the logo.
            var logoTopPaddingPx by remember { mutableFloatStateOf(0.0f) }
            val showLogo = display.logoUrl != null
            if (showLogo) {
                Logo(display, logoTopPaddingPx, approximateCardHeight)
            }
            val itemsFocusRequester = remember { FocusRequester() }
            Column(
                Modifier
                    .focusTrap(FocusDirection.Left, FocusDirection.Right)
                    .focusProperties {
                        // Entering the section moving Down goes straight to its cards (which
                        // restore the last focused one). Otherwise whether the title row's
                        // View All button catches the press depends on its horizontal position
                        // relative to the previous focus; this way it's only reachable with Up.
                        onEnter = {
                            if (requestedFocusDirection == FocusDirection.Down) {
                                itemsFocusRequester.requestFocus()
                            }
                        }
                    }
                    .focusGroup() // Required to make focusRestorer() work down the line
            ) {
                // Whether or not to add padding to the start of the row.
                val startPadding = if (showLogo) 30.dp else Overscan.horizontalPadding

                val filter = item.filter
                // Starts on "All", even when there's no tab for it.
                var selectedFilterValue by remember(filter) { mutableStateOf("") }
                // The page's own requester, when it has one for this section's first card: a
                // card takes one requester.
                val firstCardFocusRequester =
                    firstItemFocusRequester ?: remember { FocusRequester() }
                val filterRowFocusRequester = remember { FocusRequester() }

                // Title and View All always share the top row, with the filter tabs below it.
                val title = display.title?.ifEmpty { null }
                val subtitle = display.subtitle?.ifEmpty { null }
                val hasTitleRow =
                    title != null || subtitle != null || item.viewAllNavigationEvent != null
                if (hasTitleRow) {
                    TitleRow(
                        title,
                        subtitle,
                        item.viewAllNavigationEvent,
                        startPadding,
                        display.sectionAlignment,
                        display.titleIconUrl,
                    )
                }
                val hasFilterRow = filter != null
                if (filter != null) {
                    SectionFilterRow(
                        filter = filter,
                        selectedValue = selectedFilterValue,
                        onValueSelected = { selectedFilterValue = it },
                        focusItems = { firstCardFocusRequester.requestFocus() },
                        startPadding = startPadding,
                        modifier = Modifier
                            .focusRequester(filterRowFocusRequester)
                            .padding(top = 8.dp),
                    )
                }

                // If we have at least one element in after the last spacer, add another one. It's
                // brittle and duplicates the logic above, but compose makes it annoyingly hard to
                // do any other way
                if (hasTitleRow || hasFilterRow) {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                val exitFocusModifier = Modifier
                    .focusProperties {
                        exit = {
                            if (it == FocusDirection.Up && hasFilterRow) {
                                // Prevent focus from skipping over the filter row
                                filterRowFocusRequester
                            } else {
                                FocusRequester.Default
                            }
                        }
                    }
                    .focusGroup() // Required to make focusRestorer() work down the line
                val filteredItems = rememberFilteredItems(item.items, filter, selectedFilterValue)
                if (filter != null && filteredItems.isEmpty()) {
                    // This shouldn't happen on a properly configured tenant, but just in case,
                    // we want to make sure the row height stays relatively consistent.
                    Text(
                        text = "Nothing to display",
                        modifier = Modifier
                            .padding(horizontal = Overscan.horizontalPadding)
                            .height(approximateCardHeight)
                            .wrapContentHeight(Alignment.CenterVertically)
                    )
                } else {
                    SectionItems(
                        display.displayFormat,
                        filteredItems,
                        startPadding,
                        display.cardSize,
                        forcedAspectRatio = display.forcedAspectRatio,
                        titleAlign = display.cardTitleAlign,
                        alignment = display.sectionAlignment,
                        gridColumns = gridColumns,
                        firstItemFocusRequester = firstCardFocusRequester,
                        modifier = exitFocusModifier
                            .focusRequester(itemsFocusRequester)
                            .onGloballyPositioned { logoTopPaddingPx = it.boundsInParent().top }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionItems(
    displayFormat: DisplayFormat,
    filteredItems: ImmutableList<CarouselItem>,
    startPadding: Dp,
    cardSize: CardSize,
    forcedAspectRatio: Float?,
    titleAlign: TextAlign?,
    alignment: Alignment.Horizontal,
    gridColumns: Int? = null,
    firstItemFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    if (gridColumns != null) {
        ItemGrid(
            filteredItems,
            startPadding,
            cardSize,
            titleAlign,
            alignment,
            columns = gridColumns,
            firstItemFocusRequester = firstItemFocusRequester,
            modifier = modifier
        )
        return
    }
    when (displayFormat) {
        DisplayFormat.GRID -> SectionItemGrid(
            filteredItems,
            startPadding,
            cardSize,
            forcedAspectRatio,
            titleAlign,
            alignment,
            firstItemFocusRequester = firstItemFocusRequester,
            modifier = modifier
        )

        // A "banner" style section still supports all the customization options of a carousel,
        // but only displays one item per row.
        DisplayFormat.BANNER -> ItemGrid(
            filteredItems,
            startPadding,
            cardSize,
            titleAlign,
            alignment,
            maxItemsInEachRow = 1,
            firstItemFocusRequester = firstItemFocusRequester,
            modifier = modifier
        )

        // Default to carousel if the display format is unknown
        DisplayFormat.UNKNOWN,
        DisplayFormat.CAROUSEL -> ItemRow(
            filteredItems,
            startPadding,
            cardSize,
            titleAlign,
            alignment,
            firstItemFocusRequester = firstItemFocusRequester,
            modifier = modifier
        )
    }
}

@Composable
internal fun Logo(displaySettings: DisplaySettings, topPaddingPx: Float, cardHeight: Dp) {
    displaySettings.logoUrl ?: return

    val focusManager = LocalFocusManager.current
    // A hack to avoid moving focus during measure phase.
    var triggerMoveFocusRight by remember { mutableStateOf(false) }
    LaunchedEffect(triggerMoveFocusRight) {
        if (triggerMoveFocusRight) {
            focusManager.moveFocus(FocusDirection.Right)
            triggerMoveFocusRight = false
        }
    }
    // There's a bug where the entire row is skipped over when the logo is present because the first
    // focusable child is offset to the right. To work around this, we add a dummy surface to make
    // sure the row is considered in focus resolution.
    Surface(
        onClick = {/* no click action, just here to capture focus */ },
        modifier = Modifier
            // Halfway down the card row: Up/Down from other rows still find it, but it's never
            // below (or above) this row's own cards, so their Down/Up can't land on it. At the
            // cards' bottom edge, Down from the first card picked it over the row below, and it
            // threw focus straight back into this row.
            .padding(top = with(LocalDensity.current) { topPaddingPx.toDp() } + cardHeight / 2)
            // Doubles as the padding for the Logo/text. (size of 0.dp is never focusable)
            .size(width = Overscan.horizontalPadding, height = 1.dp)
            // Invisible, but still focusable
            .alpha(0f)
            .onFocusChanged {
                if (it.isFocused) {
                    // Throw focus to the card row.
                    // In some cases, this callback happens during the measure phase, and trying
                    // to call moveFocus right now will throw an exception.
                    // Instead, we set a flag to trigger the moveFocus in a LaunchedEffect, which
                    // will run after the layout phase.
                    triggerMoveFocusRight = true
                }
            },
        content = {}
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .padding(top = with(LocalDensity.current) { topPaddingPx.toDp() })
            .width(95.dp)
    ) {
        AsyncImage(
            model = displaySettings.logoUrl,
            contentDescription = "Logo"
        )
        displaySettings.logoText?.let { text ->
            Text(
                text,
                style = MaterialTheme.typography.label_24,
                modifier = Modifier.padding(vertical = 20.dp)
            )
        }
    }
}

@Composable
internal fun ColumnScope.TitleRow(
    title: String?,
    subtitle: String?,
    viewAllNavigationEvent: NavigationEvent?,
    startPadding: Dp,
    alignment: Alignment.Horizontal,
    titleIconUrl: FabricUrl?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // Only separates the title from View All, so it doesn't push a lone View All in.
        horizontalArrangement = Arrangement.spacedBy(16.dp, alignment),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .padding(start = startPadding, end = Overscan.horizontalPadding)
    ) {
        title?.let {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Like web, the icon only shows next to a title.
                titleIconUrl?.let { TitleIcon(it) }
                Text(
                    it,
                    style = MaterialTheme.typography.body_32,
                )
            }
        }

        viewAllNavigationEvent?.let {
            ViewAllButton(it)
        }
    }

    subtitle?.let {
        Text(
            it,
            style = MaterialTheme.typography.body_32,
            fontWeight = FontWeight.Light,
            modifier = Modifier
                .padding(start = startPadding, end = Overscan.horizontalPadding, top = 4.dp)
                .align(alignment)
        )
    }
}

/**
 * Like web, as tall as the title and as wide as the image's own shape makes it. Until the image
 * loads, it takes no width: an image without a size yet takes all the width it's offered, which
 * would squeeze the title out.
 */
@Composable
internal fun TitleIcon(url: FabricUrl) {
    val heightPx = with(LocalDensity.current) { TitleIconHeight.roundToPx() }
    var aspectRatio by remember(url) { mutableStateOf<Float?>(null) }
    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(url)
            // Its box has no width to size the request from until it loads.
            .size(Size(Dimension.Undefined, Dimension(heightPx)))
            .build(),
        contentDescription = null,
        onSuccess = { state ->
            val size = state.painter.intrinsicSize
            if (size.isSpecified && size.width > 0 && size.height > 0) {
                aspectRatio = size.width / size.height
            }
        },
        modifier = Modifier
            .height(TitleIconHeight)
            .then(aspectRatio?.let { Modifier.aspectRatio(it) } ?: Modifier.width(0.dp))
    )
}

private val TitleIconHeight = 24.dp

@Composable
private fun ViewAllButton(
    navigationEvent: NavigationEvent,
    modifier: Modifier = Modifier,
) {
    val navigator = LocalNavigator.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    // What we really want is "!isFocused -> alpha=0.6", but setting alpha on the surface causes everything to
    // look weird. So instead, we just play with the colors to make it look like 60% opacity.
    val unfocusedColor = Color(0xFF7B7B7B)
    Surface(
        onClick = { navigator(navigationEvent) },
        interactionSource = interactionSource,
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, unfocusedColor)),
            focusedBorder = Border.None
        ),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(3.dp)),
        modifier = modifier
    ) {
        Text(
            "VIEW ALL",
            style = MaterialTheme.typography.button_24.copy(fontWeight = FontWeight.Normal),
            color = if (isFocused) Color.Unspecified else unfocusedColor,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemGrid(
    items: ImmutableList<CarouselItem>,
    startPadding: Dp,
    cardSize: CardSize,
    titleAlign: TextAlign?,
    alignment: Alignment.Horizontal,
    modifier: Modifier = Modifier,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    /** A fixed column count, with the cards sized to fill the width instead of by [cardSize]. */
    columns: Int? = null,
    firstItemFocusRequester: FocusRequester? = null,
) = BoxWithConstraints {
    // Restores the card focused last when re-entering the grid. See ItemRow for why this isn't
    // Compose's focusRestorer(). Cards are tracked by hasFocus, not isFocused: some (e.g. page
    // links) put the modifier on a wrapper around their focusable part.
    var lastFocusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val restoreFocusRequester = remember { FocusRequester() }
    // Fixed columns get the search grid's wider spacing
    val horizontalSpacing = if (columns != null) 23.dp else 20.dp
    val verticalSpacing = if (columns != null) 43.dp else 16.dp
    // Worked out in whole pixels, rounded down: the gaps and cards each round to pixels on their
    // own, and a row that comes out even a pixel too wide wraps its last card onto the next line.
    val columnWidth = columns?.let {
        with(LocalDensity.current) {
            val available = (maxWidth - startPadding - Overscan.horizontalPadding).toPx().toInt()
            val gaps = horizontalSpacing.roundToPx() * (it - 1)
            ((available - gaps) / it).toDp()
        }
    }
    // TODO: make lazy
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing, alignment),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        maxItemsInEachRow = columns ?: maxItemsInEachRow,
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { onEnter = { restoreFocusRequester.requestFocus() } }
            // Unlike lazy layouts, FlowRow isn't a focus group on its own, and onEnter needs one.
            .focusGroup()
            .padding(start = startPadding, end = Overscan.horizontalPadding)
    ) {
        items.forEachIndexed { index, item ->
            key(item) {
                // Each card sits in a box exactly a column wide, so its own rounding can't
                // push the row past the width either.
                Box(Modifier.thenIfNotNull(columnWidth) { width(it) }) {
                    CarouselItemCard(
                        carouselItem = item,
                        // A card's width is its height times its aspect ratio
                        cardHeight = columnWidth?.let { it / (item.aspectRatio ?: 1f) }
                            ?: cardSize.cardHeight(item.aspectRatio),
                        titleAlign = titleAlign,
                        modifier = Modifier
                            .onFocusChanged { if (it.hasFocus) lastFocusedIndex = index }
                            .thenIf(index == lastFocusedIndex.coerceAtMost(items.lastIndex)) {
                                focusRequester(restoreFocusRequester)
                            }
                            .thenIfNotNull(firstItemFocusRequester.takeIf { index == 0 }) {
                                focusRequester(it)
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemRow(
    items: ImmutableList<CarouselItem>,
    startPadding: Dp,
    cardSize: CardSize,
    titleAlign: TextAlign?,
    alignment: Alignment.Horizontal,
    firstItemFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberLazyListState()
    // Re-entering the row returns to the card focused last (the first card on first entry).
    // Compose's focusRestorer() keeps the focused card in the row's node, which is lost when the
    // page's LazyColumn disposes the row off-screen. Saveable state survives that (the scroll
    // position above does too), so track the focused card there and restore it ourselves.
    var lastFocusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val restoreFocusRequester = remember { FocusRequester() }
    LazyRow(
        state = scrollState,
        // Cards that fit on screen follow the section's justification, like web. A row that
        // doesn't fit scrolls from the start either way.
        horizontalArrangement = Arrangement.spacedBy(20.dp, alignment),
        contentPadding = PaddingValues(start = startPadding, end = Overscan.horizontalPadding),
        // Lazy lists are focus groups already, so onEnter applies. If the card isn't composed,
        // the entry proceeds as usual.
        modifier = modifier
            // Otherwise a row that fits on screen wraps its cards, leaving nothing to align in.
            .fillMaxWidth()
            .focusProperties { onEnter = { restoreFocusRequester.requestFocus() } }
    ) {
        itemsIndexed(items) { index, item ->
            CarouselItemCard(
                carouselItem = item,
                cardHeight = cardSize.cardHeight(item.aspectRatio),
                titleAlign = titleAlign,
                modifier = Modifier
                    .onFocusChanged { if (it.hasFocus) lastFocusedIndex = index }
                    .thenIf(index == lastFocusedIndex.coerceAtMost(items.lastIndex)) {
                        focusRequester(restoreFocusRequester)
                    }
                    .thenIfNotNull(firstItemFocusRequester.takeIf { index == 0 }) {
                        focusRequester(it)
                    }
            )
        }
    }
}

/** How the section itself aligns its title row and cards. */
internal val DisplaySettings.sectionAlignment: Alignment.Horizontal
    get() = justification.alignment

internal val TextJustification.alignment: Alignment.Horizontal
    get() = when (this) {
        TextJustification.LEFT -> Alignment.Start
        TextJustification.CENTER -> Alignment.CenterHorizontally
        TextJustification.RIGHT -> Alignment.End
    }
