package app.eluvio.wallet.screens.property

import androidx.navigation3.runtime.NavKey
import app.eluvio.wallet.navigation.NavigationEvent

/**
 * A Property's Home: its detail screen opened with no page, or with its main page.
 * Header link pages always sit directly on top of it (see [NavigationEvent.PopTo]).
 */
data class PropertyHomeAnchor(
    val propertyId: String,
    val mainPageId: String?,
) : NavigationEvent.Anchor {
    override val fallback: NavKey get() = PropertyDetailNavArgs(propertyId)

    override fun matches(key: NavKey): Boolean {
        return key is PropertyDetailNavArgs &&
            key.propertyId == propertyId &&
            (key.pageId == null || key.pageId == mainPageId)
    }
}
