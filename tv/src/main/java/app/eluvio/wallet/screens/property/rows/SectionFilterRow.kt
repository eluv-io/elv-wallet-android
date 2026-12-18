package app.eluvio.wallet.screens.property.rows

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.eluvio.wallet.screens.common.Overscan
import app.eluvio.wallet.screens.common.spacer
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.CarouselItem
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.Section.SectionFilter
import app.eluvio.wallet.screens.property.ToolbarButtonFocusedGlow
import app.eluvio.wallet.theme.body_32
import app.eluvio.wallet.theme.label_24
import app.eluvio.wallet.util.compose.thenIf
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

/**
 * A section's filter tabs. Pressing a tab selects it. Pressing the selected tab goes back to all
 * the items, and moves focus to the "All" tab, or to the first item when there's no such tab.
 * Styles follow the web wallet's (box: outlined chips, text: plain labels, image: the option's
 * image, with its name below while it's focused or selected).
 */
@Composable
fun SectionFilterRow(
    filter: SectionFilter,
    /** Empty for "All", even when there's no tab for it. */
    selectedValue: String,
    onValueSelected: (String) -> Unit,
    /** Focuses the first of the items the tabs filter. */
    focusItems: () -> Unit,
    startPadding: Dp,
    modifier: Modifier = Modifier,
    /**
     * How far the row may draw past its start and end edges, for when it sits inside padding.
     * Tabs still start at [startPadding].
     */
    horizontalBleed: Dp = 0.dp,
    /** Centers the tabs when they fit. They still scroll from the start when they don't. */
    centered: Boolean = false,
) {
    val firstItemFocusRequester = remember { FocusRequester() }
    val allFocusRequester = remember { FocusRequester() }
    val hasAll = filter.options.any { it.value.isEmpty() }
    val scope = rememberCoroutineScope()
    val onPress: (String) -> Unit = { value ->
        if (value != selectedValue) {
            onValueSelected(value)
        } else {
            onValueSelected("")
            scope.launch {
                // Once the unfiltered items are drawn, so the first one is there to focus.
                withFrameNanos { }
                if (hasAll) allFocusRequester.requestFocus() else focusItems()
            }
        }
    }
    // Lazy rows clip to their bounds, which would cut off the focused tab's scale and glow.
    // Draw past the row's edges by this much, without moving the tabs or the row.
    val verticalBleed = 16.dp
    val listState = rememberLazyListState()
    val overflows by remember {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(
            // The web spaces box tabs 15px apart, plus each tab's 5px right margin.
            when (filter.style) {
                SectionFilter.Style.BOX -> 20.dp
                SectionFilter.Style.TEXT -> 8.dp
                SectionFilter.Style.IMAGE -> 10.dp
            },
            if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(
            start = startPadding + horizontalBleed,
            end = Overscan.horizontalPadding,
            top = verticalBleed,
            bottom = verticalBleed,
        ),
        modifier = modifier
            .bleed(horizontal = horizontalBleed, vertical = verticalBleed)
            .focusRestorer(firstItemFocusRequester),
    ) {
        itemsIndexed(filter.options) { index, option ->
            val selected = selectedValue == option.value
            FilterTab(
                option = option,
                filter = filter,
                selected = selected,
                // With no "All" tab to show that nothing is filtered out, every tab looks
                // selected instead.
                looksSelected = selected || (!hasAll && selectedValue.isEmpty()),
                onSelected = onPress,
                modifier = Modifier
                    .thenIf(index == 0) { focusRequester(firstItemFocusRequester) }
                    .thenIf(option.value.isEmpty()) { focusRequester(allFocusRequester) }
            )
        }
        // Only needed for scrolling, and would push centered tabs off center.
        if (!centered || overflows) {
            spacer(width = 20.dp)
        }
    }
}

@Composable
private fun FilterTab(
    option: SectionFilter.Option,
    filter: SectionFilter,
    selected: Boolean,
    looksSelected: Boolean,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = option.value.ifEmpty { "All" }
    var focused by remember { mutableStateOf(false) }
    val tabModifier = modifier.onFocusChanged { focused = it.hasFocus }
    when (filter.style) {
        SectionFilter.Style.TEXT -> Surface(
            onClick = { onSelected(option.value) },
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = if (looksSelected) Color.White else Color(0xFF7B7B7B),
                pressedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
            ),
            modifier = tabModifier
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.body_32,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        // Copied from the web wallet's .attribute-filter__option--box, 1px to 1dp.
        SectionFilter.Style.BOX -> {
            // --property-text-secondary
            val unselectedColor = Color(0xFFCCCCCC)
            // --property-text-primary. The web's hover, focus and active states all look alike.
            val activeColor = Color.White
            // --property-filter-border-radius
            val shape = when (filter.corners) {
                SectionFilter.Corners.ROUNDED -> RoundedCornerShape(7.dp)
                SectionFilter.Corners.SQUARED -> RectangleShape
                SectionFilter.Corners.ALTERNATING ->
                    RoundedCornerShape(topStart = 7.dp, bottomEnd = 7.dp)
            }
            Surface(
                onClick = { onSelected(option.value) },
                shape = ClickableSurfaceDefaults.shape(shape),
                // The web keeps the selected tab scaled up too, but scaling grows it past its
                // edges, so the first tab would stick out past the View All button above it.
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
                // Selected and focused look the same on the web, so tell focus apart with a glow,
                // like the top action buttons.
                glow = ClickableSurfaceDefaults.glow(focusedGlow = ToolbarButtonFocusedGlow),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = if (looksSelected) activeColor else Color.Transparent,
                    contentColor = if (looksSelected) Color.Black else unselectedColor,
                    focusedContainerColor = activeColor,
                    focusedContentColor = Color.Black,
                    pressedContainerColor = activeColor,
                    pressedContentColor = Color.Black,
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border(
                        BorderStroke(1.dp, if (looksSelected) activeColor else unselectedColor)
                    ),
                    focusedBorder = Border(BorderStroke(1.dp, activeColor)),
                ),
                modifier = tabModifier.widthIn(min = 120.dp)
            ) {
                Text(
                    text = label,
                    // The section page's filter font size, 14px.
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp, vertical = 5.dp),
                )
            }
        }

        SectionFilter.Style.IMAGE -> Box {
            Surface(
                onClick = { onSelected(option.value) },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(13.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    pressedContainerColor = Color.Transparent,
                ),
                // Room for the name below.
                modifier = tabModifier.padding(bottom = 20.dp)
            ) {
                AsyncImage(
                    model = option.image,
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(80.dp)
                        .alpha(if (looksSelected) 1f else 0.5f),
                )
            }
            // The name while focused or selected, a touch smaller than card titles. "All" has
            // none, and none show while every tab only looks selected. It's as wide as the tab
            // (matchParentSize), so a long name is cut off instead of widening it.
            Text(
                text = option.value,
                style = MaterialTheme.typography.label_24.copy(fontSize = 8.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .matchParentSize()
                    .wrapContentHeight(Alignment.Bottom)
                    .alpha(if (selected || focused) 1f else 0f),
            )
        }
    }
}

/** [items] filtered down to the ones matching [value] of [filter]'s attribute. */
@Composable
fun rememberFilteredItems(
    items: ImmutableList<CarouselItem>,
    filter: SectionFilter?,
    /** Null or empty ("All") means no filtering. */
    value: String?,
): ImmutableList<CarouselItem> {
    return remember(items, filter, value) { filterItems(items, filter, value) }
}

/** The items a filter tab shows. Null or empty [value] ("All") means no filtering. */
fun filterItems(
    items: ImmutableList<CarouselItem>,
    filter: SectionFilter?,
    value: String?,
): ImmutableList<CarouselItem> {
    return if (filter == null || value.isNullOrEmpty()) {
        items
    } else {
        items
            .filterIsInstance<CarouselItem.Media>()
            .filter {
                if (filter.attributeId == MEDIA_TYPE_FILTER) {
                    it.entity.mediaType == value
                } else {
                    it.entity.attributes
                        .firstOrNull { attribute -> attribute.id == filter.attributeId }
                        ?.values
                        ?.any { tag -> tag.value == value } == true
                }
            }
            .toImmutableList()
    }
}

/**
 * Measures the content [horizontal]/[vertical] larger on each side and draws it shifted out by
 * as much, while reporting the original size. The content gets room to draw past its edges, and
 * the layout around it doesn't change.
 */
private fun Modifier.bleed(horizontal: Dp, vertical: Dp): Modifier = layout { measurable, constraints ->
    val h = horizontal.roundToPx()
    val v = vertical.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = 2 * h, vertical = 2 * v))
    layout(
        (placeable.width - 2 * h).coerceAtLeast(0),
        (placeable.height - 2 * v).coerceAtLeast(0),
    ) {
        placeable.place(-h, -v)
    }
}

/** A special filter "attribute" that filters by the media's type. */
private const val MEDIA_TYPE_FILTER = "__media-type"
