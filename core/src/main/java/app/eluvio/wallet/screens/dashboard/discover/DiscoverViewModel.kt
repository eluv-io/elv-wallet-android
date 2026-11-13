package app.eluvio.wallet.screens.dashboard.discover

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import app.eluvio.wallet.core.BuildConfig
import app.eluvio.wallet.app.BaseViewModel
import app.eluvio.wallet.app.Events
import app.eluvio.wallet.data.FabricUrl
import app.eluvio.wallet.data.VideoOptionsFetcher
import app.eluvio.wallet.data.entities.v2.MediaPropertyEntity
import app.eluvio.wallet.data.stores.DebugSettings
import app.eluvio.wallet.data.stores.DiscoverRowsStore
import app.eluvio.wallet.data.stores.MediaPropertyStore
import app.eluvio.wallet.data.stores.TokenStore
import app.eluvio.wallet.navigation.asNewRoot
import app.eluvio.wallet.navigation.asPush
import app.eluvio.wallet.util.logging.Log
import app.eluvio.wallet.util.rx.Optional
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.kotlin.addTo
import io.reactivex.rxjava3.kotlin.combineLatest
import io.reactivex.rxjava3.kotlin.subscribeBy
import io.reactivex.rxjava3.processors.BehaviorProcessor
import io.reactivex.rxjava3.processors.PublishProcessor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import app.eluvio.wallet.screens.property.ImmutableMediaSource
import app.eluvio.wallet.screens.property.PropertyDetailNavArgs
import app.eluvio.wallet.screens.signin.SignInNavArgs

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val propertyStore: MediaPropertyStore,
    private val discoverRowsStore: DiscoverRowsStore,
    private val videoOptionsFetcher: VideoOptionsFetcher,
    private val tokenStore: TokenStore,
    private val debugSettings: DebugSettings,
    savedStateHandle: SavedStateHandle
) : BaseViewModel<DiscoverViewModel.State>(
    State(isLoggedIn = tokenStore.isLoggedIn),
    savedStateHandle
) {

    @Immutable
    data class State(
        val loading: Boolean = true,
        val isLoggedIn: Boolean,
        val rows: List<Row> = emptyList(),
        val showRetryButton: Boolean = false,

        /**
         * Promo video of the currently focused Property, once it's been resolved to something
         * playable. Null while it's being fetched, or when the Property has no video.
         */
        val heroVideo: ImmutableMediaSource? = null,

        // For custom, Property-specific builds only.
        val singlePropertyMode: Boolean = BuildConfig.DEFAULT_PROPERTY_ID != null,
    ) {
        /**
         * Flat list of unique properties, for UIs that don't render categorized rows
         * (single-property mode).
         */
        val properties: List<Property>
            get() = rows.flatMap { it.properties }.distinctBy { it.id }

        @Immutable
        data class Row(
            val title: String,
            /** Featured rows are rendered as a hero pager instead of a plain titled row. */
            val featured: Boolean,
            val properties: List<Property>,
        )

        @Immutable
        data class Property(
            val id: String,
            val name: String,
            val loginProvider: String,
            val skipLogin: Boolean,

            // For displaying Property-specific branding in the Discover screen.
            val cardImage: FabricUrl?,
            /** Card art for featured rows. Falls back to [cardImage]. */
            val featuredCardImage: FabricUrl?,
            /** Logo drawn over the card in a featured row. */
            val featuredCardLogo: FabricUrl?,
            val focusBackgroundUrl: FabricUrl?,
            val logo: FabricUrl?,
            val mainPageTitle: String?,
            val mainPageDescription: String?,

            /**
             * Set when this Property's main page can't be opened from Discover. Its card is
             * covered by [mainPageInaccessibleMessage] instead, and pressing it does nothing.
             */
            val mainPageInaccessible: Boolean,
            val mainPageInaccessibleMessage: String?,

            /** Hash of the promo video to play behind the page when this Property is focused. */
            val heroVideoHash: String?,

            // For custom, Property-specific builds only.
            val startScreenLogo: FabricUrl?,
            val startScreenBackground: FabricUrl?,
        )
    }

    private val retryTrigger = PublishProcessor.create<Unit>()

    /** Replays the last focused Property, so the hero video survives leaving and coming back. */
    private val focusedProperty = BehaviorProcessor.create<State.Property>()

    /** The property flow can emit twice (db, then network); only redirect once. */
    private var alreadySkippedStartScreen = false

    override fun onResume() {
        super.onResume()

        observeHeroVideo()

        tokenStore.loggedInObservable
            .subscribeBy {
                updateState { copy(isLoggedIn = it) }
            }
            .addTo(disposables)

        retryTrigger
            .doOnNext {
                Log.i("Restart triggered, resetting state.")
                updateState {
                    copy(loading = true, rows = emptyList(), showRetryButton = false)
                }
            }
            // Start with a fake "retry" that doesn't affect state, just to start observing data.
            .startWithItem(Unit)
            // restart chain when login state / environment changes
            .combineLatest(tokenStore.loggedInObservable.distinctUntilChanged())
            .switchMap {
                // Restart property observing when log-in state changes
                if (BuildConfig.DEFAULT_PROPERTY_ID != null) {
                    propertyStore.observeMediaProperty(
                        BuildConfig.DEFAULT_PROPERTY_ID,
                        forceRefresh = true
                    ).map {
                        listOf(
                            State.Row(
                                title = "",
                                featured = false,
                                properties = listOf(it.toStateProperty())
                            )
                        )
                    }
                } else {
                    discoverRowsStore.observeDiscoverRows(true)
                        .map { rows -> rows.map { it.toStateRow() } }
                }
                    .doOnError {
                        Log.e("Error observing properties ${it.message}, offering retry")
                        fireEvent(Events.NetworkError)
                        updateState { copy(loading = false, showRetryButton = true) }
                    }
                    .onErrorResumeWith(Flowable.never())
            }
            .subscribeBy(
                onNext = { rows ->
                    // Assume that Properties will never be empty once fetched from Server
                    updateState {
                        copy(
                            rows = rows,
                            loading = rows.isEmpty(),
                            showRetryButton = false
                        )
                    }
                    rows.firstOrNull()?.properties?.firstOrNull()
                        ?.let { skipStartScreenIfSignedIn(it) }
                },
                onError = {
                    Log.e("Reached on onError that should never happen")
                    throw it
                }
            )
            .addTo(disposables)
    }

    fun retry() {
        retryTrigger.onNext(Unit)
    }

    fun onPropertyFocused(property: State.Property) {
        focusedProperty.onNext(property)
    }

    /**
     * Resolves the focused Property's promo video to something playable.
     *
     * Fetching is delayed, so quickly browsing through Discover cards doesn't fire a playout
     * request per Property. Until it resolves (or if it fails), there's no video and the UI
     * falls back to the Property's background image.
     */
    private fun observeHeroVideo() {
        focusedProperty
            .distinctUntilChanged { property -> property.id }
            .switchMap { property ->
                val videoHash = property.heroVideoHash
                    ?: return@switchMap Flowable.just(Optional.empty<ImmutableMediaSource>())
                Flowable.timer(HERO_VIDEO_DELAY_MS, TimeUnit.MILLISECONDS)
                    .flatMapSingle { videoOptionsFetcher.fetchVideoOptionsFromHash(videoHash) }
                    .map { Optional.of(ImmutableMediaSource(it.mediaSource)) }
                    .onErrorReturn {
                        Log.e("Error fetching hero video options for ${property.id}", it)
                        Optional.empty()
                    }
                    // Drop the outgoing Property's video right away, rather than keeping it
                    // around until the new one is ready.
                    .startWithItem(Optional.empty())
            }
            .subscribeBy { updateState { copy(heroVideo = it.orDefault(null)) } }
            .addTo(disposables)
    }

    /**
     * Single-property builds have no start screen for users who are already signed in — the
     * Property page is the home screen, so there's no "Welcome Back" step to sit through.
     *
     * Set as the new root rather than pushed: the user never chose to be on the start screen, so
     * Back should exit the app instead of returning to it (which would just bounce them here
     * again).
     */
    private fun skipStartScreenIfSignedIn(property: State.Property) {
        if (BuildConfig.DEFAULT_PROPERTY_ID == null || alreadySkippedStartScreen) return
        val loggedInWithSameProvider =
            tokenStore.isLoggedIn && tokenStore.loginProvider.get() == property.loginProvider
        if (loggedInWithSameProvider) {
            alreadySkippedStartScreen = true
            navigateTo(PropertyDetailNavArgs(property.id).asNewRoot())
        }
    }

    fun onPropertyClicked(property: State.Property) {
        if (property.mainPageInaccessible && debugSettings.bypassInaccessible.get() != true) {
            // The card stays focusable so the hero still follows it, but there's nothing to open
            // (unless that's bypassed from the debug menu).
            Log.d("Press ignored - main page is inaccessible: ${property.id}")
            return
        }
        val target = PropertyDetailNavArgs(property.id)
        val loggedInWithSameProvider =
            tokenStore.isLoggedIn && tokenStore.loginProvider.get() == property.loginProvider
        if (property.skipLogin || loggedInWithSameProvider) {
            navigateTo(target.asPush())
        } else {
            Log.d("User not signed in, navigating to authFlow and saving propertyId: ${property.id}")
            navigateTo(
                SignInNavArgs(
                    property.loginProvider,
                    property.id,
                    onSignedInTarget = target
                ).asPush()
            )
        }
    }
}

/** How long a Property has to stay focused before we start loading its promo video. */
private const val HERO_VIDEO_DELAY_MS = 1200L

private fun DiscoverRowsStore.Row.toStateRow(): DiscoverViewModel.State.Row {
    return DiscoverViewModel.State.Row(
        title = title,
        featured = featured,
        properties = properties.map { it.toStateProperty() }
    )
}

private fun MediaPropertyEntity.toStateProperty(): DiscoverViewModel.State.Property {
    return DiscoverViewModel.State.Property(
        id = id,
        name = name,
        loginProvider = loginProvider,
        skipLogin = loginInfo?.skipLogin == true,

        cardImage = image,
        featuredCardImage = featuredImageWithFallback,
        featuredCardLogo = featuredCardLogo,
        focusBackgroundUrl = bgImageWithFallback,
        logo = headerLogoUrl,
        mainPageTitle = mainPageTitle,
        mainPageDescription = mainPageDescription,
        mainPageInaccessible = mainPageInaccessible,
        mainPageInaccessibleMessage = mainPageInaccessibleMessage,

        heroVideoHash = heroVideoHash,

        startScreenLogo = startScreenLogo,
        startScreenBackground = startScreenBackground
    )
}
