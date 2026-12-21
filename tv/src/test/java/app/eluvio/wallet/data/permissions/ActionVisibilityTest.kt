package app.eluvio.wallet.data.permissions

import app.eluvio.wallet.data.entities.v2.permissions.PermissionStatesEntity
import org.junit.Test
import kotlin.test.assertEquals

class ActionVisibilityTest {
    private val states = mapOf(
        "granted" to PermissionStatesEntity().apply { id = "granted"; authorized = true },
        "denied" to PermissionStatesEntity().apply { id = "denied"; authorized = false },
    )

    /** Visible for (logged out, logged in & unauthorized, logged in & authorized). */
    private fun visibleFor(visibility: String?): List<Boolean> = listOf(
        isActionVisible(visibility, listOf("granted"), isLoggedIn = false, emptyMap()),
        isActionVisible(visibility, listOf("denied", "unknown"), isLoggedIn = true, states),
        isActionVisible(visibility, listOf("denied", "granted"), isLoggedIn = true, states),
    )

    @Test
    fun `each visibility shows to the right users`() {
        assertEquals(listOf(true, true, true), visibleFor(null))
        assertEquals(listOf(true, true, true), visibleFor(""))
        assertEquals(listOf(true, true, true), visibleFor("always"))
        assertEquals(listOf(false, false, true), visibleFor("authorized"))
        assertEquals(listOf(false, true, true), visibleFor("authenticated"))
        assertEquals(listOf(false, true, false), visibleFor("unauthorized"))
        assertEquals(listOf(true, false, false), visibleFor("unauthenticated"))
        assertEquals(listOf(true, true, false), visibleFor("unauthenticated_or_unauthorized"))
        assertEquals(listOf(false, false, false), visibleFor("something_new"))
    }

    @Test
    fun `no permissions is never authorized`() {
        assertEquals(false, isActionVisible("authorized", emptyList(), isLoggedIn = true, states))
    }
}
