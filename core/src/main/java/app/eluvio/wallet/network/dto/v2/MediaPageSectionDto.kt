package app.eluvio.wallet.network.dto.v2

import app.eluvio.wallet.network.dto.AssetLinkDto
import app.eluvio.wallet.network.dto.v2.permissions.DtoWithPermissions
import app.eluvio.wallet.network.dto.v2.permissions.PermissionsDto
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MediaPageSectionDto(
    val content: List<SectionItemDto>?,
    @field:Json(name = "hero_items")
    val heroItems: List<HeroItemDto>?,
    val description: String?,
    val id: String,
    val type: String,
    val display: DisplaySettingsDto?,
    val filters: SectionFiltersDto?,
    @field:Json(name = "secondary_filter")
    val secondaryFilter: String?,
    override val permissions: PermissionsDto?,
    /** "authenticated" (signed-in only), "unauthenticated" (signed-out only), or empty for always. */
    val visibility: String?,

    // Section of type "container" will have this field defined (assuming ?resolve_subsections=true)
    @field:Json(name = "sections_resolved")
    val subSections: List<MediaPageSectionDto>?,
) : DtoWithPermissions

/** A section's filter tabs. Secondary filters and grouping aren't supported yet. */
@JsonClass(generateAdapter = true)
data class SectionFiltersDto(
    /** The attribute to filter by. "__media-type" filters by the media's type instead. */
    @field:Json(name = "primary_filter")
    val primaryFilter: String?,
    /** The tabs, in order. An empty value is the "All" tab. */
    @field:Json(name = "filter_options")
    val filterOptions: List<PrimaryFilterOptionsDto>?,
    /** "box" (the default), "text" or "image". */
    @field:Json(name = "primary_filter_style")
    val primaryFilterStyle: String?,
    /** False means the tabs only show on the section's "View All" page. */
    @field:Json(name = "show_primary_filter_in_page_view")
    val showPrimaryFilterInPageView: Boolean?,
)

@JsonClass(generateAdapter = true)
data class SectionItemDto(
    val id: String,

    val disabled: Boolean?,

    val type: String,
    @field:Json(name = "media_type")
    val mediaType: String?,
    val media: MediaItemV2Dto?,

    @field:Json(name = "use_media_settings")
    val useMediaSettings: Boolean?,

    // Subproperty link data
    @field:Json(name = "subproperty_id")
    val subpropertyId: String?,
    @field:Json(name = "subproperty_page_id")
    val subpropertyPageId: String?,

    // Property link data
    @field:Json(name = "property_id")
    val propertyId: String?,
    @field:Json(name = "property_page_id")
    val propertyPageId: String?,

    // Page link data
    @field:Json(name = "page_id")
    val pageId: String?,

    val display: DisplaySettingsDto?,
    override val permissions: PermissionsDto?,

    // SectionsItems inside a Banner section will have this field defined
    @field:Json(name = "banner_image")
    val bannerImage: AssetLinkDto?,

    // External link data
    val url: String?,

    // Search page link data: the filter values the search page should open with selected.
    @field:Json(name = "primary_filter")
    val primaryFilter: String?,
    @field:Json(name = "secondary_filter")
    val secondaryFilter: String?,
) : DtoWithPermissions

@JsonClass(generateAdapter = true)
data class HeroItemDto(
    val id: String,
    val display: DisplaySettingsDto?,
    /** CTA buttons to display under the hero's text. */
    val actions: List<HeroActionDto>?,
)

@JsonClass(generateAdapter = true)
data class HeroActionDto(
    val id: String,
    /**
     * What happens when the button is clicked. The server also defines "sign_in", "show_purchase"
     * and "video" behaviors, which we don't support (and therefore don't parse) yet.
     */
    val behavior: String?,
    /** Defined for "media_link" actions. */
    @field:Json(name = "media_id")
    val mediaId: String?,
    /** Defined for "page_link" actions. Always a page within the current property. */
    @field:Json(name = "page_id")
    val pageId: String?,
    /** Defined for "property_link" actions. A slug, which works anywhere a property id does. */
    val property: String?,
    /** Optionally defined for "property_link" actions. A page within [property]. */
    @field:Json(name = "property_page")
    val propertyPage: String?,
    /** Defined for "subproperty_link" actions. */
    val subproperty: String?,
    /** Optionally defined for "subproperty_link" actions. A page within [subproperty]. */
    @field:Json(name = "subproperty_page")
    val subpropertyPage: String?,
    /** Defined for "link" actions. */
    val url: String?,

    /** When true, we drop the action entirely and never show a button for it. */
    @field:Json(name = "hide_on_tv")
    val hideOnTv: Boolean?,
    /**
     * "always", "authorized", "authenticated", "unauthorized", "unauthenticated" or
     * "unauthenticated_or_unauthorized". See [app.eluvio.wallet.data.permissions.isActionVisible].
     */
    val visibility: String?,
    /** Permission item ids, for the "authorized"/"unauthorized" [visibility] values. */
    val permissions: List<String>?,

    /**
     * The button's text and styling. Actions also carry legacy "text"/"label"/"colors"/
     * "border_radius" fields, but the server only ever populates them with stale defaults - this
     * is the only definition anything reads. "button_style" is intentionally ignored.
     */
    val button: HeroActionButtonDto?,
)

@JsonClass(generateAdapter = true)
data class HeroActionButtonDto(
    val text: String?,
    @field:Json(name = "background_color")
    val backgroundColor: String?,
    @field:Json(name = "text_color")
    val textColor: String?,
    @field:Json(name = "border_color")
    val borderColor: String?,
    @field:Json(name = "border_radius")
    val borderRadius: Int?,
)
