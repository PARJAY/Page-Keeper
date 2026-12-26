package com.example.pagekeeper.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.example.pagekeeper.R
import com.example.pagekeeper.domain.model.BookFilter
import kotlinx.serialization.Serializable

@Serializable
sealed interface PageKeeperRoute : NavKey {
    @Serializable
    data object Library : PageKeeperRoute

    @Serializable
    data object Favorites : PageKeeperRoute

    @Serializable
    data object Finished : PageKeeperRoute
}

enum class TopLevelDestination(
    val route: PageKeeperRoute,
    val filter: BookFilter,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val activeIconRes: Int,
    @param:DrawableRes val inactiveIconRes: Int,
) {
    LIBRARY(
        route = PageKeeperRoute.Library,
        filter = BookFilter.ALL,
        labelRes = R.string.nav_library,
        activeIconRes = R.drawable.ic_nav_library_active,
        inactiveIconRes = R.drawable.ic_nav_library_inactive,
    ),
    FAVORITES(
        route = PageKeeperRoute.Favorites,
        filter = BookFilter.FAVORITES,
        labelRes = R.string.nav_favorites,
        activeIconRes = R.drawable.ic_nav_favorites_active,
        inactiveIconRes = R.drawable.ic_nav_favorites_inactive,
    ),
    FINISHED(
        route = PageKeeperRoute.Finished,
        filter = BookFilter.FINISHED,
        labelRes = R.string.nav_finished,
        activeIconRes = R.drawable.ic_nav_finished_active,
        inactiveIconRes = R.drawable.ic_nav_finished_inactive,
    ),
}

fun PageKeeperRoute.toTopLevelDestination(): TopLevelDestination = when (this) {
    PageKeeperRoute.Library -> TopLevelDestination.LIBRARY
    PageKeeperRoute.Favorites -> TopLevelDestination.FAVORITES
    PageKeeperRoute.Finished -> TopLevelDestination.FINISHED
}
