package com.example.pagekeeper.presentation.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.components.IMPORT_LOADING_OVERLAY_TAG
import com.example.pagekeeper.presentation.library.components.ImportLoadingOverlay
import com.example.pagekeeper.presentation.library.components.LibraryDialogHost
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class LibraryUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // T5.1a: Empty Library shows copy and triggers Import Book CTA
    @Test
    fun emptyLibraryState_showsCopyAndTriggersImport() {
        var importClicked = false

        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = emptyList(),
                        hasBooksInActiveFilter = false,
                    ),
                    onAction = {},
                    onImportClick = { importClicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Your library is empty").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Book").assertIsDisplayed().performClick()
        assertThat(importClicked).isTrue()
    }

    // T5.1b: Empty Favorites & Finished states hide Import Book CTA
    @Test
    fun emptyFavoritesAndFinishedStates_showExactCopyWithoutImportButton() {
        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.FAVORITES,
                        books = emptyList(),
                        hasBooksInActiveFilter = false,
                    ),
                    onAction = {},
                    onImportClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Your favorites is empty").assertIsDisplayed()
        composeTestRule.onNodeWithText("Books you add to Favorites will appear here.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Book").assertDoesNotExist()
    }

    @Test
    fun emptyFinishedState_showsExactCopyWithoutImportButton() {
        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.FINISHED,
                        books = emptyList(),
                        hasBooksInActiveFilter = false,
                    ),
                    onAction = {},
                    onImportClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Your finished is empty").assertIsDisplayed()
        composeTestRule.onNodeWithText("Books you mark as Finished will appear here.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Book").assertDoesNotExist()
    }

    // T5.1c: Search blank query shows empty body; non-matching query shows "No results found"
    @Test
    fun searchNoResults_showsNoResultsFoundText() {
        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = emptyList(),
                        hasBooksInActiveFilter = true,
                        topBarMode = TopBarMode.Search(query = "Nonexistent"),
                    ),
                    onAction = {},
                    onImportClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("No results found").assertIsDisplayed()
    }

    @Test
    fun searchBlankQuery_showsBlankBody() {
        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = listOf(sampleBook()),
                        hasBooksInActiveFilter = true,
                        topBarMode = TopBarMode.Search(query = ""),
                    ),
                    onAction = {},
                    onImportClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("The Adventures of Tom Sawyer").assertDoesNotExist()
        composeTestRule.onNodeWithText("No results found").assertDoesNotExist()
    }

    // T5.2a: Book item renders placeholder, active/inactive states, and triggers actions
    @Test
    fun bookListItem_rendersMetadataPlaceholderAndFiresActions() {
        val actions = mutableListOf<LibraryAction>()
        val book = sampleBook(isFavorite = true, isFinished = true)

        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = listOf(book),
                        hasBooksInActiveFilter = true,
                    ),
                    onAction = { actions += it },
                    onImportClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("The Adventures of Tom Sawyer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mark Twain").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Book cover placeholder").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Remove from favorites").performClick()
        composeTestRule.onNodeWithContentDescription("Unmark as finished").performClick()
        composeTestRule.onNodeWithContentDescription("Share book").performClick()
        composeTestRule.onNodeWithContentDescription("Delete book").performClick()

        assertThat(actions).containsExactly(
            LibraryAction.ToggleFavorite("b1"),
            LibraryAction.ToggleFinished("b1"),
            LibraryAction.RequestShareBook("b1"),
            LibraryAction.RequestDeleteBook("b1"),
        ).inOrder()
    }

    // T5.2b: Compact Search Result row omits action icons and displays title & author
    @Test
    fun searchResults_renderCompactRowWithoutActionIcons() {
        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = listOf(sampleBook(title = "Harry Potter", author = "J.K. Rowling")),
                        hasBooksInActiveFilter = true,
                        topBarMode = TopBarMode.Search(query = "Harry"),
                    ),
                    onAction = {},
                    onImportClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Harry Potter").assertIsDisplayed()
        composeTestRule.onNodeWithText("J.K. Rowling").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Delete book").assertDoesNotExist()
    }

    // T5.2c: Selection mode shows checkbox state, toggles on card click, and disables per-card icons
    @Test
    fun selectionMode_showsCheckboxesAndTogglesSelectionOnClick() {
        val actions = mutableListOf<LibraryAction>()

        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryContent(
                    uiState = LibraryUiState(
                        isInitialLoadComplete = true,
                        activeFilter = BookFilter.ALL,
                        books = listOf(sampleBook(id = "b1")),
                        hasBooksInActiveFilter = true,
                        topBarMode = TopBarMode.Selection(selectedIds = setOf("b1")),
                    ),
                    onAction = { actions += it },
                    onImportClick = {},
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Selected").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Delete book").assertIsNotEnabled()
        composeTestRule.onNodeWithText("The Adventures of Tom Sawyer").performClick()

        assertThat(actions).containsExactly(LibraryAction.ToggleBookSelection("b1"))
    }

    // T5.3: Blocking import overlay intercepts interactions over underlying content
    @Test
    fun importLoadingOverlay_blocksUnderlyingClicks() {
        var importClicked = false

        composeTestRule.setContent {
            PageKeeperTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    LibraryContent(
                        uiState = LibraryUiState(
                            isInitialLoadComplete = true,
                            activeFilter = BookFilter.ALL,
                            books = emptyList(),
                            hasBooksInActiveFilter = false,
                            isImporting = true,
                        ),
                        onAction = {},
                        onImportClick = { importClicked = true },
                    )
                    ImportLoadingOverlay()
                }
            }
        }

        composeTestRule.onNodeWithTag(IMPORT_LOADING_OVERLAY_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithTag(IMPORT_LOADING_OVERLAY_TAG).performClick()
        assertThat(importClicked).isFalse()
    }

    // T5.4: Dialog copy & callbacks for UnsupportedFormat, DeleteSingle, and DeleteMultiple
    @Test
    fun unsupportedFormatDialog_showsExactCopyAndDismissesOnOk() {
        var dismissed = false

        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryDialogHost(
                    dialog = LibraryDialog.UnsupportedFormat,
                    onConfirmDelete = {},
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Unsupported file format").assertIsDisplayed()
        composeTestRule.onNodeWithText("Please select a book in FB2 format.").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").performClick()
        assertThat(dismissed).isTrue()
    }

    @Test
    fun deleteSingleDialog_showsBookTitleAndTriggersConfirmAndCancel() {
        var confirmed = false
        var dismissed = false

        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryDialogHost(
                    dialog = LibraryDialog.DeleteSingle(
                        bookId = "b1",
                        bookTitle = "The Adventures of Tom Sawyer",
                    ),
                    onConfirmDelete = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Delete “The Adventures of Tom Sawyer”?").assertIsDisplayed()
        composeTestRule.onNodeWithText("This action will remove the book from your library.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.onNodeWithText("Delete").performClick()

        assertThat(dismissed).isTrue()
        assertThat(confirmed).isTrue()
    }

    @Test
    fun deleteMultipleDialog_showsCountAndTriggersConfirm() {
        var confirmed = false

        composeTestRule.setContent {
            PageKeeperTheme {
                LibraryDialogHost(
                    dialog = LibraryDialog.DeleteMultiple(bookIds = setOf("b1", "b2", "b3")),
                    onConfirmDelete = { confirmed = true },
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Delete 3 books?").assertIsDisplayed()
        composeTestRule.onNodeWithText("This action will remove the selected books from your library.")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").performClick()

        assertThat(confirmed).isTrue()
    }

    private fun sampleBook(
        id: String = "b1",
        title: String = "The Adventures of Tom Sawyer",
        author: String = "Mark Twain",
        isFavorite: Boolean = false,
        isFinished: Boolean = false,
    ): Book = Book(
        id = id,
        title = title,
        author = author,
        filePath = "books/$id.fb2",
        coverPath = null,
        dateAdded = 1_000L,
        isFavorite = isFavorite,
        isFinished = isFinished,
    )
}
