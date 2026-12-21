package app.eluvio.wallet.data.permissions

import app.eluvio.wallet.data.entities.v2.permissions.PermissionStatesEntity

/**
 * Whether a hero action or header link should show to the current user, from its [visibility]
 * and [permissions] (permission item ids), like the web wallet's `ActionVisible`. A missing
 * [visibility] shows it; an unknown one hides it, like the web wallet.
 */
fun isActionVisible(
    visibility: String?,
    permissions: List<String>,
    isLoggedIn: Boolean,
    permissionStates: Map<String, PermissionStatesEntity?>,
): Boolean {
    val authorized = permissions.any { permissionStates[it]?.authorized == true }
    return when (visibility) {
        null, "", "always" -> true
        "authorized" -> authorized
        "authenticated" -> isLoggedIn
        "unauthorized" -> isLoggedIn && !authorized
        "unauthenticated" -> !isLoggedIn
        "unauthenticated_or_unauthorized" -> !isLoggedIn || !authorized
        else -> false
    }
}
