package app.eluvio.wallet.screens.common

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.eluvio.wallet.BuildConfig
import app.eluvio.wallet.data.AspectRatio
import app.eluvio.wallet.data.entities.LiveVideoInfoEntity
import app.eluvio.wallet.data.entities.MediaEntity
import app.eluvio.wallet.data.entities.getEventStartDateTimeString
import app.eluvio.wallet.data.entities.isVideo
import app.eluvio.wallet.data.entities.timeUntilStateChange
import app.eluvio.wallet.data.entities.v2.display.DisplaySettings
import app.eluvio.wallet.data.entities.v2.display.DisplaySettingsEntity
import app.eluvio.wallet.data.entities.v2.display.thumbnailUrlAndRatio
import app.eluvio.wallet.data.entities.v2.display.withOverrides
import app.eluvio.wallet.data.entities.v2.permissions.PermissionBehavior
import app.eluvio.wallet.data.entities.v2.permissions.VolatilePermissionSettings
import app.eluvio.wallet.data.permissions.PermissionContext
import app.eluvio.wallet.navigation.LocalNavigator
import app.eluvio.wallet.navigation.Navigator
import app.eluvio.wallet.navigation.asPush
import app.eluvio.wallet.navigation.onClickTarget
import app.eluvio.wallet.theme.EluvioThemePreview
import app.eluvio.wallet.theme.button_24
import app.eluvio.wallet.theme.disabledItemAlpha
import app.eluvio.wallet.util.compose.LocalCardTheme
import app.eluvio.wallet.util.compose.cardShape
import app.eluvio.wallet.util.compose.isCircular
import app.eluvio.wallet.util.compose.requestInitialFocus
import app.eluvio.wallet.util.compose.thenIf
import io.github.xilinjia.krdb.ext.realmListOf
import io.github.xilinjia.krdb.types.RealmInstant
import kotlinx.coroutines.delay

typealias MediaClickHandler = (MediaEntity, PermissionContext?) -> Unit

private val UnauthorizedTextScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.8f),
)

@Composable
fun MediaItemCard(
    media: MediaEntity,
    modifier: Modifier = Modifier,
    displayOverrides: DisplaySettings? = null,
    permissionContext: PermissionContext? = null,
    forceDisabled: Boolean = false,
    onMediaItemClick: MediaClickHandler = defaultMediaItemClickHandler(LocalNavigator.current),
    cardHeight: Dp = 150.dp,
    shape: Shape = MaterialTheme.shapes.medium,
    enablePurchaseOptionsOverlay: Boolean = true,
    playbackProgress: Float? = null
) {
    val liveVideoState by rememberLiveVideoState(media.liveVideoInfo)
    val displaySettings = media.requireDisplaySettings().withOverrides(displayOverrides)
    val imageUrl = displaySettings.thumbnailUrlAndRatio(media.isVideo)?.first ?: ""
    val aspectRatio = displaySettings.mediaCardAspectRatio(media.isVideo)
    // Circular cards don't react to focus at all: no dim, and the same overlay either way.
    val circular = LocalCardTheme.current.isCircular(aspectRatio)
    if (forceDisabled || media.isDisabled) {
        DisabledCard(imageUrl, media, liveVideoState, shape, cardHeight, aspectRatio, modifier)
    } else {
        val showPurchaseOptions =
            enablePurchaseOptionsOverlay && (media.showPurchaseOptions || media.showAlternatePage)
        val liveTag: @Composable BoxScope.() -> Unit = {
            val liveState = liveVideoState
            if (liveState != null && media.mediaType == MediaEntity.MEDIA_TYPE_VIDEO) {
                LiveVideoTag(liveState, circular)
            }
        }
        // Shown focused or not: it says something about the content, it isn't a focus affordance.
        // The Surface clips to the card's shape, so the bar's ends follow the card's corners.
        val progressBar: @Composable BoxScope.() -> Unit = {
            if (playbackProgress != null && playbackProgress > 0) {
                ProgressBar(playbackProgress, Modifier.align(Alignment.BottomCenter))
            }
        }
        val restingOverlay: @Composable BoxScope.() -> Unit = {
            progressBar()
            if (media.mediaType == MediaEntity.MEDIA_TYPE_VIDEO) {
                val liveState = liveVideoState
                if (liveState != null) {
                    liveTag()
                } else {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.Center)
                            .alpha(0.75f)
                    )
                }
            }
        }
        ImageCard(
            imageUrl = imageUrl,
            contentDescription = media.nameOrLockedName(),
            shape = shape,
            aspectRatio = aspectRatio,
            respondToFocus = !circular,
            alwaysDim = showPurchaseOptions,
            focusedOverlay = if (circular) restingOverlay else {
                {
                    val padding = if (aspectRatio == AspectRatio.WIDE) 12.dp else 8.dp
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            // Inaccessible content darkens from the first text line down to
                            // the card's bottom edge, on top of its flat dim, so the CTA and
                            // metadata read. No top padding, so it starts right at that line.
                            .thenIf(showPurchaseOptions) {
                                fillMaxWidth().background(UnauthorizedTextScrim)
                            }
                            .padding(start = padding, end = padding, bottom = padding)
                    ) {
                        // Sits just above the metadata, sharing its left edge.
                        if (showPurchaseOptions) {
                            val text = if (BuildConfig.DISABLE_PURCHASE_PROMPTS) {
                                "You don't have access to this media"
                            } else {
                                "View purchase options"
                            }
                            Text(
                                text = text.uppercase(),
                                style = MaterialTheme.typography.button_24,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                        MetadataTexts(displaySettings)
                    }
                    progressBar()
                    liveTag()
                }
            },
            unFocusedOverlay = restingOverlay,
            onClick = { onMediaItemClick(media, permissionContext) },
            modifier = modifier
                .height(cardHeight)
                .aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)
        )
    }
}

// make sure the live video info updates when we reach timestamps that change the ui state
@Composable
fun rememberLiveVideoState(liveVideoInfo: LiveVideoInfoEntity?): State<LiveVideoState?> {
    val liveVideoState = remember { mutableStateOf<LiveVideoState?>(null) }
    val context = LocalContext.current
    LaunchedEffect(liveVideoInfo) {
        if (liveVideoInfo == null) {
            liveVideoState.value = null
            return@LaunchedEffect
        }
        liveVideoState.value = LiveVideoState.from(liveVideoInfo, context)
        while (true) {
            val timeUntilChange = liveVideoInfo.timeUntilStateChange()
            if (timeUntilChange != null) {
                delay(timeUntilChange)
                liveVideoState.value = LiveVideoState.from(liveVideoInfo, context)
            } else {
                break
            }
        }
    }
    return liveVideoState
}

@Composable
private fun DisabledCard(
    imageUrl: String,
    media: MediaEntity,
    liveState: LiveVideoState?,
    shape: Shape,
    cardHeight: Dp,
    aspectRatio: Float,
    modifier: Modifier = Modifier,
) {
    val cardTheme = LocalCardTheme.current
    // Resolved here (and not just inside ImageCard) because we also clip to it below.
    val cardShape = cardTheme.cardShape(aspectRatio, shape)
    val circular = cardTheme.isCircular(aspectRatio)
    val restingOverlay: @Composable BoxScope.() -> Unit = {
        if (media.mediaType == MediaEntity.MEDIA_TYPE_VIDEO) {
            val liveState = liveState
            if (liveState != null) {
                LiveVideoTag(liveState, circular)
            } else {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.Center)
                        .alpha(0.75f)
                )
            }
        }
    }
    ImageCard(
        imageUrl = imageUrl,
        contentDescription = media.nameOrLockedName(),
        shape = cardShape,
        scale = ClickableSurfaceScale.None,
        respondToFocus = !circular,
        // The error text is centered, where the focus scrim doesn't reach, so this card keeps
        // the flat dim inaccessible content uses.
        alwaysDim = true,
        focusedOverlay = if (circular) restingOverlay else {
            {
                val padding = if (aspectRatio == AspectRatio.WIDE) 12.dp else 8.dp
                Text(
                    "Could not access media.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(padding)
                        .align(Alignment.Center)
                )
                if (liveState != null && media.mediaType == MediaEntity.MEDIA_TYPE_VIDEO) {
                    LiveVideoTag(liveState, circular)
                }
            }
        },
        unFocusedOverlay = restingOverlay,
        onClick = { },
        modifier = modifier
            .height(cardHeight)
            .aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)
            .alpha(MaterialTheme.colorScheme.disabledItemAlpha)
            .clip(cardShape)
    )
}

@Composable
private fun ProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(Color(0xFF5A5A5A))
            .drawWithCache {
                onDrawBehind {
                    drawRect(
                        Color(0xFFEBEBEB),
                        size = size.copy(width = size.width * progress)
                    )
                }
            }
    )
}

/** Shown focused or not: it says something about the content, it isn't a focus affordance. */
@Composable
private fun BoxScope.LiveVideoTag(
    liveVideoState: LiveVideoState,
    circular: Boolean = false,
) {
    // A circle has no top-end corner to pin the tag to, so center it horizontally instead.
    // Still top-aligned vertically, same as every other card.
    val alignment = if (circular) Alignment.TopCenter else Alignment.TopEnd
    when {
        liveVideoState.ended -> {
            // Maybe never even displayed in the UI in the first place?
        }

        // Both pills have a fixed height rather than vertical padding: Figma trims the text box
        // to its cap height, which Compose can't, so padding around the full line box would
        // make them taller than the design.
        liveVideoState.streamStarted -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(6.dp)
                    .align(alignment)
                    .height(10.8.dp)
                    .background(Color(0xFFE11D2A), shape = RoundedCornerShape(3.24.dp))
                    .padding(horizontal = 4.32.dp)
            ) {
                Text(
                    "LIVE",
                    style = MaterialTheme.typography.button_24.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    color = Color.White,
                )
            }
        }

        else /* Upcoming */ -> {
            val shape = RoundedCornerShape(3.dp)
            val glow = Color.White.copy(alpha = 0.18f)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(6.dp)
                    .align(alignment)
                    .height(13.dp)
                    .shadow(elevation = 4.dp, shape = shape, ambientColor = glow, spotColor = glow)
                    .border(Dp.Hairline, glow, shape)
                    .background(Color.Black.copy(alpha = 0.7f), shape)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    liveVideoState.startDateTimeString ?: "UPCOMING",
                    style = MaterialTheme.typography.button_24.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    color = Color.White,
                )
            }
        }
    }
}

@Immutable
data class LiveVideoState(
    val ended: Boolean,
    val streamStarted: Boolean,
    val startDateTimeString: String?
) {
    companion object {
        fun from(liveVideo: LiveVideoInfoEntity, context: Context): LiveVideoState {
            return LiveVideoState(
                ended = liveVideo.ended,
                streamStarted = liveVideo.streamStarted,
                startDateTimeString = liveVideo.getEventStartDateTimeString(context)
            )
        }
    }
}

/**
 * Navigates to the appropriate destination based on the media type.
 */
private fun defaultMediaItemClickHandler(navigator: Navigator): MediaClickHandler =
    { media, permissionContext ->
        media.onClickTarget(permissionContext)
            ?.let { navigator(it.asPush()) }
    }

@Preview(heightDp = 150, widthDp = 300)
@Composable
fun NonVideoCardPreview() = EluvioThemePreview {
    val media = MediaEntity().apply {
        id = "id"
        name = "NFT Media Item"
        mediaType = MediaEntity.MEDIA_TYPE_IMAGE
    }
    Row(modifier = Modifier.padding(10.dp)) {
        MediaItemCard(media)
        Spacer(modifier = Modifier.width(10.dp))
        MediaItemCard(media, modifier = Modifier.requestInitialFocus())
    }
}

@Preview(heightDp = 150, widthDp = 300)
@Composable
fun PurchaseOptionsPreview() = EluvioThemePreview {
    val media = MediaEntity().apply {
        id = "id"
        name = "NFT Media Item"
        mediaType = MediaEntity.MEDIA_TYPE_IMAGE
        resolvedPermissions = VolatilePermissionSettings(
            authorized = false,
            behavior = PermissionBehavior.SHOW_PURCHASE.value,
            permissionItemIds = emptyList(),
            alternatePageId = null,
            secondaryMarketPurchaseOption = null
        )
    }
    Row(modifier = Modifier.padding(10.dp)) {
        MediaItemCard(media)
        Spacer(modifier = Modifier.width(10.dp))
        MediaItemCard(media, modifier = Modifier.requestInitialFocus())
    }
}

@Preview(heightDp = 330, widthDp = 270)
@Composable
fun VideoCardPreview() = EluvioThemePreview {
    val media = MediaEntity().apply {
        id = "id"
        name = "NFT Media Item"
        mediaType = MediaEntity.MEDIA_TYPE_VIDEO
        imageAspectRatio = AspectRatio.WIDE
        displaySettings = DisplaySettingsEntity().apply {
            title = name
            subtitle = "The Grand Arena"
            headers = realmListOf("8pm Central", "Stage D", "Lorem Ipsum", "Dolor Sit Amet")
        }
    }
    Column(modifier = Modifier.padding(10.dp)) {
        MediaItemCard(media, playbackProgress = 0.4f)
        Spacer(modifier = Modifier.height(10.dp))
        MediaItemCard(media, playbackProgress = 0.4f, modifier = Modifier.requestInitialFocus())
    }
}

@Preview(heightDp = 330, widthDp = 270)
@Composable
fun LiveVideoCardPreview() = EluvioThemePreview {
    val media = MediaEntity().apply {
        id = "id"
        name = "NFT Media Item"
        displaySettings = DisplaySettingsEntity().apply {
            title = name
            subtitle = "The Grand Arena"
            headers = realmListOf("8pm Central", "Stage D", "Lorem Ipsum", "Dolor Sit Amet")
        }
        mediaType = MediaEntity.MEDIA_TYPE_VIDEO
        imageAspectRatio = AspectRatio.WIDE
        liveVideoInfo = LiveVideoInfoEntity().apply {
            streamStartTime = RealmInstant.MIN
        }
    }
    Column(modifier = Modifier.padding(10.dp)) {
        MediaItemCard(media)
        Spacer(modifier = Modifier.height(10.dp))
        MediaItemCard(media, modifier = Modifier.requestInitialFocus())
    }
}

@Preview(heightDp = 330, widthDp = 270)
@Composable
fun UpcomingLiveVideoCardPreview() = EluvioThemePreview {
    val media = MediaEntity().apply {
        id = "id"
        name = "NFT Media Item"
        displaySettings = DisplaySettingsEntity().apply {
            title = name
            subtitle = "The Grand Arena"
            headers = realmListOf("8pm Central", "Stage D", "Lorem Ipsum", "Dolor Sit Amet")
        }
        mediaType = MediaEntity.MEDIA_TYPE_VIDEO
        imageAspectRatio = AspectRatio.WIDE
        liveVideoInfo = LiveVideoInfoEntity().apply {
            streamStartTime = RealmInstant.MAX
        }
    }
    Column(modifier = Modifier.padding(10.dp)) {
        MediaItemCard(media)
        Spacer(modifier = Modifier.height(10.dp))
        MediaItemCard(media, modifier = Modifier.requestInitialFocus())
    }
}

@Preview(heightDp = 150, widthDp = 270, locale = "fr")
@Composable
fun EndedLiveVideoCardPreview() = EluvioThemePreview {
    MediaItemCard(media = MediaEntity().apply {
        id = "id"
        name = "NFT Media Item"
        mediaType = MediaEntity.MEDIA_TYPE_VIDEO
        imageAspectRatio = AspectRatio.WIDE
        liveVideoInfo = LiveVideoInfoEntity().apply {
            endTime = RealmInstant.MIN
        }
    })
    Text("UNDEFINED DESIGN: TBD", modifier = Modifier.align(Alignment.Center))
}

@Preview(heightDp = 150, widthDp = 270, locale = "fr")
@Composable
fun DisabledCardPreview() = EluvioThemePreview {
    MediaItemCard(media = MediaEntity().apply {
        id = "id"
        name = "NFT Media Item"
        displaySettings = DisplaySettingsEntity().apply {
            title = name
            subtitle = "The Grand Arena"
            headers = realmListOf("8pm Central", "Stage D", "Lorem Ipsum", "Dolor Sit Amet")
        }
        imageAspectRatio = AspectRatio.WIDE
        resolvedPermissions = VolatilePermissionSettings(
            authorized = false,
            behavior = PermissionBehavior.DISABLE.value,
            permissionItemIds = emptyList(),
            alternatePageId = null,
            secondaryMarketPurchaseOption = null
        )
        liveVideoInfo = LiveVideoInfoEntity().apply {
            streamStartTime = RealmInstant.MIN
        }
    })
}
