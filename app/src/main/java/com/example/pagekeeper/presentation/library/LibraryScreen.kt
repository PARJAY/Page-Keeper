package com.example.pagekeeper.presentation.library

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.components.BookListItem
import com.example.pagekeeper.presentation.library.components.BookSearchResultItem
import com.example.pagekeeper.presentation.library.components.CategoryEmptyState
import com.example.pagekeeper.presentation.library.components.SearchNoResultsView

@Composable
fun LibraryContent(
    uiState: LibraryUiState,
    onAction: (LibraryAction) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOnElevatedSurface: Boolean = false,
) {
    val searchMode = uiState.topBarMode as? TopBarMode.Search
    val selectionMode = uiState.topBarMode as? TopBarMode.Selection

    Box(modifier = modifier.fillMaxSize()) {
        when {
            searchMode != null && searchMode.query.isBlank() -> {
                // Blank body until the user enters a search query (Penpot M08/W07).
            }

            searchMode != null && uiState.isSearchNoResults -> {
                SearchNoResultsView()
            }

            searchMode != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(
                        items = uiState.books,
                        key = { book -> book.id },
                    ) { book ->
                        BookSearchResultItem(
                            book = book,
                            onClick = {},
                            onLongClick = { onAction(LibraryAction.StartSelection(book.id)) },
                            isOnElevatedSurface = isOnElevatedSurface,
                        )
                    }
                }
            }

            !uiState.hasBooksInActiveFilter && uiState.isInitialLoadComplete -> {
                CategoryEmptyState(
                    filter = uiState.activeFilter,
                    onImportClick = onImportClick,
                    badgeColor = if (isOnElevatedSurface) {
                        PageKeeperTheme.colors.bgMain
                    } else {
                        PageKeeperTheme.colors.bgActive
                    },
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = uiState.books,
                        key = { book -> book.id },
                    ) { book ->
                        val isSelectionActive = selectionMode != null
                        val isSelected = selectionMode?.selectedIds?.contains(book.id) == true

                        BookListItem(
                            book = book,
                            isSelectionMode = isSelectionActive,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionActive) {
                                    onAction(LibraryAction.ToggleBookSelection(book.id))
                                }
                            },
                            onLongClick = {
                                onAction(LibraryAction.StartSelection(book.id))
                            },
                            onToggleFavorite = {
                                onAction(LibraryAction.ToggleFavorite(book.id))
                            },
                            onToggleFinished = {
                                onAction(LibraryAction.ToggleFinished(book.id))
                            },
                            onShare = {
                                onAction(LibraryAction.RequestShareBook(book.id))
                            },
                            onDelete = {
                                onAction(LibraryAction.RequestDeleteBook(book.id))
                            },
                            isOnElevatedSurface = isOnElevatedSurface,
                        )
                    }
                }
            }
        }
    }
}

@StringRes
fun LibraryMessage.toStringRes(): Int = when (this) {
    LibraryMessage.DUPLICATE_BOOK -> R.string.message_duplicate_book
    LibraryMessage.PARSE_ERROR -> R.string.message_parse_error
    LibraryMessage.STORAGE_ERROR -> R.string.message_storage_error
    LibraryMessage.SHARE_FAILED -> R.string.message_share_failed
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412, heightDp = 760)
@Composable
private fun LibraryContentPopulatedPreview() {
    PageKeeperTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PageKeeperTheme.colors.bgMain),
        ) {
            LibraryContent(
                uiState = LibraryUiState(
                    isInitialLoadComplete = true,
                    activeFilter = BookFilter.ALL,
                    books = previewBookList,
                    hasBooksInActiveFilter = true,
                ),
                onAction = {},
                onImportClick = {},
            )
        }
    }
}
