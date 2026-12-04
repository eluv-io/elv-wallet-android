package app.eluvio.wallet.screens.property.rows

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import app.eluvio.wallet.util.compose.thenIf
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

/**
 * A section's filter tabs. A tab is selected as soon as it gains focus.
 * Styles follow the web wallet's (box: outlined chips, text: plain labels, image: the option's
 * image).
 */
@Composable
fun SectionFilterRow(
    filter: SectionFilter,
    selectedValue: String?,
    onValueSelected: (String) -> Unit,
    startPadding: Dp,
    modifier: Modifier = Modifier,
    /**
     * How far the row may draw past its start and end edges, for when it sits inside padding.
     * Tabs still start at [startPadding].
     */
    horizontalBleed: Dp = 0.dp,
) {
    val firstItemFocusRequester = remember { FocusRequester() }
    // Lazy rows clip to their bounds, which would cut off the focused tab's scale and glow.
    // Draw past the row's edges by this much, without moving the tabs or the row.
    val verticalBleed = 16.dp
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(
            // The web spaces box tabs 15px apart, plus each tab's 5px right margin.
            when (filter.style) {
                SectionFilter.Style.BOX -> 20.dp
                SectionFilter.Style.TEXT -> 8.dp
                SectionFilter.Style.IMAGE -> 10.dp
            }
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
            FilterTab(
                option = option,
                filter = filter,
                selected = selectedValue == option.value,
                onSelected = onValueSelected,
                modifier = Modifier.thenIf(index == 0) { focusRequester(firstItemFocusRequester) }
            )
        }
        spacer(width = 20.dp)
    }
}

@Composable
private fun FilterTab(
    option: SectionFilter.Option,
    filter: SectionFilter,
    selected: Boolean,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = option.value.ifEmpty { "All" }
    val tabModifier = modifier.onFocusChanged {
        if (it.hasFocus) {
            onSelected(option.value)
        }
    }
    when (filter.style) {
        SectionFilter.Style.TEXT -> Surface(
            onClick = { onSelected(option.value) },
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = if (selected) Color.White else Color(0xFF7B7B7B),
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
                    containerColor = if (selected) activeColor else Color.Transparent,
                    contentColor = if (selected) Color.Black else unselectedColor,
                    focusedContainerColor = activeColor,
                    focusedContentColor = Color.Black,
                    pressedContainerColor = activeColor,
                    pressedContentColor = Color.Black,
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border(
                        BorderStroke(1.dp, if (selected) activeColor else unselectedColor)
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

        SectionFilter.Style.IMAGE -> Surface(
            onClick = { onSelected(option.value) },
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(13.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                pressedContainerColor = Color.Transparent,
            ),
            modifier = tabModifier
        ) {
            AsyncImage(
                model = option.image,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(80.dp)
                    .alpha(if (selected) 1f else 0.5f),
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
