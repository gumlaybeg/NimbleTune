package com.gumlaybeg.nimbletune.ui.utils

import androidx.compose.ui.util.fastAny
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavOptionsBuilder
import com.gumlaybeg.nimbletune.ui.screens.Screens
import com.gumlaybeg.nimbletune.utils.DebugLogManager

val NavController.canNavigateUp: Boolean
    get() = currentBackStackEntry?.destination?.parent?.route != null

// jetpack navigation 2.8.8 will happily try to move an uninitialized equalizer entry straight to destroyed
// and blow up the whole app on a double tap, so we babysit every navigate and pop call right here
fun NavController.safeNavigate(
    route: String,
    skipIfSameRoute: Boolean = false,
    singleTop: Boolean = true,
) {
    if (currentDestination == null) return
    if (skipIfSameRoute && currentDestination?.route == route) return
    try {
        navigate(route) {
            launchSingleTop = singleTop
        }
    } catch (e: IllegalStateException) {
        DebugLogManager.logWarn("Navigation", "Suppressed NavController state crash navigating to $route: ${e.message}")
    } catch (e: IllegalArgumentException) {
        DebugLogManager.logWarn("Navigation", "Invalid navigation route $route: ${e.message}")
    }
}

fun NavController.safeNavigate(
    route: String,
    builder: NavOptionsBuilder.() -> Unit,
) {
    if (currentDestination == null) return
    try {
        navigate(route, builder)
    } catch (e: IllegalStateException) {
        DebugLogManager.logWarn("Navigation", "NavController choked during state restore/pop for $route, retrying clean: ${e.message}")
        runCatching {
            navigate(route) {
                launchSingleTop = true
            }
        }
    } catch (e: IllegalArgumentException) {
        DebugLogManager.logWarn("Navigation", "Invalid navigation route $route: ${e.message}")
    }
}

fun NavController.safePopBackStack(): Boolean {
    val entry = currentBackStackEntry ?: return false
    if (!entry.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) {
        DebugLogManager.logWarn("Navigation", "Skipped popBackStack on non-CREATED entry ${entry.destination.route}")
        return false
    }
    return try {
        popBackStack()
    } catch (e: IllegalStateException) {
        DebugLogManager.logWarn("Navigation", "Suppressed popBackStack IllegalStateException: ${e.message}")
        false
    }
}

fun NavController.safeNavigateUp(): Boolean {
    val entry = currentBackStackEntry ?: return false
    if (!entry.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) {
        DebugLogManager.logWarn("Navigation", "Skipped navigateUp on non-CREATED entry ${entry.destination.route}")
        return false
    }
    return try {
        navigateUp()
    } catch (e: IllegalStateException) {
        DebugLogManager.logWarn("Navigation", "Suppressed navigateUp IllegalStateException: ${e.message}")
        false
    }
}

fun NavController.backToMain() {
    var steps = 0
    while (
        steps++ < 32 &&
        canNavigateUp &&
        !Screens.MainScreens.fastAny { it.route == currentBackStackEntry?.destination?.route } &&
        !Screens.MainScreensNew.fastAny { it.route == currentBackStackEntry?.destination?.route }
    ) {
        if (!safeNavigateUp()) break
    }
}