package com.example.pagekeeper.presentation.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.navigation3.runtime.rememberNavBackStack
import com.example.pagekeeper.R
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.library.LibraryAction
import com.example.pagekeeper.presentation.library.LibraryUiState
import com.example.pagekeeper.presentation.library.TopBarMode
import com.example.pagekeeper.presentation.library.components.LibraryTopBar
import com.example.pagekeeper.presentation.library.components.SEARCH_INPUT_TAG
import com.example.pagekeeper.presentation.library.previewBook
import com.example.pagekeeper.testing.setThemedContent
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class NavigationDrawerUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // T6.1a: Burger opens drawer; selecting Favorites/Finished switches destination & filter
    @Test
    fun drawerNavigation_switchesDestinationAndTriggersFilterAction() {
        val actions = mutableListOf<LibraryAction>()

        composeTestRule.setThemedContent {
            val backStack = rememberNavBackStack(PageKeeperRoute.Library)
            val snackbarHostState = remember { SnackbarHostState() }
            var uiState by remember {
                mutableStateOf(
                    LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = emptyList(),
                        hasBooksInActiveFilter = false,
                    ),
                )
            }

            PageKeeperNavShell(
                uiState = uiState,
                backStack = backStack,
                snackbarHostState = snackbarHostState,
                onAction = { action ->
                    actions += action
                    if (action is LibraryAction.SelectFilter) {
                        uiState = uiState.copy(activeFilter = action.filter)
                    }
                },
                onImportClick = {},
            )
        }

        // Starts on Library
        composeTestRule.onNodeWithText("Your library is empty").assertIsDisplayed()

        // Open drawer and switch to Favorites
        composeTestRule.onNodeWithContentDescription("Open navigation menu").performClick()
        composeTestRule.onNodeWithText("Favorites").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithText("Your favorites is empty").assertIsDisplayed()
        assertThat(actions).contains(LibraryAction.SelectFilter(BookFilter.FAVORITES))

        // Open drawer and confirm Favorites is selected, then switch to Finished
        composeTestRule.onNodeWithContentDescription("Open navigation menu").performClick()
        composeTestRule.onNode(hasText("Favorites") and isSelectable()).assertIsSelected()
        composeTestRule.onNode(hasText("Finished") and isSelectable()).performClick()

        composeTestRule.onNodeWithText("Your finished is empty").assertIsDisplayed()
        assertThat(actions).contains(LibraryAction.SelectFilter(BookFilter.FINISHED))
    }

    // T6.1b: Import Book inside drawer triggers SAF import callback
    @Test
    fun drawerImportButton_triggersImportCallback() {
        var importClicks = 0

        composeTestRule.setThemedContent {
            PageKeeperDrawerContent(
                currentDestination = TopLevelDestination.LIBRARY,
                onSelectDestination = {},
                onImportClick = { importClicks++ },
                onCloseDrawer = {},
            )
        }

        composeTestRule.onNodeWithText("Import Book").assertIsDisplayed().performClick()
        assertThat(importClicks).isEqualTo(1)
    }

    // T6.1c: TopBar Search mode handles input, clear, and back exit
    @Test
    fun topBarSearchMode_handlesInputClearAndBackExit() {
        var query by mutableStateOf("")
        var cleared = false
        var exited = false

        composeTestRule.setThemedContent {
            LibraryTopBar(
                titleRes = R.string.nav_library,
                topBarMode = TopBarMode.Search(query = query),
                onMenuClick = {},
                onEnterSearch = {},
                onQueryChange = { query = it },
                onClearSearch = {
                    cleared = true
                    query = ""
                },
                onExitSearch = { exited = true },
                onExitSelection = {},
                onAddSelectedToFavorites = {},
                onShareSelected = {},
                onDeleteSelected = {},
            )
        }

        composeTestRule.onNodeWithText("Search books").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear search").assertDoesNotExist()

        composeTestRule.onNodeWithTag(SEARCH_INPUT_TAG).performTextInput("Dune")
        assertThat(query).isEqualTo("Dune")

        composeTestRule.onNodeWithContentDescription("Clear search").assertIsDisplayed().performClick()
        assertThat(cleared).isTrue()

        composeTestRule.onNodeWithContentDescription("Exit search").performClick()
        assertThat(exited).isTrue()
    }

    // T6.1d: Long-pressing a book item enters selection mode and wires bulk TopBar actions
    @Test
    fun longPressBookItem_activatesSelectionModeInTopBar() {
        val actions = mutableListOf<LibraryAction>()
        val books = listOf(
            previewBook(id = "b1", title = "The Adventures of Tom Sawyer", author = "Mark Twain", dateAdded = 200L),
            previewBook(id = "b2", title = "The Light Fantastic", author = "Terry Pratchett", dateAdded = 100L),
        )

        composeTestRule.setThemedContent {
            val backStack = rememberNavBackStack(PageKeeperRoute.Library)
            val snackbarHostState = remember { SnackbarHostState() }
            var uiState by remember {
                mutableStateOf(
                    LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = books,
                        hasBooksInActiveFilter = true,
                    ),
                )
            }

            PageKeeperNavShell(
                uiState = uiState,
                backStack = backStack,
                snackbarHostState = snackbarHostState,
                onAction = { action ->
                    actions += action
                    uiState = when (action) {
                        is LibraryAction.StartSelection -> uiState.copy(
                            topBarMode = TopBarMode.Selection(setOf(action.bookId)),
                        )
                        is LibraryAction.ToggleBookSelection -> {
                            val current = (uiState.topBarMode as? TopBarMode.Selection)?.selectedIds.orEmpty()
                            val updated = if (action.bookId in current) current - action.bookId else current + action.bookId
                            uiState.copy(
                                topBarMode = if (updated.isEmpty()) TopBarMode.Normal else TopBarMode.Selection(updated),
                            )
                        }
                        LibraryAction.ExitSelection -> uiState.copy(topBarMode = TopBarMode.Normal)
                        else -> uiState
                    }
                },
                onImportClick = {},
            )
        }

        // Long-press first book -> enters Selection mode ("1 selected")
        composeTestRule.onNodeWithText("The Adventures of Tom Sawyer").performTouchInput {
            longClick()
        }
        composeTestRule.onNodeWithText("1 selected").assertIsDisplayed()

        // Tap second book -> count updates to "2 selected"
        composeTestRule.onNodeWithText("The Light Fantastic").performClick()
        composeTestRule.onNodeWithText("2 selected").assertIsDisplayed()

        // Bulk TopBar actions and exit selection
        composeTestRule.onNodeWithContentDescription("Add selected books to favorites").performClick()
        composeTestRule.onNodeWithContentDescription("Share selected books").performClick()
        composeTestRule.onNodeWithContentDescription("Delete selected books").performClick()
        composeTestRule.onNodeWithContentDescription("Exit selection mode").performClick()

        composeTestRule.onNodeWithContentDescription("Open navigation menu").assertIsDisplayed()
        composeTestRule.onNode(hasText("Library") and !isSelectable()).assertIsDisplayed()
        assertThat(actions).containsAtLeast(
            LibraryAction.StartSelection("b1"),
            LibraryAction.ToggleBookSelection("b2"),
            LibraryAction.AddSelectedToFavorites,
            LibraryAction.RequestShareSelected,
            LibraryAction.RequestDeleteSelected,
            LibraryAction.ExitSelection,
        ).inOrder()
    }
}
