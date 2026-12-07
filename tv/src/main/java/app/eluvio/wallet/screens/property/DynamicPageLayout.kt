package app.eluvio.wallet.screens.property

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.eluvio.wallet.data.FabricUrl
import app.eluvio.wallet.data.PropertyLink
import app.eluvio.wallet.data.entities.MediaEntity
import app.eluvio.wallet.data.entities.RedeemableOfferEntity
import app.eluvio.wallet.data.entities.v2.DisplayFormat
import app.eluvio.wallet.data.entities.v2.display.SimpleDisplaySettings
import app.eluvio.wallet.data.permissions.PermissionContext
import app.eluvio.wallet.navigation.LocalNavigator
import app.eluvio.wallet.navigation.NavigationEvent
import app.eluvio.wallet.navigation.asReplace
import app.eluvio.wallet.screens.common.DelayedFullscreenLoader
import app.eluvio.wallet.screens.common.VideoPlayer
import app.eluvio.wallet.screens.property.rows.BannerSection
import app.eluvio.wallet.screens.property.rows.CarouselSection
import app.eluvio.wallet.screens.property.rows.DescriptionSection
import app.eluvio.wallet.screens.property.rows.HeroActionsSection
import app.eluvio.wallet.screens.property.rows.SectionGridsState
import app.eluvio.wallet.screens.property.rows.SectionHeader
import app.eluvio.wallet.screens.property.rows.TitleSection
import app.eluvio.wallet.screens.property.rows.gridSection
import app.eluvio.wallet.screens.property.rows.isGrid
import app.eluvio.wallet.screens.property.rows.rememberSectionGridsState
import app.eluvio.wallet.theme.EluvioThemePreview
import app.eluvio.wallet.util.compose.icons.Eluvio
import app.eluvio.wallet.util.compose.icons.MyItemsStack
import app.eluvio.wallet.util.compose.icons.Profile
import app.eluvio.wallet.util.compose.icons.Search
import app.eluvio.wallet.util.compose.icons.Switcher
import app.eluvio.wallet.util.toHtmlAnnotated
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun DynamicPageLayout(state: DynamicPageLayoutState) {
    if (state.isEmpty()) {
        DelayedFullscreenLoader()
        return
    }
    val bgImage = @Composable {
        if (state.backgroundImageUrl != null) {
            AsyncImage(
                model = state.backgroundImageUrl,
                contentScale = ContentScale.FillWidth,
                contentDescription = "Background",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
    val scrollState = rememberLazyListState()
    val scrolledFromTop = rememberScrolledFromTop(scrollState)

    val backgroundColor = state.backgroundColor
    if (backgroundColor != null) {
        Box(Modifier.fillMaxSize().background(backgroundColor))
    }
    // The background art scrolls away with the page.
    Box(Modifier.fillMaxSize().offset { IntOffset(0, -scrolledFromTop()) }) {
        val backgroundVideo = state.backgroundVideo
        if (backgroundVideo != null) {
            VideoPlayer(
                mediaSource = backgroundVideo,
                modifier = Modifier.fillMaxSize(),
                fallback = bgImage
            )
        } else {
            bgImage()
        }
        if (backgroundVideo != null || state.backgroundImageUrl != null) {
            // Matches web's .page-background__gradient: a 40% black tint over the background art,
            // fading into the page's background color over the bottom 20%.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.4f),
                            0.8f to Color.Black.copy(alpha = 0.4f),
                            1.0f to (backgroundColor ?: Color.Black),
                        )
                    )
            )
        }
    }

    val listFocusRequester = remember { FocusRequester() }
    val grids = rememberSectionGridsState()
    val firstItemFocusRequester = remember { FocusRequester() }
    // Nothing is focused when the page opens. Until the first D-pad press, the top action buttons
    // can't take focus, so that press enters the list, which sends it to the first item.
    var firstFocus by rememberSaveable { mutableStateOf(true) }
    val searchFocusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    // When nothing above the first focusable section can take focus (e.g. full-bleed banners fill
    // the screen), no D-pad press can reach the list on its own.
    val firstFocusableSectionIndex by rememberUpdatedState(
        state.sections.indexOfFirst { it.hasFocusableItems() }
    )
    fun isFirstFocusableOffScreen(): Boolean {
        val visibleItems = scrollState.layoutInfo.visibleItemsInfo
        return firstFocusableSectionIndex > 0 && visibleItems.isNotEmpty() &&
            visibleItems.none { it.index == firstFocusableSectionIndex }
    }

    TopActionRow(
        state,
        scrollState,
        listFocusRequester,
        canFocus = !firstFocus,
        searchFocusRequester,
        onMoveDown = {
            isFirstFocusableOffScreen().also { offScreen ->
                if (offScreen) {
                    scope.launch {
                        scrollState.scrollToItem(firstFocusableSectionIndex)
                        firstItemFocusRequester.requestFocus()
                    }
                }
            }
        },
    )

    // In that case, start with the search button focused. Watched rather than checked once,
    // because images loading in can push the first focusable section off screen.
    LaunchedEffect(Unit) {
        snapshotFlow { firstFocus && isFirstFocusableOffScreen() }.first { it }
        firstFocus = false
        withFrameNanos { } // Let the top action row recompose as focusable.
        searchFocusRequester.requestFocus()
    }

    LazyColumn(
        state = scrollState,
        // Room below the last section once it's scrolled into view.
        contentPadding = PaddingValues(bottom = 80.dp),
        modifier = Modifier
            .focusRequester(listFocusRequester)
            // Lazy lists are focus groups, so onEnter applies here. It has to redirect the focus
            // move in-flight: moving focus from onFocusChanged instead makes the original move
            // fail, and the View system then re-runs the key press from the new focus, skipping
            // a row.
            .focusProperties {
                onEnter = {
                    if (firstFocus) {
                        firstFocus = false
                        // If the first item isn't composed, the entry proceeds as usual.
                        firstItemFocusRequester.requestFocus(FocusDirection.Enter)
                    }
                }
            }
    ) {
        sections(state.sections, firstItemPadding = 48.dp, firstItemFocusRequester, grids)
    }
}

/**
 * Returns how far [state] has scrolled from the very top of the list, in px. Call it from a
 * layout-phase lambda (like Modifier.offset's) so it tracks every scroll frame.
 * Lazy lists only know the size of the items they've laid out, so this remembers every size it
 * sees. Until all the items above the first visible one have been seen (after a jump with
 * scrollToItem), this assumes the top is far out of view.
 */
@Composable
private fun rememberScrolledFromTop(state: LazyListState): () -> Int {
    val itemSizes = remember(state) { mutableMapOf<Int, Int>() }
    return remember(state) {
        {
            // layoutInfo isn't re-emitted on scrolls that don't add or remove items, but the
            // scroll offset is, so it drives the updates and item sizes are only cached here.
            state.layoutInfo.visibleItemsInfo.forEach { itemSizes[it.index] = it.size }
            val sizesAbove = (0 until state.firstVisibleItemIndex).map { itemSizes[it] }
            if (sizesAbove.any { it == null }) {
                Int.MAX_VALUE / 2
            } else {
                sizesAbove.sumOf { it!! } + state.firstVisibleItemScrollOffset
            }
        }
    }
}

/**
 * Renders the [sections] inside a [LazyColumn].
 */
fun LazyListScope.sections(
    sections: List<DynamicPageLayoutState.Section>,
    // Some sections might have different handling for top padding, so we pass it to the row itself,
    // rather than just add it before the sections.
    // E.g. Carousels will add the padding before the content, but still put the Background with no padding, so
    // it will reach the top of the screen if it happens to be the first element in the page.
    firstItemPadding: Dp = 0.dp,
    // Attached to the first item of the first section that has focusable items.
    firstItemFocusRequester: FocusRequester? = null,
    // When given, grid sections are split into a list item per row, so only the rows on screen
    // are built. Each section still starts with one item of its own, which the first focusable
    // section's index relies on.
    grids: SectionGridsState? = null,
) {
    val firstFocusableSectionIndex = sections.indexOfFirst { it.hasFocusableItems() }
    sections.forEachIndexed { index, section ->
        val preferredTopPadding = if (index == 0) firstItemPadding else 0.dp
        val spacingAbove = spacingBelow(sections.getOrNull(index - 1))
        val sectionFirstItemFocusRequester =
            firstItemFocusRequester.takeIf { index == firstFocusableSectionIndex }
        if (grids != null && section is DynamicPageLayoutState.Section.Carousel && section.isGrid()) {
            gridSection(
                key = "grid:$index",
                section,
                preferredTopPadding,
                spacingAbove,
                grids,
                sectionFirstItemFocusRequester,
            )
            return@forEachIndexed
        }
        item(contentType = section::class) {
            // For now, only CarouselSection can override the top padding, so we just pass it
            // as a modifier for other sections.
            val modifier = Modifier.padding(top = preferredTopPadding)
            when (section) {
                is DynamicPageLayoutState.Section.Banner -> BannerSection(item = section, modifier)

                is DynamicPageLayoutState.Section.Carousel -> CarouselSection(
                    item = section,
                    preferredTopPadding,
                    spacingAbove,
                    firstItemFocusRequester = sectionFirstItemFocusRequester,
                )

                is DynamicPageLayoutState.Section.Description -> DescriptionSection(
                    item = section,
                    modifier
                )

                is DynamicPageLayoutState.Section.Title -> TitleSection(item = section, modifier)

                is DynamicPageLayoutState.Section.HeroActions -> HeroActionsSection(
                    item = section,
                    modifier,
                    firstItemFocusRequester = sectionFirstItemFocusRequester,
                )

                is DynamicPageLayoutState.Section.SectionHeader -> SectionHeader(item = section, modifier)
            }
        }
    }
}

/**
 * Space above a carousel or grid that comes after [previous]. The hero's parts end with padding of
 * their own, so a section right below one needs less: these match the gaps tvOS leaves.
 */
private fun spacingBelow(previous: DynamicPageLayoutState.Section?): Dp = when (previous) {
    is DynamicPageLayoutState.Section.Title,
    is DynamicPageLayoutState.Section.Description -> 0.dp
    is DynamicPageLayoutState.Section.HeroActions -> 20.dp
    else -> 40.dp
}

/** Mirrors the sections that render something focusable (see [CarouselSection]'s early return). */
private fun DynamicPageLayoutState.Section.hasFocusableItems(): Boolean = when (this) {
    // Full-bleed banners can't take focus (see BannerItem).
    is DynamicPageLayoutState.Section.Carousel -> displaySettings != null &&
        items.any { it !is DynamicPageLayoutState.CarouselItem.BannerWrapper || !it.fullBleed }
    is DynamicPageLayoutState.Section.HeroActions -> actions.isNotEmpty()
    else -> false
}

@Composable
private fun TopActionRow(
    state: DynamicPageLayoutState,
    listScrollState: LazyListState,
    listFocusRequester: FocusRequester,
    canFocus: Boolean,
    searchFocusRequester: FocusRequester,
    /** Returns true if it handled moving focus down into the list. */
    onMoveDown: () -> Boolean,
) {
    val actionButtons = buildList<@Composable () -> Unit> {
        val headerLinks = state.headerLinks
        if (headerLinks != null) {
            // Header links replace the subproperty switcher. The menu needs a link besides Home.
            if (headerLinks.size > 1) {
                add @Composable { HeaderLinksMenu(headerLinks) }
            }
        } else if (state.propertyLinks.size > 1) {
            add @Composable { PropertySwitcher(state) }
        }

        state.profileNavigationEvent
            ?.let { add @Composable { ProfileButton(it) } }

        state.myItemsNavigationEvent
            ?.let { add @Composable { MyItemsButton(it) } }

        state.searchNavigationEvent
            ?.let { add @Composable { SearchButton(it, Modifier.focusRequester(searchFocusRequester)) } }
    }
    val scope = rememberCoroutineScope()
    val offset by remember(listScrollState) {
        derivedStateOf {
            if (listScrollState.firstVisibleItemIndex == 0) {
                listScrollState.firstVisibleItemScrollOffset
            } else {
                // This assumes that the first item in the list is tall enough to make the search
                // button completely scroll off the screen
                Int.MAX_VALUE
            }
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp, alignment = Alignment.End),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 41.dp, end = 41.dp)
            .zIndex(100f) // float above everything else
            .offset { IntOffset(0, -offset) }
            .focusProperties {
                this.canFocus = canFocus
                down = listFocusRequester
            }
            .onPreviewKeyEvent {
                it.type == KeyEventType.KeyDown && it.key == Key.DirectionDown && onMoveDown()
            }
            .onFocusChanged {
                if (it.hasFocus) {
                    // When search button gains focus, make sure list is scrolled to the top
                    scope.launch {
                        listScrollState.animateScrollToItem(0)
                    }
                }
            },
    ) {
        if (actionButtons.isEmpty()) {
            // Dummy element to capture focus at the top of the page
            Surface(onClick = { }, content = {}, modifier = Modifier.size(0.dp))
        } else {
            actionButtons.forEach { it() }
        }
    }
}

@Composable
private fun ProfileButton(profileNavigationEvent: NavigationEvent) {
    val navigator = LocalNavigator.current
    ActionButton(
        icon = Icons.Eluvio.Profile,
        onClick = { navigator(profileNavigationEvent) },
        contentDescription = "Profile"
    )
}

@Composable
private fun MyItemsButton(myItemsNavigationEvent: NavigationEvent) {
    val navigator = LocalNavigator.current
    ActionButton(
        icon = Icons.Eluvio.MyItemsStack,
        onClick = { navigator(myItemsNavigationEvent) },
        contentDescription = "My Items"
    )
}

@Composable
private fun SearchButton(searchNavigationEvent: NavigationEvent, modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current
    ActionButton(
        icon = Icons.Eluvio.Search,
        onClick = { navigator(searchNavigationEvent) },
        contentDescription = "Search",
        modifier = modifier,
    )
}

@Composable
private fun PropertySwitcher(state: DynamicPageLayoutState) {
    var expanded by remember { mutableStateOf(false) }
    ActionButton(
        icon = Icons.Eluvio.Switcher,
        onClick = { expanded = true },
        contentDescription = "Switch Properties"
    ) {
        val navigator = LocalNavigator.current
        if (expanded) {
            val yOffset = LocalDensity.current.run { 10.dp.roundToPx() }
            val positionProvider = remember(yOffset) { LeftAlignedPopupPositionProvider(yOffset) }
            Popup(
                properties = PopupProperties(focusable = true),
                popupPositionProvider = positionProvider,
                onDismissRequest = { expanded = false }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .width(IntrinsicSize.Min)
                        .background(Color(0xFFa3a3a3), shape = MaterialTheme.shapes.large)
                        .padding(vertical = 10.dp)
                ) {
                    state.propertyLinks.forEach { property ->
                        Surface(
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = Color.Transparent,
                                contentColor = Color(0xFF2D2D2D),
                                focusedContainerColor = Color.White,
                                focusedContentColor = Color(0xFF2d2d2d),
                            ),
                            onClick = {
                                expanded = false
                                if (!property.isCurrent) {
                                    navigator(
                                        PropertyDetailNavArgs(
                                            property.id,
                                            propertyLinks = state.propertyLinks
                                        ).asReplace()
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .width(IntrinsicSize.Max)
                                    .padding(
                                        start = 10.dp,
                                        end = 40.dp,
                                        top = 6.dp,
                                        bottom = 6.dp
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    modifier = Modifier.alpha(if (property.isCurrent) 1f else 0f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(property.name, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

class LeftAlignedPopupPositionProvider(private val yOffset: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        return IntOffset(
            anchorBounds.left - popupContentSize.width + anchorBounds.width,
            anchorBounds.top + anchorBounds.height + yOffset
        )
    }
}

/** The page header's buttons, unfocused. */
internal val ToolbarButtonColor = Color(0xFF2D2D2D)
internal val ToolbarButtonFocusedGlow = Glow(Color.White, 10.dp)

@Composable
private fun ActionButton(
    icon: ImageVector,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        // Matches tvOS (and the header links menu's pill): solid dark grey, swapping to a solid
        // white circle that scales up and glows when focused.
        colors = ClickableSurfaceDefaults.colors(
            containerColor = ToolbarButtonColor,
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color(0xFF2d2d2d),
        ),
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.2f),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = ToolbarButtonFocusedGlow),
        modifier = modifier.size(35.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
        content()
    }
}

@Composable
@Preview(device = Devices.TV_720p)
private fun DynamicPageLayoutPreview() = EluvioThemePreview {
    DynamicPageLayout(
        DynamicPageLayoutState(
            searchNavigationEvent = NavigationEvent.GoBack,
            propertyLinks = listOf(
                PropertyLink(
                    id = "1",
                    name = "Link 1",
                    isCurrent = true,
                ),
                PropertyLink(
                    id = "2",
                    name = "Link 2",
                    isCurrent = false,
                ),
            ),
            sections = listOf(
                DynamicPageLayoutState.Section.Title("1", "Title".toHtmlAnnotated()),
                DynamicPageLayoutState.Section.Banner(
                    "2",
                    object : FabricUrl {
                        override val url = "https://foo.com/image.jpg"
                        override val imageHash = null
                    },
                ),
                DynamicPageLayoutState.Section.Description("3", "Description".toHtmlAnnotated()),
                DynamicPageLayoutState.Section.Carousel(
                    permissionContext = PermissionContext(propertyId = "p", sectionId = "4"),
                    displaySettings = SimpleDisplaySettings(
                        title = "Carousel",
                        subtitle = "Subtitle",
                        displayFormat = DisplayFormat.CAROUSEL,
                    ),
                    items = persistentListOf(
                        DynamicPageLayoutState.CarouselItem.Media(
                            permissionContext = PermissionContext(propertyId = "property1"),
                            entity = MediaEntity().apply {
                                id = "1"
                                name = "Media 1"
                                mediaType = "image"
                            },
                            playbackProgress = null,
                            forceDisabled = false,
                        ),
                        DynamicPageLayoutState.CarouselItem.RedeemableOffer(
                            permissionContext = PermissionContext(propertyId = "property1"),
                            forceDisabled = false,
                            offerId = "1",
                            name = "Offer 1",
                            fulfillmentState = RedeemableOfferEntity.FulfillmentState.AVAILABLE,
                            contractAddress = "0x123",
                            tokenId = "1",
                            imageUrl = null,
                            animation = null,
                        )
                    )
                )
            )
        )
    )
}
