package app.eluvio.wallet.screens.property.mediagrid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.SavedStateHandle
import app.eluvio.wallet.app.BaseViewModel
import app.eluvio.wallet.app.Events
import app.eluvio.wallet.data.FabricUrl
import app.eluvio.wallet.data.GridContentOverride
import app.eluvio.wallet.data.entities.MediaEntity
import app.eluvio.wallet.data.entities.v2.CardSize
import app.eluvio.wallet.data.entities.v2.DisplayFormat
import app.eluvio.wallet.data.entities.v2.MediaPageSectionEntity
import app.eluvio.wallet.data.entities.v2.MediaPropertyEntity
import app.eluvio.wallet.data.entities.v2.TextJustification
import app.eluvio.wallet.data.entities.v2.display.SimpleDisplaySettings
import app.eluvio.wallet.data.entities.v2.permissions.PermissionSettings
import app.eluvio.wallet.data.entities.v2.permissions.PermissionStatesEntity
import app.eluvio.wallet.data.permissions.PermissionContext
import app.eluvio.wallet.data.permissions.PermissionContextResolver
import app.eluvio.wallet.data.permissions.PermissionResolver
import app.eluvio.wallet.data.stores.ContentStore
import app.eluvio.wallet.data.stores.PlaybackStore
import app.eluvio.wallet.navigation.NavigationEvent
import app.eluvio.wallet.navigation.asReplace
import app.eluvio.wallet.navigation.onClickTarget
import app.eluvio.wallet.screens.property.DynamicPageLayoutState
import app.eluvio.wallet.screens.property.toCarouselItems
import app.eluvio.wallet.screens.property.toSectionFilter
import app.eluvio.wallet.util.compose.cardTitleAlign
import app.eluvio.wallet.util.logging.Log
import app.eluvio.wallet.util.rx.mapNotNull
import com.stavfx.nav3hiltvm.annotations.HiltNavArgViewModel
import com.stavfx.nav3hiltvm.annotations.NavArg
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.kotlin.addTo
import io.reactivex.rxjava3.kotlin.subscribeBy

@HiltNavArgViewModel
open class MediaGridViewModel(
    @NavArg private val navArgs: MediaGridNavArgs,
    private val permissionContextResolver: PermissionContextResolver,
    private val contentStore: ContentStore,
    private val playbackStore: PlaybackStore,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<MediaGridViewModel.State>(State(), savedStateHandle) {

    @Immutable
    data class State(
        val loading: Boolean = true,
        val title: String? = null,
        /** The section's title icon, shown before the title. */
        val titleIconUrl: FabricUrl? = null,
        val items: List<DynamicPageLayoutState.CarouselItem> = emptyList(),
        val bgColor: String? = null,
        val bgImageUrl: FabricUrl? = null,
        /** How item cards align their title, or null when the section shows no titles. */
        val titleAlign: TextAlign? = TextAlign.Start,
        /** The section's filter tabs, when showing a section that has them. */
        val filter: DynamicPageLayoutState.Section.SectionFilter? = null,
        /** The section's card size, or null when showing a media list, which has none. */
        val cardSize: CardSize? = null,
        /** The section's aspect ratio, when it sets one for all its cards. */
        val forcedAspectRatio: Float? = null,
        /** How the section aligns its cards. */
        val justification: TextJustification = TextJustification.LEFT,
    )
    private val permissionContext = navArgs.permissionContext

    override fun onResume() {
        super.onResume()

        // When coming from Search, permissionContext.(sectionId/sectionItemId) will be set to some
        // arbitrary value from the API, that doesn't actually mean anything and won't be found in
        // the database. This should be fine, as pageId should be null in that case, which will
        // make [permissionContextResolver] skip the section resolution.
        permissionContextResolver
            .resolve(permissionContext)
            .switchMap { resolved ->
                if (navArgs.gridContentOverride != null) {
                    observeMediaItems(navArgs.gridContentOverride, resolved)
                } else if (permissionContext.mediaItemId != null) {
                    observeMediaItems(resolved)
                } else if (permissionContext.sectionId != null) {
                    getSectionItems(resolved.section, resolved.property)
                } else {
                    Flowable.error(IllegalStateException("Media grid launched without mediaItemId or sectionId."))
                }
            }
            .subscribeBy(
                onNext = { state ->
                    updateState { state }
                },
                onError = {
                    // Required fields are missing
                    Log.e("Error loading items", it)
                    fireEvent(Events.ToastMessage("Error loading items."))
                    navigateTo(NavigationEvent.GoBack)
                }
            )
            .addTo(disposables)
    }

    private fun getSectionItems(
        section: MediaPageSectionEntity?,
        property: MediaPropertyEntity,
    ): Flowable<State> {
        if (section == null) {
            return Flowable.error(RuntimeException("Section not found"))
        }
        val items = section.items.toCarouselItems(
            permissionContext,
            SimpleDisplaySettings(displayFormat = DisplayFormat.GRID),
            playbackStore
        )
        val display = section.displaySettings
        return Flowable.just(
            State(
                loading = false,
                title = display?.title,
                titleIconUrl = display?.titleIconUrl,
                items = items,
                bgColor = display?.inlineBackgroundColor,
                bgImageUrl = display?.inlineBackgroundImageUrl,
                titleAlign = display.cardTitleAlign,
                filter = section.toSectionFilter(property),
                cardSize = display?.cardSize,
                forcedAspectRatio = display?.forcedAspectRatio,
                justification = display?.justification ?: TextJustification.LEFT,
            )
        )
    }

    /**
     * Observe media items specified explicitly by [contentOverride].
     * The context is used only for permission resolution.
     */
    private fun observeMediaItems(
        contentOverride: GridContentOverride,
        resolved: PermissionContext.Resolved
    ): Flowable<State> {
        return observeMediaItems(
            contentOverride.mediaItemsOverride,
            resolved.property.searchPermissions,
            resolved.property.permissionStates,
            mediaListId = null,
        ).map { State(loading = false, title = contentOverride.title, items = it) }
    }

    /**
     * Assumes that [PermissionContext.Resolved.mediaItem] is set and is a container type.
     * Displays all media items in the container.
     */
    private fun observeMediaItems(resolved: PermissionContext.Resolved): Flowable<State> {
        val mediaContainer = resolved.mediaItem
        if (mediaContainer == null) {
            return Flowable.error(RuntimeException("Media container not found"))
        } else if (mediaContainer.mediaItemsIds.isEmpty()) {
            return Flowable.error(RuntimeException("Media container is empty"))
        } else if (
            mediaContainer.mediaType == MediaEntity.MEDIA_TYPE_COLLECTION &&
            mediaContainer.mediaItemsIds.size == 1
        ) {
            return observeSingleListCollection(mediaContainer, resolved)
        }

        return observeMediaItems(
            mediaContainer.mediaItemsIds,
            mediaContainer.resolvedPermissions,
            resolved.property.permissionStates,
            mediaListId = mediaContainer.id,
        ).map { State(loading = false, title = mediaContainer.name, items = it) }
    }

    /**
     * A collection with a single list acts as if that list was clicked instead. Resolve the list's
     * permissions under the collection's (like we do for any container's items), then replace this
     * screen with wherever clicking the list leads.
     */
    private fun observeSingleListCollection(
        collection: MediaEntity,
        resolved: PermissionContext.Resolved,
    ): Flowable<State> {
        val permissionStates = resolved.property.permissionStates
        return contentStore.observeMediaItems(
            permissionContext.propertyId,
            collection.mediaItemsIds,
            forceRefresh = false
        )
            .mapNotNull { it.firstOrNull() }
            // Only decide where to go once, or we might navigate more than once.
            .take(1)
            .switchMap { list ->
                PermissionResolver.resolvePermissions(list, collection.resolvedPermissions, permissionStates)
                // The same context the list would get as an item in this collection's grid.
                val listContext = permissionContext.copy(mediaItemId = list.id, mediaListId = collection.id)
                navigateTo(list.onClickTarget(listContext)?.asReplace() ?: NavigationEvent.GoBack)
                Flowable.empty()
            }
    }

    /**
     * Observes media items specified by [mediaItemIds], resolves their permissions and converts them to [DynamicPageLayoutState.CarouselItem.Media].
     */
    private fun observeMediaItems(
        mediaItemIds: List<String>,
        parentPermissions: PermissionSettings?,
        permissionStates: Map<String, PermissionStatesEntity?>,
        mediaListId: String?,
    ): Flowable<List<DynamicPageLayoutState.CarouselItem.Media>> {
        return contentStore.observeMediaItems(
            permissionContext.propertyId,
            mediaItemIds,
            forceRefresh = false
        )
            .doOnNext { mediaItems ->
                // Resolve permissions
                PermissionResolver.resolvePermissions(
                    mediaItems,
                    parentPermissions,
                    permissionStates
                )
            }
            .map { mediaItems ->
                mediaItems
                    .filterNot { it.isHidden }
                    .map { mediaEntity ->
                        DynamicPageLayoutState.CarouselItem.Media(
                            permissionContext = permissionContext.copy(
                                mediaItemId = mediaEntity.id,
                                mediaListId = mediaListId,
                            ),
                            forceDisabled = false,
                            entity = mediaEntity,
                            // Note: if a playback position is saved for LIVE, it'll also show.
                            playbackProgress = playbackStore.getPlaybackProgress(mediaEntity.id)
                        )
                    }
            }
    }
}
