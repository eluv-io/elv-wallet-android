package app.eluvio.wallet.screens.common

import app.eluvio.wallet.data.AspectRatio
import app.eluvio.wallet.data.entities.v2.display.DisplaySettings
import app.eluvio.wallet.data.entities.v2.display.thumbnailUrlAndRatio

/*
 * The aspect ratios cards are drawn at. Cards are drawn at a given height, so these also decide
 * their widths. The cards use these, and so does anything that needs to know a card's width
 * without drawing it (like the View All grid's row packing).
 */

/** [MediaItemCard]: the thumbnail's aspect ratio, or square when there's no thumbnail. */
fun DisplaySettings.mediaCardAspectRatio(isVideo: Boolean): Float =
    thumbnailUrlAndRatio(isVideo)?.second ?: AspectRatio.SQUARE

/** Page link, external link, item purchase and search page link cards: wide when unset. */
fun DisplaySettings?.linkCardAspectRatio(): Float =
    this?.thumbnailUrlAndRatio?.second ?: AspectRatio.WIDE

/** Offer cards are always square. */
const val OFFER_CARD_ASPECT_RATIO = AspectRatio.SQUARE
