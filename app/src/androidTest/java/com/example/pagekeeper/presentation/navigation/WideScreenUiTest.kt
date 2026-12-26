package com.example.pagekeeper.presentation.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.width
import androidx.navigation3.runtime.rememberNavBackStack
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.designsystem.adaptive.AdaptiveLayoutType
import com.example.pagekeeper.presentation.library.LibraryAction
import com.example.pagekeeper.presentation.library.LibraryContent
import com.example.pagekeeper.presentation.library.LibraryUiState
import com.example.pagekeeper.presentation.library.TopBarMode
import com.example.pagekeeper.presentation.library.components.IMPORT_LOADING_OVERLAY_TAG
import com.example.pagekeeper.presentation.library.components.SEARCH_INPUT_TAG
import com.example.pagekeeper.presentation.library.components.WIDE_SEARCH_PILL_TAG
import com.example.pagekeeper.presentation.library.components.WideLibraryHeader
import com.example.pagekeeper.presentation.library.previewBook
import com.example.pagekeeper.testing.setThemedContent
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class WideScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // T7.1a: Persistent rail toggles Collapsed <-> Expanded, updates Import CTA, and navigates
    @Test
    fun navRail_togglesCollapsedAndExpanded_switchesImportCtaAndNavigates() {
        var importClicks = 0

        composeTestRule.setThemedContent {
            var isExpanded by remember { mutableStateOf(false) }
            var currentDestination by remember { mutableStateOf(TopLevelDestination.LIBRARY) }

            PageKeeperNavRail(
                currentDestination = currentDestination,
                isExpanded = isExpanded,
                onToggleExpanded = { isExpanded = !isExpanded },
                onSelectDestination = { currentDestination = it },
                onImportClick = { importClicks++ },
            )
        }

        // Starts collapsed: compact icon-only Import button, no "Import Book" text label
        composeTestRule.onNodeWithContentDescription("Expand navigation menu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Book").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Import Book").assertIsDisplayed().performClick()
        assertThat(importClicks).isEqualTo(1)
        composeTestRule.onNode(hasText("Library") and isSelectable()).assertIsSelected()

        // Expand rail -> labeled "Import Book" button & collapse toggle appear
        composeTestRule.onNodeWithContentDescription("Expand navigation menu").performClick()
        composeTestRule.onNodeWithContentDescription("Collapse navigation menu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Book").assertIsDisplayed().performClick()
        assertThat(importClicks).isEqualTo(2)

        // Select destination while expanded
        composeTestRule.onNode(hasText("Favorites") and isSelectable()).performClick()
        composeTestRule.onNode(hasText("Favorites") and isSelectable()).assertIsSelected()

        // Collapse back
        composeTestRule.onNodeWithContentDescription("Collapse navigation menu").performClick()
        composeTestRule.onNodeWithContentDescription("Expand navigation menu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Book").assertDoesNotExist()
    }

    // T7.1b: Wide header expands search pill from fixed width to full container width & handles Selection mode
    @Test
    fun wideLibraryHeader_expandsSearchPillAndHandlesClearExitAndSelection() {
        val actions = mutableListOf<String>()

        composeTestRule.setThemedContent {
            var topBarMode by remember { mutableStateOf<TopBarMode>(TopBarMode.Normal) }

            WideLibraryHeader(
                topBarMode = topBarMode,
                onEnterSearch = { topBarMode = TopBarMode.Search() },
                onQueryChange = { query -> topBarMode = TopBarMode.Search(query) },
                onClearSearch = {
                    actions += "clear"
                    topBarMode = TopBarMode.Search("")
                },
                onExitSearch = {
                    actions += "exit_search"
                    topBarMode = TopBarMode.Normal
                },
                onExitSelection = { actions += "exit_selection" },
                onAddSelectedToFavorites = { actions += "fav" },
                onShareSelected = { actions += "share" },
                onDeleteSelected = { actions += "delete" },
            )
        }

        // Idle pill width -> click to expand to full container width
        val idleWidth = composeTestRule.onNodeWithTag(WIDE_SEARCH_PILL_TAG)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
            .width

        composeTestRule.onNodeWithTag(WIDE_SEARCH_PILL_TAG).performClick()

        val expandedWidth = composeTestRule.onNodeWithTag(WIDE_SEARCH_PILL_TAG)
            .getUnclippedBoundsInRoot()
            .width
        assertThat(expandedWidth).isGreaterThan(idleWidth)

        // Type query -> X clears query; tapping X again when empty exits search
        composeTestRule.onNodeWithTag(SEARCH_INPUT_TAG).performTextInput("Dune")
        composeTestRule.onNodeWithContentDescription("Clear search").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithContentDescription("Exit search").assertIsDisplayed().performClick()

        // Back in idle normal mode
        composeTestRule.onNodeWithContentDescription("Search books").assertIsDisplayed()
        assertThat(actions).containsExactly("clear", "exit_search").inOrder()
    }

    @Test
    fun wideLibraryHeader_selectionMode_displaysCountAndTriggersActions() {
        val actions = mutableListOf<String>()

        composeTestRule.setThemedContent {
            WideLibraryHeader(
                topBarMode = TopBarMode.Selection(selectedIds = setOf("b1", "b2")),
                onEnterSearch = {},
                onQueryChange = {},
                onClearSearch = {},
                onExitSearch = {},
                onExitSelection = { actions += "exit" },
                onAddSelectedToFavorites = { actions += "fav" },
                onShareSelected = { actions += "share" },
                onDeleteSelected = { actions += "delete" },
            )
        }

        composeTestRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Add selected books to favorites").performClick()
        composeTestRule.onNodeWithContentDescription("Share selected books").performClick()
        composeTestRule.onNodeWithContentDescription("Delete selected books").performClick()
        composeTestRule.onNodeWithContentDescription("Exit selection mode").performClick()

        assertThat(actions).containsExactly("fav", "share", "delete", "exit").inOrder()
    }

    // T7.1c: Wide LibraryContent renders normal books and search results in a 2-column grid
    @Test
    fun wideLibraryContent_rendersBooksInTwoColumns() {
        val books = listOf(
            previewBook(id = "b1", title = "Dune", author = "Herbert", dateAdded = 300L),
            previewBook(id = "b2", title = "Hobbit", author = "Tolkien", dateAdded = 200L),
            previewBook(id = "b3", title = "Solaris", author = "Lem", dateAdded = 100L),
        )

        composeTestRule.setThemedContent {
            LibraryContent(
                uiState = LibraryUiState(
                    isInitialLoadComplete = true,
                    activeFilter = BookFilter.ALL,
                    books = books,
                    hasBooksInActiveFilter = true,
                ),
                onAction = {},
                onImportClick = {},
                layoutType = AdaptiveLayoutType.WIDE,
            )
        }

        val firstBounds = composeTestRule.onNodeWithText("Dune").getUnclippedBoundsInRoot()
        val secondBounds = composeTestRule.onNodeWithText("Hobbit").getUnclippedBoundsInRoot()
        val thirdBounds = composeTestRule.onNodeWithText("Solaris").getUnclippedBoundsInRoot()

        // First two items sit side-by-side on row 1; third item wraps to row 2
        assertThat(abs((firstBounds.top - secondBounds.top).value)).isLessThan(4f)
        assertThat(firstBounds.left.value).isLessThan(secondBounds.left.value)
        assertThat(thirdBounds.top.value).isGreaterThan(firstBounds.top.value)
    }

    @Test
    fun wideLibraryContent_rendersSearchResultsInTwoColumnsWithoutActionIcons() {
        val books = listOf(
            previewBook(id = "b1", title = "Alpha", author = "Author A", dateAdded = 200L),
            previewBook(id = "b2", title = "Beta", author = "Author B", dateAdded = 100L),
        )

        composeTestRule.setThemedContent {
            LibraryContent(
                uiState = LibraryUiState(
                    isInitialLoadComplete = true,
                    activeFilter = BookFilter.ALL,
                    books = books,
                    hasBooksInActiveFilter = true,
                    topBarMode = TopBarMode.Search(query = "a"),
                ),
                onAction = {},
                onImportClick = {},
                layoutType = AdaptiveLayoutType.WIDE,
            )
        }

        val alphaBounds = composeTestRule.onNodeWithText("Alpha").getUnclippedBoundsInRoot()
        val betaBounds = composeTestRule.onNodeWithText("Beta").getUnclippedBoundsInRoot()

        assertThat(abs((alphaBounds.top - betaBounds.top).value)).isLessThan(4f)
        assertThat(alphaBounds.left.value).isLessThan(betaBounds.left.value)
        composeTestRule.onNodeWithContentDescription("Delete book").assertDoesNotExist()
    }

    // T7.1d: Wide PageKeeperNavShell keeps rail persistent across navigation & blocks interaction while importing
    @Test
    fun wideNavShell_persistsRailAcrossNavigationAndShowsImportOverlay() {
        val actions = mutableListOf<LibraryAction>()
        var importing by mutableStateOf(false)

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
                uiState = uiState.copy(isImporting = importing),
                backStack = backStack,
                snackbarHostState = snackbarHostState,
                onAction = { action ->
                    actions += action
                    if (action is LibraryAction.SelectFilter) {
                        uiState = uiState.copy(activeFilter = action.filter)
                    }
                },
                onImportClick = {},
                layoutType = AdaptiveLayoutType.WIDE,
            )
        }

        // Persistent rail visible immediately (no mobile drawer burger button)
        composeTestRule.onNodeWithContentDescription("Open navigation menu").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Expand navigation menu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your library is empty").assertIsDisplayed()

        // Navigate directly via persistent rail to Favorites -> rail stays visible
        composeTestRule.onNode(hasText("Favorites") and isSelectable()).performClick()
        composeTestRule.onNodeWithText("Your favorites is empty").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Expand navigation menu").assertIsDisplayed()
        composeTestRule.onNode(hasText("Favorites") and isSelectable()).assertIsSelected()
        assertThat(actions).contains(LibraryAction.SelectFilter(BookFilter.FAVORITES))

        // Navigate to Finished -> rail stays visible
        composeTestRule.onNode(hasText("Finished") and isSelectable()).performClick()
        composeTestRule.onNodeWithText("Your finished is empty").assertIsDisplayed()
        assertThat(actions).contains(LibraryAction.SelectFilter(BookFilter.FINISHED))

        // Import overlay covers entire wide shell
        importing = true
        composeTestRule.onNodeWithTag(IMPORT_LOADING_OVERLAY_TAG).assertIsDisplayed()
    }
}
