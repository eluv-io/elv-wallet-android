package app.eluvio.wallet.network.dto.v2

import app.eluvio.wallet.network.dto.AssetLinkDto
import app.eluvio.wallet.network.dto.PlayableHashDto
import app.eluvio.wallet.network.dto.v2.permissions.DtoWithPermissions
import app.eluvio.wallet.network.dto.v2.permissions.PermissionStateHolder
import app.eluvio.wallet.network.dto.v2.permissions.PermissionsDto
import app.eluvio.wallet.network.dto.v2.permissions.PermissionsStateDto
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MediaPropertyDto(
    val description: String?,
    @field:Json(name = "header_logo")
    val headerLogo: AssetLinkDto?,
    @field:Json(name = "tv_header_logo")
    val tvHeaderLogo: AssetLinkDto?,
    val id: String,
    val image: AssetLinkDto?,
    val image_hash: String?,
    // Logo drawn on top of the Property's card in a featured Discover row.
    // The server also sends a "main_page_logo_hash" (ThumbHash) alongside this, which we
    // deliberately don't parse: these logos are transparent PNGs, and a blurred ThumbHash
    // placeholder behind one looks like a smudge until the real image lands.
    @field:Json(name = "main_page_logo")
    val mainPageLogo: AssetLinkDto? = null,
    // Portrait art for the Property's card in a featured Discover row.
    @field:Json(name = "featured_image")
    val featuredImage: AssetLinkDto? = null,
    @field:Json(name = "featured_image_hash")
    val featuredImageHash: String? = null,
    @field:Json(name = "image_tv")
    val discoverPageBgImage: AssetLinkDto?,
    @field:Json(name = "image_tv_hash")
    val discoverPageBgImageHash: String? = null,
    // The Discover hero video. No Property sets this yet.
    @field:Json(name = "main_page_background_video_tv")
    val heroVideo: PlayableHashDto? = null,
    val name: String,
    val title: String?,
    @field:Json(name = "main_page")
    val mainPage: MediaPageDto,
    // Title/description for this Property on the Discover ("main") page.
    @field:Json(name = "main_page_title")
    val mainPageTitle: String?,
    @field:Json(name = "main_page_description")
    val mainPageDescription: String?,
    // Set when this Property's main page can't be opened from Discover. Its card is covered
    // by [mainPageInaccessibleMessage] instead.
    @field:Json(name = "main_page_inaccessible")
    val mainPageInaccessible: Boolean? = null,
    @field:Json(name = "main_page_inaccessible_message")
    val mainPageInaccessibleMessage: String? = null,
    // Shown on the player's fullscreen error when this Property's media can't be played.
    @field:Json(name = "media_not_available_message")
    val mediaNotAvailableMessage: String? = null,
    val show_property_selection: Boolean?,
    val property_selection: List<PropertySelectionDto>?,

    // Links to pages/properties/URLs, shown in a menu in the page header. When defined, they
    // replace the subproperty selector.
    @field:Json(name = "header_links")
    val headerLinks: List<HeaderLinkDto>? = null,

    val login: LoginInfoDto?,

    val domain: PropertyDomainDto?,

    val tenant: TenantDto?,

    val card_theme_id: String?,
    val styling: StylingDto?,

    val search: MediaPropertySearchDto?,

    // For single-property custom builds
    val start_screen_background: AssetLinkDto?,
    val start_screen_logo: AssetLinkDto?,

    val countdown_background_desktop: AssetLinkDto?,

    // For each permission used in the property, holds whether or not the user is authorized for it.
    @field:Json(name = "permission_auth_state")
    override val permissionStates: Map<String, PermissionsStateDto>?,

    override val permissions: PermissionsDto?,
) : DtoWithPermissions, PermissionStateHolder

@JsonClass(generateAdapter = true)
data class TenantDto(
    // This is actually the "tenant object id" (iq__...)
    @field:Json(name = "tenant_id")
    val id: String,
    // The real tenant id (iten...)
    val tenant_iten: String?,
)

/**
 * Custom domains this Property is served from. Only the login one matters to us.
 */
@JsonClass(generateAdapter = true)
data class PropertyDomainDto(
    // Full URL the login web app is served from for this Property. When set, it replaces the
    // environment's wallet URL as the base of the device-activation login URL.
    @field:Json(name = "tv_login_custom_domain")
    val tvLoginCustomDomain: String?,
)

@JsonClass(generateAdapter = true)
data class LoginInfoDto(
    val settings: LoginSettingsDto?,
    val styling: LoginStylingDto?,
)

@JsonClass(generateAdapter = true)
data class LoginSettingsDto(
    // The provider the Property authenticates against, including any domain/endpoint qualifier.
    // Clients are meant to compare this blindly, without knowing anything about the providers
    // themselves. Still rolling out server-side, so when it's missing we fall back to deriving it
    // from the fields below - see [toLoginProvider].
    val provider_id: String?,

    val use_auth0: Boolean?,
    val disable_login: Boolean?,
    val auth0_domain: String?,
    val use_openid: Boolean?,
    val openid_endpoint: String?,
)

@JsonClass(generateAdapter = true)
data class LoginStylingDto(

    @field:Json(name = "background_image_tv")
    val backgroundImageTv: AssetLinkDto?,
    @field:Json(name = "background_image_desktop")
    val backgroundImageDesktop: AssetLinkDto?,

    @field:Json(name = "logo_tv")
    val logoTv: AssetLinkDto?,
    val logo: AssetLinkDto?
)

/**
 * Search settings the Property defines. Note that the filters themselves come from the
 * separate "filters" endpoint - only these two presentation fields live here.
 */
@JsonClass(generateAdapter = true)
data class MediaPropertySearchDto(
    /** "box"/"text"/"image" (assume "box" if null). */
    @field:Json(name = "primary_filter_style")
    val primaryFilterStyle: String?,
    /** Points to a theme in [StylingDto.card_themes], applied to the primary filter's cards. */
    @field:Json(name = "primary_filter_card_theme_id")
    val primaryFilterCardThemeId: String?,
)

@JsonClass(generateAdapter = true)
data class HeaderLinkDto(
    val id: String,
    val text: String?,
    /** A 1:1 image, optional. */
    val icon: AssetLinkDto?,
    /**
     * The server also defines "media_link", "sign_in" and other behaviors, which we don't support
     * in the header (and therefore don't parse).
     */
    val behavior: String?,
    /** Defined for "page_link" links. Always a page within the current property. */
    @field:Json(name = "page_id")
    val pageId: String?,
    /** Defined for "property_link" links. A slug, which works anywhere a property id does. */
    val property: String?,
    /** Optionally defined for "property_link" links. A page within [property]. */
    @field:Json(name = "property_page")
    val propertyPage: String?,
    /** Defined for "subproperty_link" links. */
    val subproperty: String?,
    /** Optionally defined for "subproperty_link" links. A page within [subproperty]. */
    @field:Json(name = "subproperty_page")
    val subpropertyPage: String?,
    /** Defined for "link" links. */
    val url: String?,
    /**
     * "always", "authorized", "authenticated", "unauthorized", "unauthenticated" or
     * "unauthenticated_or_unauthorized". See [app.eluvio.wallet.data.permissions.isActionVisible].
     */
    val visibility: String?,
    /** Permission item ids, for the "authorized"/"unauthorized" [visibility] values. */
    val permissions: List<String>?,
    @field:Json(name = "hide_on_tv")
    val hideOnTv: Boolean?,
    // Not parsed on purpose: "text_color" (all links share one color, regardless of config).
)

@JsonClass(generateAdapter = true)
data class PropertySelectionDto(
    val property_id: String,
    val title: String?,
    val icon: AssetLinkDto?,
    val tile: AssetLinkDto?,
)
