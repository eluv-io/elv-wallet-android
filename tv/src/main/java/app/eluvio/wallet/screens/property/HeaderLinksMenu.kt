package app.eluvio.wallet.screens.property

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import app.eluvio.wallet.navigation.LocalNavigator
import app.eluvio.wallet.screens.property.DynamicPageLayoutState.HeaderMenuItem
import app.eluvio.wallet.util.compose.icons.Checkmark
import app.eluvio.wallet.util.compose.icons.ChevronDown
import app.eluvio.wallet.util.compose.icons.Eluvio
import app.eluvio.wallet.util.compose.icons.Home
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList

// Sizes are the tvOS design's halved (1920pt wide vs 960dp), except the pill's height, which
// matches the other action buttons.
private val PillHeight = 34.dp
private val PillPadding = 14.dp
private val PillGap = 10.dp
private val ChevronWidth = 12.5.dp
private val ChevronHeight = 6.75.dp
private val HomeIconWidth = 18.dp
private val HomeIconHeight = 20.dp
private val LinkIconSize = 24.dp
private val MinWidth = 138.dp
private val MaxWidth = 182.dp
private val MenuGap = 4.5.dp
private val MenuVerticalPadding = 7.dp
private val RowHeight = 33.dp
private val RowSpacing = 4.dp
private val RowPadding = 25.5.dp
private val RowIconGap = 10.5.dp
private val CheckmarkStart = 7.dp

/** How far the focused row's highlight extends past the menu's edges. */
private val RowOverhang = 6.5.dp

/** Room around the menu for its glow, which the popup window would otherwise clip. */
private val GlowRoom = 12.dp

private val MenuTextStyle = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.12.sp,
)

private val UnfocusedChevron = Color(0xFF868686)
private val OpenPillColor = Color(0xFF070809)
private val FocusedContent = Color(0xFF2D2D2D)

/** Glow around the open pill and the menu. */
private val OpenGlow = Glow(Color.White.copy(alpha = 0.5f), 2.5.dp)

private const val EXPAND_MILLIS = 200
private const val FADE_MILLIS = 150

/**
 * The Property page's header menu: a pill naming the current page, which opens a list of the
 * Property's header links, headed by a "Home" item for the Property's main page.
 *
 * [items] starts with the Home item.
 */
@Composable
fun HeaderLinksMenu(items: ImmutableList<HeaderMenuItem>) {
    val navigator = LocalNavigator.current
    // On a page that's neither Home nor a link, nothing is checked and the pill shows Home.
    val pillItem = items.firstOrNull { it.isCurrent } ?: items.first()

    var isOpen by remember { mutableStateOf(false) }
    var pillFocused by remember { mutableStateOf(false) }
    // Whether the pill shows its text. Follows the pill's focus, but stays on through the menu
    // opening and closing: focus leaves the pill for the menu, and comes back when it closes.
    var isExpanded by remember { mutableStateOf(false) }
    val pillFocusRequester = remember { FocusRequester() }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    fun textWidth(text: String): Dp {
        val layout = textMeasurer.measure(text, MenuTextStyle, maxLines = 1, softWrap = false)
        // A dp of slack so the Text doesn't truncate what we measured as fitting.
        return with(density) { layout.size.width.toDp() } + 1.dp
    }

    // Wide enough for the widest row, within the min and max. Rows that don't fit truncate.
    // The expanded pill matches it.
    val menuWidth = items
        .maxOf { RowPadding * 2 + (it.iconWidth()?.let { w -> w + RowIconGap } ?: 0.dp) + textWidth(it.text) }
        .coerceIn(MinWidth, MaxWidth)

    // Drives the pill's whole expand animation: its width, the text reveal, and where its
    // content is centered. Deriving them all from one value keeps them in sync.
    val progress by animateFloatAsState(
        targetValue = if (isExpanded || isOpen) 1f else 0f,
        animationSpec = tween(EXPAND_MILLIS, easing = EaseInOut),
        label = "pill expansion",
    )

    val iconWidth = pillItem.iconWidth()
    val textSpacing = if (iconWidth != null) PillGap else 0.dp
    // What's left for the text once the padding, chevron and icon are taken out.
    val textRoom = menuWidth - PillPadding * 2 - ChevronWidth - PillGap -
        (iconWidth?.let { it + textSpacing } ?: 0.dp)
    val pillTextWidth = minOf(textWidth(pillItem.text), textRoom)
    // Collapsed, the pill shows the page's icon, or its name when there's no icon.
    val textReveal = if (iconWidth != null) progress else 1f
    val collapsedWidth = PillPadding * 2 + (iconWidth ?: pillTextWidth) + PillGap + ChevronWidth

    // The pill keeps its focus while the menu's popup window has the D-pad, so the open style
    // has to override the focused one, not just the unfocused one.
    val openBorder = Border(BorderStroke(1.dp, UnfocusedChevron))
    Box {
        Surface(
            onClick = { isOpen = true },
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            colors = pillColors(isOpen),
            border = if (isOpen) {
                ClickableSurfaceDefaults.border(border = openBorder, focusedBorder = openBorder)
            } else {
                ClickableSurfaceDefaults.border()
            },
            glow = if (isOpen) {
                ClickableSurfaceDefaults.glow(glow = OpenGlow, focusedGlow = OpenGlow)
            } else {
                ClickableSurfaceDefaults.glow(focusedGlow = ToolbarButtonFocusedGlow)
            },
            // The menu's popup window takes the D-pad, but Compose keeps the pill focused
            // underneath, so it would stay zoomed in while the menu is open. A focused scale of 1
            // makes it look unfocused. Closed, 1.05 matches tvOS (tv-material's default is 1.1).
            scale = ClickableSurfaceDefaults.scale(focusedScale = if (isOpen) 1f else 1.05f),
            modifier = Modifier
                .width(lerp(collapsedWidth, menuWidth, progress))
                .height(PillHeight)
                .focusRequester(pillFocusRequester)
                .onFocusChanged {
                    pillFocused = it.isFocused
                    if (it.isFocused) {
                        isExpanded = true
                    } else if (!isOpen) {
                        // Lost focus to something outside the menu (e.g. Search).
                        isExpanded = false
                    }
                },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = PillPadding),
            ) {
                // Icon and text are centered together in the space left of the chevron.
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ItemIcon(pillItem)
                        // Laid out at a fixed width and revealed by widening a clip around
                        // it, so it slides in with the pill's edge instead of fading in over
                        // the chevron, and doesn't re-truncate as the clip animates.
                        Box(
                            Modifier
                                .width((textSpacing + pillTextWidth) * textReveal)
                                .clipToBounds()
                        ) {
                            Text(
                                pillItem.text,
                                style = MenuTextStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .wrapContentWidth(Alignment.Start, unbounded = true)
                                    .padding(start = textSpacing)
                                    .width(pillTextWidth),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(PillGap))
                Icon(
                    Icons.Eluvio.ChevronDown,
                    contentDescription = "Open menu",
                    tint = if (pillFocused && !isOpen) FocusedContent else UnfocusedChevron,
                    modifier = Modifier.size(ChevronWidth, ChevronHeight),
                )
            }
        }

        val menuVisibility = remember { MutableTransitionState(false) }
        menuVisibility.targetState = isOpen
        // Kept around until it's done fading out.
        if (menuVisibility.currentState || menuVisibility.targetState) {
            val positionProvider = remember(density) {
                with(density) {
                    MenuPositionProvider(
                        x = -(RowOverhang + GlowRoom).roundToPx(),
                        y = (MenuGap - GlowRoom).roundToPx(),
                    )
                }
            }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { isOpen = false },
                properties = PopupProperties(focusable = isOpen),
            ) {
                AnimatedVisibility(
                    visibleState = menuVisibility,
                    enter = fadeIn(tween(FADE_MILLIS, easing = EaseInOut)),
                    exit = fadeOut(tween(FADE_MILLIS, easing = EaseInOut)),
                ) {
                    Menu(items, menuWidth) { item ->
                        isOpen = false
                        // We're already on the current page.
                        if (!item.isCurrent) navigator(item.navigationEvent)
                    }
                }
            }
        }
    }

    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isOpen) {
        if (isOpen) {
            wasOpen = true
        } else if (wasOpen) {
            // Closing the menu returns focus to the pill.
            pillFocusRequester.requestFocus()
        }
    }
}

/** The open style overrides the focused one too: the pill keeps its focus while the menu is open. */
@Composable
private fun pillColors(isOpen: Boolean): ClickableSurfaceColors = if (isOpen) {
    ClickableSurfaceDefaults.colors(
        containerColor = OpenPillColor,
        contentColor = Color.White,
        focusedContainerColor = OpenPillColor,
        focusedContentColor = Color.White,
    )
} else {
    ClickableSurfaceDefaults.colors(
        containerColor = ToolbarButtonColor,
        contentColor = Color.White,
        focusedContainerColor = Color.White,
        focusedContentColor = FocusedContent,
    )
}

@Composable
private fun Menu(
    items: ImmutableList<HeaderMenuItem>,
    menuWidth: Dp,
    onSelect: (HeaderMenuItem) -> Unit,
) {
    val initialFocus = remember { FocusRequester() }
    val initialItem = items.firstOrNull { it.isCurrent } ?: items.first()
    Box(Modifier.padding(GlowRoom)) {
        // The rows are wider than the menu, so their highlight can stick out past its edges.
        Surface(
            shape = RoundedCornerShape(15.dp),
            colors = SurfaceDefaults.colors(containerColor = Color(0xFF050505).copy(alpha = 0.9f)),
            glow = OpenGlow,
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = RowOverhang),
        ) {}
        Column(
            verticalArrangement = Arrangement.spacedBy(RowSpacing),
            modifier = Modifier.padding(vertical = MenuVerticalPadding),
        ) {
            items.forEach { item ->
                MenuRow(
                    item,
                    width = menuWidth + RowOverhang * 2,
                    onClick = { onSelect(item) },
                    modifier = if (item == initialItem) {
                        Modifier.focusRequester(initialFocus)
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
    LaunchedEffect(Unit) {
        initialFocus.requestFocus()
    }
}

@Composable
private fun MenuRow(
    item: HeaderMenuItem,
    width: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.5.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            focusedContainerColor = Color(0xFF393939),
            focusedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = Glow(Color(0xFF020202).copy(alpha = 0.5f), 12.dp),
        ),
        modifier = modifier
            .width(width)
            .height(RowHeight)
            .onFocusChanged { focused = it.isFocused },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .alpha(if (focused) 1f else 0.5f)
        ) {
            // In a fixed spot in the leading margin, so it doesn't move the row's content.
            Icon(
                Icons.Eluvio.Checkmark,
                contentDescription = "Selected",
                tint = Color(0xFF959595),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = RowOverhang + CheckmarkStart)
                    .size(10.5.dp, 8.dp)
                    .alpha(if (item.isCurrent) 1f else 0f),
            )
            // Icon and text are centered together.
            Row(
                horizontalArrangement = Arrangement.spacedBy(RowIconGap),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = RowOverhang + RowPadding),
            ) {
                ItemIcon(item)
                Text(
                    item.text,
                    style = MenuTextStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The house for Home, a link's icon if it has one, or nothing. */
@Composable
private fun ItemIcon(item: HeaderMenuItem) {
    if (item.isHome) {
        Icon(
            Icons.Eluvio.Home,
            contentDescription = null,
            modifier = Modifier.size(HomeIconWidth, HomeIconHeight),
        )
    } else if (item.icon != null) {
        AsyncImage(
            model = item.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(LinkIconSize),
        )
    }
}

private fun HeaderMenuItem.iconWidth(): Dp? = when {
    isHome -> HomeIconWidth
    icon != null -> LinkIconSize
    else -> null
}

/** Places the menu below its anchor, left-aligned with it, offset by [x] and [y]. */
private class MenuPositionProvider(private val x: Int, private val y: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(anchorBounds.left + x, anchorBounds.bottom + y)
}
