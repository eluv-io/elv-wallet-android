package app.eluvio.wallet.network.dto.v2

import app.eluvio.wallet.network.dto.AssetLinkDto
import app.eluvio.wallet.network.dto.PlayableHashDto

@Suppress("PropertyName")
interface DisplaySettingsDto {
    val title: String?
    val subtitle: String?
    val headers: List<String>?
    val description: String?
    /** HTML. Takes the place of [description] where set. */
    val description_rich_text: String?
    val aspect_ratio: String?
    val thumbnail_image_landscape: AssetLinkDto?
    val thumbnail_image_portrait: AssetLinkDto?
    val thumbnail_image_square: AssetLinkDto?

    val display_limit: Int?
    val display_limit_type: String?
    val display_format: String?

    /**
     * "extra_small"/"small"/"large"/"extra_large", or empty for the default size.
     * Applies to all cards in a section.
     */
    val card_size: String?

    val logo: AssetLinkDto?
    val logo_text: String?

    /** Shows next to the section's title. Only Sections define this. */
    val title_icon: AssetLinkDto?
    val inline_background_color: String?
    val inline_background_image: AssetLinkDto?

    val background_image: AssetLinkDto?
    val background_video: PlayableHashDto?

    val hide_on_tv: Boolean?

    /** Applies to "banner" items that should be displayed edge-to-edge on the screen. */
    val full_bleed: Boolean?

    /** Points to a theme defined in [StylingDto.card_themes]. Only Sections define this. */
    val card_theme_id: String?

    /**
     * Which text fields to show under the section's item cards: "all"/"titles"/"title"/"none".
     * Only Sections define this.
     */
    val content_display_text: String?

    /**
     * How the section's item cards align their text: "left"/"center"/"right".
     * Note that the server also defines a "justification" field, which aligns the section itself,
     * rather than the text inside it. Only Sections define this.
     */
    val text_justification: String?

    /** How the section itself aligns: "left"/"center"/"right". Only Sections define this. */
    val justification: String?
}
