/**
 * NimbleTune (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class Menu(
    val menuRenderer: MenuRenderer? = null,
) {
    @Serializable
    data class MenuRenderer(
        val items: List<Item>? = null,
        val topLevelButtons: List<TopLevelButton>? = null,
    ) {
        @Serializable
        data class Item(
            val menuNavigationItemRenderer: MenuNavigationItemRenderer? = null,
            val menuServiceItemRenderer: MenuServiceItemRenderer? = null,
            val toggleMenuServiceItemRenderer: ToggleMenuServiceRenderer? = null,
        ) {
            @Serializable
            data class MenuNavigationItemRenderer(
                val text: Runs? = null,
                val icon: Icon? = null,
                val navigationEndpoint: NavigationEndpoint? = null,
            )

            @Serializable
            data class MenuServiceItemRenderer(
                val text: Runs? = null,
                val icon: Icon? = null,
                val serviceEndpoint: NavigationEndpoint? = null,
            )
            @Serializable
            data class ToggleMenuServiceRenderer(
                val defaultIcon: Icon? = null,
                val defaultServiceEndpoint: DefaultServiceEndpoint? = null,
                val toggledServiceEndpoint: ToggledServiceEndpoint? = null,
            )
        }

        @Serializable
        data class TopLevelButton(
            val buttonRenderer: ButtonRenderer? = null,
        ) {
            @Serializable
            data class ButtonRenderer(
                val icon: Icon? = null,
                val navigationEndpoint: NavigationEndpoint? = null,
            )
        }
    }
}
