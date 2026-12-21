package app.eluvio.wallet.data.entities.v2

import app.eluvio.wallet.data.entities.FabricUrlEntity
import app.eluvio.wallet.data.permissions.isActionVisible
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.xilinjia.krdb.ext.realmListOf
import io.github.xilinjia.krdb.types.EmbeddedRealmObject
import io.github.xilinjia.krdb.types.TypedRealmObject
import kotlin.reflect.KClass

/**
 * A link from a Property's "header_links", shown in the Property page's header menu.
 * Links hidden from TV, or with no text or target, aren't stored at all.
 */
class HeaderLinkEntity : EmbeddedRealmObject {
    var id: String = ""
    var text: String = ""
    var icon: FabricUrlEntity? = null

    /** Always one of [supportedBehaviors]. */
    var behavior: String? = null
    /** For page links, a page in this property. For property/subproperty links, a page in [propertyId]. */
    var pageId: String? = null
    /** Defined for property/subproperty links. For property links this is a slug. */
    var propertyId: String? = null
    var url: String? = null

    /** Who sees this link, together with [permissions]. See [isActionVisible]. Null for "always". */
    var visibility: String? = null
    /** Permission item ids, for the "authorized"/"unauthorized" [visibility] values. */
    var permissions = realmListOf<String>()

    override fun toString(): String {
        return "HeaderLinkEntity(id='$id', text='$text', icon=$icon, behavior=$behavior, pageId=$pageId, propertyId=$propertyId, url=$url, visibility=$visibility, permissions=$permissions)"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as HeaderLinkEntity

        if (id != other.id) return false
        if (text != other.text) return false
        if (icon != other.icon) return false
        if (behavior != other.behavior) return false
        if (pageId != other.pageId) return false
        if (propertyId != other.propertyId) return false
        if (url != other.url) return false
        if (visibility != other.visibility) return false
        if (permissions != other.permissions) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + (icon?.hashCode() ?: 0)
        result = 31 * result + (behavior?.hashCode() ?: 0)
        result = 31 * result + (pageId?.hashCode() ?: 0)
        result = 31 * result + (propertyId?.hashCode() ?: 0)
        result = 31 * result + (url?.hashCode() ?: 0)
        result = 31 * result + (visibility?.hashCode() ?: 0)
        result = 31 * result + permissions.hashCode()
        return result
    }

    companion object {
        const val BEHAVIOR_PAGE_LINK = "page_link"
        const val BEHAVIOR_EXTERNAL_LINK = "link"
        const val BEHAVIOR_PROPERTY_LINK = "property_link"
        const val BEHAVIOR_SUBPROPERTY_LINK = "subproperty_link"

        /**
         * "media_link" isn't here on purpose: it needs the media fetched before it can be opened,
         * and no property uses it in the header yet.
         */
        val supportedBehaviors = setOf(
            BEHAVIOR_PAGE_LINK,
            BEHAVIOR_EXTERNAL_LINK,
            BEHAVIOR_PROPERTY_LINK,
            BEHAVIOR_SUBPROPERTY_LINK,
        )
    }

    @Module
    @InstallIn(SingletonComponent::class)
    object EntityModule {
        @Provides
        @IntoSet
        fun provideEntity(): KClass<out TypedRealmObject> = HeaderLinkEntity::class
    }
}
