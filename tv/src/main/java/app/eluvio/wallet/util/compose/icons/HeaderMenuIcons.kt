package app.eluvio.wallet.util.compose.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Icons for the Property page's header links menu, from the tvOS app's assets.
// Drawn in white, to be tinted.

private fun strokedIcon(
    name: String,
    width: Float,
    height: Float,
    strokeWidth: Float,
    vararg paths: String,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = width.dp,
    defaultHeight = height.dp,
    viewportWidth = width,
    viewportHeight = height,
).apply {
    paths.forEach { pathData ->
        addPath(
            pathData = addPathNodes(pathData),
            stroke = SolidColor(Color.White),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
}.build()

/** A house outline. */
val EluvioIcons.Home: ImageVector get() = home

private val home by lazy {
    strokedIcon(
        name = "Home",
        width = 38.5f,
        height = 42.5f,
        strokeWidth = 2.5f,
        "M1.25 15.25L19.25 1.25L37.25 15.25V37.25C37.25 38.3109 36.8286 39.3283 36.0784 40.0784C35.3283 40.8286 34.3109 41.25 33.25 41.25H5.25C4.18913 41.25 3.17172 40.8286 2.42157 40.0784C1.67143 39.3283 1.25 38.3109 1.25 37.25V15.25Z",
        "M13.25 41.25V21.25H25.25V41.25",
    )
}

/** A downward chevron. */
val EluvioIcons.ChevronDown: ImageVector get() = chevronDown

private val chevronDown by lazy {
    // The tvOS asset points left and is rotated -90°; this is the same path, rotated.
    strokedIcon(
        name = "ChevronDown",
        width = 27.2499f,
        height = 14.7499f,
        strokeWidth = 2.24992f,
        "M1.12496 1.125L13.625 13.625L26.125 1.125",
    )
}

val EluvioIcons.Checkmark: ImageVector get() = checkmark

private val checkmark by lazy {
    ImageVector.Builder(
        name = "Checkmark",
        defaultWidth = 23.dp,
        defaultHeight = 18.dp,
        viewportWidth = 23f,
        viewportHeight = 18f,
    ).apply {
        addPath(
            pathData = addPathNodes(
                "M7.10017 14.5466L2.33654 9.5794C2.07986 9.31175 1.73172 9.16138 1.36871 9.16138C1.00571 9.16138 0.65757 9.31175 0.400887 9.5794C0.144203 9.84705 0 10.2101 0 10.5886C0 10.776 0.0354031 10.9616 0.104187 11.1347C0.172972 11.3079 0.27379 11.4652 0.400887 11.5978L6.1392 17.5813C6.6746 18.1396 7.53946 18.1396 8.07486 17.5813L22.5991 2.43638C22.8558 2.16873 23 1.80572 23 1.4272C23 1.04868 22.8558 0.68567 22.5991 0.418018C22.3424 0.150366 21.9943 0 21.6313 0C21.2683 0 20.9201 0.150366 20.6635 0.418018L7.10017 14.5466Z"
            ),
            fill = SolidColor(Color.White),
        )
    }.build()
}
