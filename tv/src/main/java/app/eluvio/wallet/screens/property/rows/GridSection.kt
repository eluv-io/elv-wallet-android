package app.eluvio.wallet.screens.property.rows

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.eluvio.wallet.data.entities.v2.DisplayFormat
import app.eluvio.wallet.data.entities.v2.display.DisplaySettings
import app.eluvio.wallet.screens.common.Overscan
import app.eluvio.wallet.screens.property.DynamicPageLayoutState
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.CarouselItem
import app.eluvio.wallet.screens.property.items.cardHeight
import app.eluvio.wallet.util.cast
import app.eluvio.wallet.util.compose.LocalCardTheme
import app.eluvio.wallet.util.compose.cardTitleAlign
import app.eluvio.wallet.util.compose.focusTrap
import app.eluvio.wallet.util.compose.fromHex
import app.eluvio.wallet.util.compose.thenIf
import app.eluvio.wallet.util.compose.thenIfNotNull
import coil3.compose.AsyncImage

/**
 * What a page needs to split its grid sections into rows of its lazy list (see [gridSection]):
 * the width to pack rows into, and the state the rows of one grid share.
 */
@Stable
class SectionGridsState internal constructor() {
    internal var pageWidthPx by mutableIntStateOf(0)
    internal var density by mutableStateOf(Density(1f))

    /** The selected filter tab of each grid, by its key. Absent means "All", even without a tab. */
    private val selectedFilters = mutableStateMapOf<String, String>()

    /** The measured height of each item a grid is split into, by "key:index". */
    private val itemHeights = mutableStateMapOf<String, Int>()

    /** Focuses a grid's first row, by its key. */
    private val firstRowRequesters = mutableMapOf<String, FocusRequester>()

    internal fun selectedFilter(key: String, filter: DynamicPageLayoutState.Section.SectionFilter?) =
        selectedFilters[key] ?: ""

    internal fun selectFilter(key: String, value: String) {
        selectedFilters[key] = value
    }

    internal fun setItemHeight(key: String, index: Int, heightPx: Int) {
        itemHeights["$key:$index"] = heightPx
    }

    /** How far down the grid its item [index] starts, from the heights measured so far. */
    internal fun itemOffset(key: String, index: Int): Int =
        (0 until index).sumOf { itemHeights["$key:$it"] ?: 0 }

    internal fun firstRowRequester(key: String) =
        firstRowRequesters.getOrPut(key) { FocusRequester() }
}

/** For a lazy list that fills the window's width. */
@Composable
fun rememberSectionGridsState(): SectionGridsState {
    val state = remember { SectionGridsState() }
    state.pageWidthPx = LocalWindowInfo.current.containerSize.width
    state.density = LocalDensity.current
    return state
}

/** Whether [gridSection] can lay out [section]. */
fun DynamicPageLayoutState.Section.Carousel.isGrid() =
    displaySettings?.displayFormat == DisplayFormat.GRID

/**
 * Adds a grid section to a lazy list as several items: its header, then each of its rows, so only
 * the rows on screen are built. Looks like [CarouselSection]'s grid, but the section's background
 * image is drawn at the screen's width rather than cropped to cover the whole grid.
 * Always adds at least one item.
 *
 * [key] has to be unique within the list.
 */
fun LazyListScope.gridSection(
    key: String,
    section: DynamicPageLayoutState.Section.Carousel,
    preferredTopPadding: Dp,
    /** Space above the section's title, on top of [preferredTopPadding]. */
    spacingAbove: Dp,
    grids: SectionGridsState,
    firstItemFocusRequester: FocusRequester?,
) {
    val display = section.displaySettings
    if (display == null || section.items.isEmpty()) {
        item(key = key) { }
        return
    }
    val filter = section.filter
    val selectedFilter = grids.selectedFilter(key, filter)
    val items = filterItems(section.items, filter, selectedFilter)

    val showLogo = display.logoUrl != null
    // Room for the logo, which sits to the left of the first row. See Logo.
    val logoIndent = if (showLogo) Overscan.horizontalPadding + LogoWidth else 0.dp
    val startPadding = if (showLogo) 30.dp else Overscan.horizontalPadding
    val alignment = display.sectionAlignment
    val titleAlign = display.cardTitleAlign

    val density = grids.density
    val rows = webGridRows(
        items,
        rowWidthPx = grids.pageWidthPx -
            with(density) { (logoIndent + startPadding + Overscan.horizontalPadding).roundToPx() },
        spacingPx = with(density) { GridCardSpacing.roundToPx() },
        cardSize = display.cardSize,
        forcedAspectRatio = display.forcedAspectRatio,
        windowWidthPx = grids.pageWidthPx,
        density = density,
    )

    // If the first item is a full-bleed banner, we want to remove the top padding.
    val isFirstItemFullBleed =
        section.items.firstOrNull()?.cast<CarouselItem.BannerWrapper>()?.fullBleed == true
    val topPadding = if (isFirstItemFullBleed) 0.dp else (preferredTopPadding + spacingAbove)

    item(key = "$key:header", contentType = "grid_header") {
        GridPart(section, grids, key, index = 0) {
            Column(
                Modifier
                    .padding(top = topPadding, start = logoIndent)
                    .focusTrap(FocusDirection.Left, FocusDirection.Right)
                    .focusProperties {
                        // Entering the section moving Down goes straight to its cards. Otherwise
                        // View All or the filter tabs would catch it. They're reachable with Up.
                        onEnter = {
                            if (requestedFocusDirection == FocusDirection.Down) {
                                grids.firstRowRequester(key).requestFocus(FocusDirection.Enter)
                            }
                        }
                    }
                    .focusGroup()
            ) {
                val title = display.title?.ifEmpty { null }
                val subtitle = display.subtitle?.ifEmpty { null }
                val hasTitleRow =
                    title != null || subtitle != null || section.viewAllNavigationEvent != null
                if (hasTitleRow) {
                    TitleRow(
                        title,
                        subtitle,
                        section.viewAllNavigationEvent,
                        startPadding,
                        alignment,
                        display.titleIconUrl,
                    )
                }
                if (filter != null) {
                    SectionFilterRow(
                        filter = filter,
                        selectedValue = selectedFilter,
                        onValueSelected = { grids.selectFilter(key, it) },
                        focusItems = {
                            grids.firstRowRequester(key).requestFocus(FocusDirection.Enter)
                        },
                        startPadding = startPadding,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (hasTitleRow || filter != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (rows.isEmpty()) {
        item(key = "$key:empty", contentType = "grid_empty") {
            GridPart(section, grids, key, index = 1) {
                // This shouldn't happen on a properly configured tenant, but just in case, we
                // want to make sure the section's height stays relatively consistent.
                Text(
                    text = "Nothing to display",
                    modifier = Modifier
                        .padding(start = logoIndent + startPadding, bottom = GridRowSpacing)
                        .height(display.cardSize.cardHeight(null))
                        .wrapContentHeight(Alignment.CenterVertically)
                )
            }
        }
        return
    }

    rows.forEachIndexed { rowIndex, row ->
        item(key = "$key:row:$rowIndex", contentType = "grid_row") {
            GridPart(section, grids, key, index = rowIndex + 1) {
                Row(Modifier.padding(bottom = GridRowSpacing)) {
                    if (showLogo) {
                        if (rowIndex == 0) {
                            Logo(display, topPaddingPx = 0f, cardHeight = row.heightDp(density))
                        } else {
                            Spacer(Modifier.width(logoIndent))
                        }
                    }
                    GridRowCards(
                        row,
                        spacing = GridCardSpacing,
                        alignment = alignment,
                        titleAlign = titleAlign,
                        modifier = Modifier
                            .thenIf(rowIndex == 0) { focusRequester(grids.firstRowRequester(key)) }
                            .focusTrap(FocusDirection.Left, FocusDirection.Right)
                            .focusGroup()
                            .padding(start = startPadding, end = Overscan.horizontalPadding),
                        cardModifier = { indexInRow ->
                            Modifier.thenIfNotNull(
                                firstItemFocusRequester.takeIf { rowIndex == 0 && indexInRow == 0 }
                            ) { focusRequester(it) }
                        }
                    )
                }
            }
        }
    }
}

/** Width of the logo column to the left of a section. See [Logo]. */
private val LogoWidth = 95.dp

private fun GridRow.heightDp(density: Density): Dp = with(density) { cardHeightPx.toDp() }

/**
 * One of the items a grid section is split into. Draws its slice of the section's background, so
 * the items line up into one continuous background.
 */
@Composable
private fun GridPart(
    section: DynamicPageLayoutState.Section.Carousel,
    grids: SectionGridsState,
    key: String,
    index: Int,
    content: @Composable () -> Unit,
) {
    val display: DisplaySettings? = section.displaySettings
    CompositionLocalProvider(LocalCardTheme provides section.cardTheme) {
        Box(
            Modifier
                .fillMaxWidth()
                .thenIfNotNull(display?.inlineBackgroundColor) { background(Color.fromHex(it)) }
                .onSizeChanged { grids.setItemHeight(key, index, it.height) }
        ) {
            val imageUrl = display?.inlineBackgroundImageUrl
            if (imageUrl != null) {
                Box(Modifier.matchParentSize().clipToBounds()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        alignment = Alignment.TopStart,
                        modifier = Modifier
                            // Read at layout, so it follows the parts above as they're measured.
                            .offset { IntOffset(0, -grids.itemOffset(key, index)) }
                            .wrapContentHeight(Alignment.Top, unbounded = true)
                            .fillMaxWidth()
                    )
                }
            }
            content()
        }
    }
}

