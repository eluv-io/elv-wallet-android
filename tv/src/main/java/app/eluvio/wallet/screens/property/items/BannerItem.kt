package app.eluvio.wallet.screens.property.items

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import app.eluvio.wallet.screens.property.DynamicPageLayoutState
import app.eluvio.wallet.theme.borders
import app.eluvio.wallet.theme.focusedBorder
import app.eluvio.wallet.util.compose.thenIf
import coil3.compose.AsyncImage

@Composable
fun BannerItem(
    item: DynamicPageLayoutState.CarouselItem.BannerWrapper,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val minWidth: Dp = if (item.fullBleed) {
        LocalConfiguration.current.screenWidthDp.dp
    } else {
        0.dp
    }

    Surface(
        onClick = onClick,
        border = MaterialTheme.borders.focusedBorder,
        scale = ClickableSurfaceScale.None,
        shape = ClickableSurfaceDefaults.shape(RectangleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color.Transparent
        ),
        modifier = modifier
            // Make full-bleed banners unfocusable. This could potentially cause issues if the
            // banner is too tall and in the middle of the page, but we don't currently have such a
            // use case, so this is fine for now.
            .focusProperties { canFocus = !item.fullBleed }
            .requiredWidthIn(min = minWidth)
    ) {
        // The API doesn't tell us the image's size, so the banner has no height until the image
        // loads. Remember its aspect ratio (saveable, so lazy lists keep it when the banner
        // scrolls away), so that the banner keeps its height when it's composed again. Otherwise
        // its height jumps while the image reloads, shifting everything below it.
        var aspectRatio by rememberSaveable(item.bannerImageUrl.url) { mutableFloatStateOf(0f) }
        AsyncImage(
            model = item.bannerImageUrl,
            contentScale = ContentScale.Crop,
            contentDescription = "Banner",
            onSuccess = { success ->
                val size = success.painter.intrinsicSize
                if (size.width > 0 && size.height > 0) aspectRatio = size.width / size.height
            },
            modifier = modifier
                .fillMaxWidth()
                .thenIf(aspectRatio > 0) { aspectRatio(aspectRatio) }
        )
    }
    // TODO: add title/subtitle
}
