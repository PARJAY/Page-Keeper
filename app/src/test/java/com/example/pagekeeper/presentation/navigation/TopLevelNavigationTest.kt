package com.example.pagekeeper.presentation.navigation

import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TopLevelNavigationTest {

    @Test
    fun navigateToTopLevel_keepsLibraryAsRootAndAvoidsStackDuplicates() {
        val backStack = mutableListOf<NavKey>(PageKeeperRoute.Library)

        navigateToTopLevel(backStack, TopLevelDestination.FAVORITES)
        assertThat(backStack).containsExactly(
            PageKeeperRoute.Library,
            PageKeeperRoute.Favorites,
        ).inOrder()

        navigateToTopLevel(backStack, TopLevelDestination.FINISHED)
        assertThat(backStack).containsExactly(
            PageKeeperRoute.Library,
            PageKeeperRoute.Finished,
        ).inOrder()

        // Selecting active destination again is a no-op
        navigateToTopLevel(backStack, TopLevelDestination.FINISHED)
        assertThat(backStack).containsExactly(
            PageKeeperRoute.Library,
            PageKeeperRoute.Finished,
        ).inOrder()

        // Returning to Library resets back to single root
        navigateToTopLevel(backStack, TopLevelDestination.LIBRARY)
        assertThat(backStack).containsExactly(PageKeeperRoute.Library)
    }
}
