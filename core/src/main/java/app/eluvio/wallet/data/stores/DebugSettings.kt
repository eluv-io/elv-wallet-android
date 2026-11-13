package app.eluvio.wallet.data.stores

import android.content.Context
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder
import app.eluvio.wallet.util.datastore.readWriteBoolPref
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings flipped from the debug menu (EnvSelectActivity, debug builds only). Persisted so a
 * toggle survives a relaunch. Nothing else sets them, so they're always off in release builds.
 */
@Singleton
class DebugSettings @Inject constructor(
    @ApplicationContext context: Context
) {
    private val dataStore = RxPreferenceDataStoreBuilder(context, "debug_settings").build()

    /**
     * Opens an inaccessible ("Coming Soon") Property's Discover card anyway, so its pages can be
     * worked on. The focused card's overlay still draws, only the click goes through.
     */
    val bypassInaccessible = dataStore.readWriteBoolPref("bypass_inaccessible")
}
