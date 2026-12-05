package app.eluvio.wallet.data.entities.v2.display

import androidx.compose.runtime.Immutable
import app.eluvio.wallet.data.AspectRatio
import app.eluvio.wallet.data.FabricUrl
import app.eluvio.wallet.data.entities.v2.CardSize
import app.eluvio.wallet.data.entities.v2.DisplayFormat
import app.eluvio.wallet.data.entities.v2.TextJustification

// Realm classes are mutable by nature, but we make sure to only use them immutably, so adding this
// annotation helps Compose treat them as immutable and avoid unnecessary recompositions.
@Immutable
interface DisplaySettings {
    val title: String?
    val subtitle: String?
    val headers: List<String>
    val description: String?
    /** HTML. Takes the place of [description] where set. */
    val descriptionRichText: String?

    val forcedAspectRatio: Float?
    val thumbnailLandscapeUrl: FabricUrl?
    val thumbnailPortraitUrl: FabricUrl?
    val thumbnailSquareUrl: FabricUrl?

    val displayLimit: Int?
    val displayLimitType: String?
    val displayFormat: DisplayFormat

    /** Applies to all cards in a section. */
    val cardSize: CardSize

    // For Sections: Shows to the left of first item
    val logoUrl: FabricUrl?
    val logoText: String?

    // For Sections: Shows next to the title
    val titleIconUrl: FabricUrl?

    // Hex color
    val inlineBackgroundColor: String?
    val inlineBackgroundImageUrl: FabricUrl?

    val heroBackgroundImageUrl: FabricUrl?
    val heroBackgroundVideoHash: String?

    val hiddenOnTv: Boolean?

    /** Applies to "banner" items that should be displayed edge-to-edge on the screen. */
    val fullBleed: Boolean?

    /** Points to a theme defined by the Property. Only Sections define this. */
    val cardThemeId: String?

    /**
     * Whether the section's item cards show their title. The server also picks which other texts
     * to show, but cards only ever show a title, so it all collapses to this.
     * Null when unset, which means "show". Only Sections define this.
     */
    val showItemTitles: Boolean?

    /** How the section's item cards align their text. Only Sections define this. */
    val textJustification: TextJustification

    /** How the section itself aligns. Only Sections define this. */
    val justification: TextJustification
}

/**
 * Returns the best thumbnail path and aspect ratio, based on the forced aspect ratio.
 */
val DisplaySettings.thumbnailUrlAndRatio: Pair<String, Float>?
    get() = thumbnailUrlAndRatio(isVideo = false)

/**
 * Returns the best thumbnail path and aspect ratio, based on the forced aspect ratio. Without one,
 * like web (MediaItemImageUrl in elv-media-wallet), a video's card prefers its landscape thumbnail
 * and anything else's its square one.
 */
fun DisplaySettings.thumbnailUrlAndRatio(isVideo: Boolean): Pair<String, Float>? {
    val square = thumbnailSquareUrl?.url?.let { it to AspectRatio.SQUARE }
    val landscape = thumbnailLandscapeUrl?.url?.let { it to AspectRatio.WIDE }
    // First available, if no forced aspect ratio
    val default = (if (isVideo) landscape ?: square else square ?: landscape)
        ?: thumbnailPortraitUrl?.url?.let { it to AspectRatio.POSTER }
    return forcedAspectRatio?.let { ratio ->
        // If aspect ratio is defined, prefer the corresponding thumbnail, but force aspect
        // ratio regardless of whether a matching thumbnail exists or not.
        val matchingUrl = when (ratio) {
            AspectRatio.SQUARE -> thumbnailSquareUrl?.url
            AspectRatio.POSTER -> thumbnailPortraitUrl?.url
            AspectRatio.WIDE -> thumbnailLandscapeUrl?.url
            else -> null
        }
        (matchingUrl ?: default?.first)?.let { it to ratio }
    } ?: default
}

// Basic implementation of DisplaySettings, to be used for on-the-fly, un-persisted settings.
data class SimpleDisplaySettings(
    override val title: String? = null,
    override val subtitle: String? = null,
    override val headers: List<String> = emptyList(),
    override val description: String? = null,
    override val descriptionRichText: String? = null,
    override val forcedAspectRatio: Float? = null,
    override val thumbnailLandscapeUrl: FabricUrl? = null,
    override val thumbnailPortraitUrl: FabricUrl? = null,
    override val thumbnailSquareUrl: FabricUrl? = null,
    override val displayLimit: Int? = null,
    override val displayLimitType: String? = null,
    override val displayFormat: DisplayFormat = DisplayFormat.UNKNOWN,
    override val cardSize: CardSize = CardSize.MEDIUM,
    override val logoUrl: FabricUrl? = null,
    override val logoText: String? = null,
    override val titleIconUrl: FabricUrl? = null,
    override val inlineBackgroundColor: String? = null,
    override val inlineBackgroundImageUrl: FabricUrl? = null,
    override val heroBackgroundImageUrl: FabricUrl? = null,
    override val heroBackgroundVideoHash: String? = null,
    override val hiddenOnTv: Boolean? = null,
    override val fullBleed: Boolean? = null,
    override val cardThemeId: String? = null,
    override val showItemTitles: Boolean? = null,
    override val textJustification: TextJustification = TextJustification.LEFT,
    override val justification: TextJustification = TextJustification.LEFT,
) : DisplaySettings {
    companion object {
        fun from(other: DisplaySettings?, forcedAspectRatio: Float? = null): SimpleDisplaySettings {
            return SimpleDisplaySettings(
                title = other?.title,
                subtitle = other?.subtitle,
                headers = other?.headers ?: emptyList(),
                description = other?.description,
                descriptionRichText = other?.descriptionRichText,
                forcedAspectRatio = forcedAspectRatio ?: other?.forcedAspectRatio,
                thumbnailLandscapeUrl = other?.thumbnailLandscapeUrl,
                thumbnailPortraitUrl = other?.thumbnailPortraitUrl,
                thumbnailSquareUrl = other?.thumbnailSquareUrl,
                displayLimit = other?.displayLimit,
                displayLimitType = other?.displayLimitType,
                displayFormat = other?.displayFormat ?: DisplayFormat.UNKNOWN,
                cardSize = other?.cardSize ?: CardSize.MEDIUM,
                logoUrl = other?.logoUrl,
                logoText = other?.logoText,
                titleIconUrl = other?.titleIconUrl,
                inlineBackgroundColor = other?.inlineBackgroundColor,
                inlineBackgroundImageUrl = other?.inlineBackgroundImageUrl,
                heroBackgroundImageUrl = other?.heroBackgroundImageUrl,
                heroBackgroundVideoHash = other?.heroBackgroundVideoHash,
                hiddenOnTv = other?.hiddenOnTv,
                fullBleed = other?.fullBleed,
                cardThemeId = other?.cardThemeId,
                showItemTitles = other?.showItemTitles,
                textJustification = other?.textJustification ?: TextJustification.LEFT,
                justification = other?.justification ?: TextJustification.LEFT,
            )
        }
    }
}

fun DisplaySettings.withOverrides(overrides: DisplaySettings?): DisplaySettings {
    val default = this
    overrides ?: return default

    return SimpleDisplaySettings(
        title = overrides.title?.ifEmpty { null } ?: default.title,
        subtitle = overrides.subtitle?.ifEmpty { null } ?: default.subtitle,
        headers = overrides.headers.ifEmpty { default.headers },
        description = overrides.description?.ifEmpty { null } ?: default.description,
        descriptionRichText = overrides.descriptionRichText?.ifEmpty { null }
            ?: default.descriptionRichText,
        forcedAspectRatio = overrides.forcedAspectRatio ?: default.forcedAspectRatio,
        thumbnailLandscapeUrl = overrides.thumbnailLandscapeUrl ?: default.thumbnailLandscapeUrl,
        thumbnailPortraitUrl = overrides.thumbnailPortraitUrl ?: default.thumbnailPortraitUrl,
        thumbnailSquareUrl = overrides.thumbnailSquareUrl ?: default.thumbnailSquareUrl,
        displayLimit = overrides.displayLimit ?: default.displayLimit,
        displayLimitType = overrides.displayLimitType?.ifEmpty { null } ?: default.displayLimitType,
        displayFormat = overrides.displayFormat.takeIf { it != DisplayFormat.UNKNOWN }
            ?: default.displayFormat,
        cardSize = overrides.cardSize.takeIf { it != CardSize.MEDIUM } ?: default.cardSize,
        logoUrl = overrides.logoUrl ?: default.logoUrl,
        logoText = overrides.logoText?.ifEmpty { null } ?: default.logoText,
        titleIconUrl = overrides.titleIconUrl ?: default.titleIconUrl,
        inlineBackgroundColor = overrides.inlineBackgroundColor?.ifEmpty { null }
            ?: default.inlineBackgroundColor,
        inlineBackgroundImageUrl = overrides.inlineBackgroundImageUrl
            ?: default.inlineBackgroundImageUrl,
        heroBackgroundImageUrl = overrides.heroBackgroundImageUrl ?: default.heroBackgroundImageUrl,
        heroBackgroundVideoHash = overrides.heroBackgroundVideoHash ?: default.heroBackgroundVideoHash,
        hiddenOnTv = overrides.hiddenOnTv ?: default.hiddenOnTv,
        fullBleed = overrides.fullBleed ?: default.fullBleed,
        cardThemeId = overrides.cardThemeId?.ifEmpty { null } ?: default.cardThemeId,
        showItemTitles = overrides.showItemTitles ?: default.showItemTitles,
        textJustification = overrides.textJustification.takeIf { it != TextJustification.LEFT }
            ?: default.textJustification,
        justification = overrides.justification.takeIf { it != TextJustification.LEFT }
            ?: default.justification,
    )
}
