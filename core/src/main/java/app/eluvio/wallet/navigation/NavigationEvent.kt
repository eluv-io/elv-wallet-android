package app.eluvio.wallet.navigation

import androidx.compose.runtime.Immutable
import androidx.navigation3.runtime.NavKey

@Immutable
sealed interface NavigationEvent {
    data object GoBack : NavigationEvent
    data class SetRoot(val target: NavKey) : NavigationEvent
    data class Push(val target: NavKey) : NavigationEvent
    data class Replace(val target: NavKey) : NavigationEvent

    /**
     * Pops back to the last entry [anchor] matches, keeping it, then pushes [target] on top of it
     * (if any). If no entry matches, the top entry is replaced with [Anchor.fallback] first.
     */
    data class PopTo(val anchor: Anchor, val target: NavKey?) : NavigationEvent

    /** Identifies the entry a [PopTo] pops back to. Implementations should be data classes. */
    interface Anchor {
        /** Takes the top entry's place when no entry in the stack matches. */
        val fallback: NavKey
        fun matches(key: NavKey): Boolean
    }
}

fun NavKey.asPush() = NavigationEvent.Push(this)

fun NavKey.asReplace() = NavigationEvent.Replace(this)

fun NavKey.asNewRoot() = NavigationEvent.SetRoot(this)
