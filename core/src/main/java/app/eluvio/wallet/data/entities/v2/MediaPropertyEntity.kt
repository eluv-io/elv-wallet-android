package app.eluvio.wallet.data.entities.v2

import app.eluvio.wallet.data.FabricUrl
import app.eluvio.wallet.data.entities.FabricUrlEntity
import app.eluvio.wallet.data.entities.v2.display.CardThemeEntity
import app.eluvio.wallet.data.entities.v2.permissions.EntityWithPermissions
import app.eluvio.wallet.data.entities.v2.permissions.PermissionSettingsEntity
import app.eluvio.wallet.data.entities.v2.permissions.PermissionStatesEntity
import app.eluvio.wallet.data.entities.v2.permissions.VolatilePermissionSettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import io.github.xilinjia.krdb.ext.realmDictionaryOf
import io.github.xilinjia.krdb.ext.realmListOf
import io.github.xilinjia.krdb.types.EmbeddedRealmObject
import io.github.xilinjia.krdb.types.RealmObject
import io.github.xilinjia.krdb.types.TypedRealmObject
import io.github.xilinjia.krdb.types.annotations.Ignore
import io.github.xilinjia.krdb.types.annotations.PrimaryKey
import kotlin.reflect.KClass

class MediaPropertyEntity : RealmObject, EntityWithPermissions {
    @PrimaryKey
    var id: String = ""
    var name: String = ""
    var headerLogoUrl: FabricUrlEntity? = null

    // Poster image used on Discover page
    var image: FabricUrlEntity? = null

    // Logo drawn over the Property's card when it's in a featured Discover row.
    var featuredCardLogo: FabricUrlEntity? = null

    // Poster image used on Discover page when the Property is in a featured row.
    // Not every Property defines one.
    var featuredImage: FabricUrlEntity? = null

    val featuredImageWithFallback: FabricUrl? get() = featuredImage ?: image

    // Background image used on Discover page when the Property is selected
    var bgImageUrl: FabricUrlEntity? = null

    val bgImageWithFallback: FabricUrl?
        get() = bgImageUrl ?: mainPage?.backgroundImageUrl

    // Promo video played behind the Discover page when the Property is selected.
    var heroVideoHash: String? = null

    // Title/description shown for this Property on the Discover page
    var mainPageTitle: String? = null
    var mainPageDescription: String? = null

    // Set when this Property's main page can't be opened from Discover. Its card is covered
    // by [mainPageInaccessibleMessage] instead.
    var mainPageInaccessible: Boolean = false
    var mainPageInaccessibleMessage: String? = null

    // Shown on the player's fullscreen error when this Property's media can't be played.
    var mediaNotAvailableMessage: String? = null

    // Property can also include a list of pages besides the main page.
    // But the TV apps have no use for it currently.
    var mainPage: MediaPageEntity? = null
    var subpropertySelection = realmListOf<SubpropertySelectionEntity>()

    /** Whether the server defined any header links at all, even ones we can't show. */
    var hasHeaderLinks: Boolean = false
    /** The header links we can show on TV, before filtering by sign-in state. */
    var headerLinks = realmListOf<HeaderLinkEntity>()

    var loginInfo: PropertyLoginInfoRealmEntity? = null

    // Base URL the login web app is served from for this Property, when it has a custom domain.
    // Replaces the environment's wallet URL when building the sign-in URL. Usually null.
    var tvLoginCustomDomain: String? = null

    var tenantId: String? = null

    // For single-property custom builds, these can be used to show a custom start screen.
    var startScreenBackground: FabricUrlEntity? = null
    var startScreenLogo: FabricUrlEntity? = null

    // Background for the countdown screen of upcoming live events.
    var countdownBackground: FabricUrlEntity? = null

    // Card themes defined by this Property, keyed by theme ID.
    var cardThemes = realmDictionaryOf<CardThemeEntity?>()

    // The theme used by cards in this Property, unless a Page or Section overrides it.
    var cardThemeId: String? = null

    /** Corners of "box" filter tabs: "rounded" (default), "squared" or "alternating". */
    var filterStyle: String? = null

    @Ignore
    val loginProvider: String
        get() = loginInfo?.loginProvider ?: "ory"

    var permissionStates = realmDictionaryOf<PermissionStatesEntity?>()

    @field:Ignore
    override var resolvedPermissions: VolatilePermissionSettings? = null
    override var rawPermissions: PermissionSettingsEntity? = null
    override val permissionChildren: List<EntityWithPermissions>
        get() = listOfNotNull(mainPage)

    // Unique permissions that don't depend on parent hierarchy and can be resolved directly.
    // When user is not authorized to view the property, we redirect to another page, which is
    // technically still in the same property, but we show it anyway.
    var propertyPermissions: PermissionSettingsEntity? = null

    /** "box"/"text"/"image" (assume "box" if null). Styles the search page's primary filter. */
    var searchPrimaryFilterStyle: String? = null

    /** The theme [cardThemes] entry the search page's primary filter cards render with. */
    var searchPrimaryFilterCardThemeId: String? = null

    // Permissions settings that apply for search results.
    var searchPermissions: PermissionSettingsEntity? = null

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as MediaPropertyEntity

        if (id != other.id) return false
        if (name != other.name) return false
        if (headerLogoUrl != other.headerLogoUrl) return false
        if (image != other.image) return false
        if (featuredImage != other.featuredImage) return false
        if (featuredCardLogo != other.featuredCardLogo) return false
        if (bgImageUrl != other.bgImageUrl) return false
        if (heroVideoHash != other.heroVideoHash) return false
        if (mainPageTitle != other.mainPageTitle) return false
        if (mainPageDescription != other.mainPageDescription) return false
        if (mainPageInaccessible != other.mainPageInaccessible) return false
        if (mainPageInaccessibleMessage != other.mainPageInaccessibleMessage) return false
        if (mediaNotAvailableMessage != other.mediaNotAvailableMessage) return false
        if (mainPage != other.mainPage) return false
        if (subpropertySelection != other.subpropertySelection) return false
        if (hasHeaderLinks != other.hasHeaderLinks) return false
        if (headerLinks != other.headerLinks) return false
        if (loginInfo != other.loginInfo) return false
        if (tvLoginCustomDomain != other.tvLoginCustomDomain) return false
        if (tenantId != other.tenantId) return false
        if (startScreenBackground != other.startScreenBackground) return false
        if (startScreenLogo != other.startScreenLogo) return false
        if (countdownBackground != other.countdownBackground) return false
        if (cardThemes != other.cardThemes) return false
        if (cardThemeId != other.cardThemeId) return false
        if (filterStyle != other.filterStyle) return false
        if (permissionStates != other.permissionStates) return false
        if (resolvedPermissions != other.resolvedPermissions) return false
        if (rawPermissions != other.rawPermissions) return false
        if (propertyPermissions != other.propertyPermissions) return false
        if (searchPrimaryFilterStyle != other.searchPrimaryFilterStyle) return false
        if (searchPrimaryFilterCardThemeId != other.searchPrimaryFilterCardThemeId) return false
        if (searchPermissions != other.searchPermissions) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + (headerLogoUrl?.hashCode() ?: 0)
        result = 31 * result + (image?.hashCode() ?: 0)
        result = 31 * result + (featuredImage?.hashCode() ?: 0)
        result = 31 * result + (featuredCardLogo?.hashCode() ?: 0)
        result = 31 * result + (bgImageUrl?.hashCode() ?: 0)
        result = 31 * result + (heroVideoHash?.hashCode() ?: 0)
        result = 31 * result + (mainPageTitle?.hashCode() ?: 0)
        result = 31 * result + (mainPageDescription?.hashCode() ?: 0)
        result = 31 * result + mainPageInaccessible.hashCode()
        result = 31 * result + (mainPageInaccessibleMessage?.hashCode() ?: 0)
        result = 31 * result + (mediaNotAvailableMessage?.hashCode() ?: 0)
        result = 31 * result + (mainPage?.hashCode() ?: 0)
        result = 31 * result + subpropertySelection.hashCode()
        result = 31 * result + hasHeaderLinks.hashCode()
        result = 31 * result + headerLinks.hashCode()
        result = 31 * result + (loginInfo?.hashCode() ?: 0)
        result = 31 * result + (tvLoginCustomDomain?.hashCode() ?: 0)
        result = 31 * result + (tenantId?.hashCode() ?: 0)
        result = 31 * result + (startScreenBackground?.hashCode() ?: 0)
        result = 31 * result + (startScreenLogo?.hashCode() ?: 0)
        result = 31 * result + (countdownBackground?.hashCode() ?: 0)
        result = 31 * result + cardThemes.hashCode()
        result = 31 * result + (cardThemeId?.hashCode() ?: 0)
        result = 31 * result + (filterStyle?.hashCode() ?: 0)
        result = 31 * result + permissionStates.hashCode()
        result = 31 * result + (resolvedPermissions?.hashCode() ?: 0)
        result = 31 * result + (rawPermissions?.hashCode() ?: 0)
        result = 31 * result + (propertyPermissions?.hashCode() ?: 0)
        result = 31 * result + (searchPrimaryFilterStyle?.hashCode() ?: 0)
        result = 31 * result + (searchPrimaryFilterCardThemeId?.hashCode() ?: 0)
        result = 31 * result + (searchPermissions?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String {
        return "MediaPropertyEntity(id='$id', name='$name', headerLogoUrl=$headerLogoUrl, image=$image, featuredImage=$featuredImage, featuredCardLogo=$featuredCardLogo, bgImageUrl=$bgImageUrl, bgImageWithFallback=$bgImageWithFallback, mainPageTitle=$mainPageTitle, mainPageDescription=$mainPageDescription, mainPageInaccessible=$mainPageInaccessible, mainPageInaccessibleMessage=$mainPageInaccessibleMessage, mediaNotAvailableMessage=$mediaNotAvailableMessage, mainPage=$mainPage, subpropertySelection=$subpropertySelection, hasHeaderLinks=$hasHeaderLinks, headerLinks=$headerLinks, loginInfo=$loginInfo, tvLoginCustomDomain=$tvLoginCustomDomain, tenantId=$tenantId, startScreenBackground=$startScreenBackground, startScreenLogo=$startScreenLogo, countdownBackground=$countdownBackground, cardThemes=$cardThemes, cardThemeId=$cardThemeId, filterStyle=$filterStyle,loginProvider='$loginProvider', permissionStates=$permissionStates, resolvedPermissions=$resolvedPermissions, rawPermissions=$rawPermissions, permissionChildren=$permissionChildren, propertyPermissions=$propertyPermissions, searchPermissions=$searchPermissions, searchPrimaryFilterStyle=$searchPrimaryFilterStyle, searchPrimaryFilterCardThemeId=$searchPrimaryFilterCardThemeId)"
    }

    class SubpropertySelectionEntity : EmbeddedRealmObject {
        var id: String = ""
        var title: String? = null
        var icon: FabricUrlEntity? = null
        var tile: FabricUrlEntity? = null

        override fun toString(): String {
            return "SubpropertySelectionEntity(id='$id', title=$title, icon=$icon, tile=$tile)"
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (javaClass != other?.javaClass) return false

            other as SubpropertySelectionEntity

            if (id != other.id) return false
            if (title != other.title) return false
            if (icon != other.icon) return false
            if (tile != other.tile) return false

            return true
        }

        override fun hashCode(): Int {
            var result = id.hashCode()
            result = 31 * result + (title?.hashCode() ?: 0)
            result = 31 * result + (icon?.hashCode() ?: 0)
            result = 31 * result + (tile?.hashCode() ?: 0)
            return result
        }
    }

    @Module
    @InstallIn(SingletonComponent::class)
    object EntityModule {
        @Provides
        @ElementsIntoSet
        fun provideEntities(): Set<KClass<out TypedRealmObject>> =
            setOf(
                MediaPropertyEntity::class,
                SubpropertySelectionEntity::class
            )
    }
}
