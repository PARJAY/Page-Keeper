package com.example.pagekeeper.presentation.library

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.designsystem.adaptive.AdaptiveLayoutType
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
    layoutType: AdaptiveLayoutType = AdaptiveLayoutType.COMPACT,
    isOnElevatedSurface: Boolean = layoutType.isWide,
) {
    val searchMode = uiState.topBarMode as? TopBarMode.Search
    val selectionMode = uiState.topBarMode as? TopBarMode.Selection
    val isWide = layoutType.isWide
    val isSearchActive = searchMode != null

    val columns = GridCells.Fixed(if (isWide) 2 else 1)
    val horizontalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 0.dp)
    val contentPadding = when {
        isSearchActive && isWide -> PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        isSearchActive -> PaddingValues(vertical = 4.dp)
        else -> PaddingValues(horizontal = if (isWide) 12.dp else 8.dp, vertical = 8.dp)
    }
    val verticalArrangement = Arrangement.spacedBy(
        when {
            isSearchActive && isWide -> 4.dp
            isSearchActive -> 0.dp
            else -> 8.dp
        },
    )

    Box(modifier = modifier.fillMaxSize()) {
        when {
            searchMode != null && searchMode.query.isBlank() -> {
                // Blank body until the user enters a search query (Penpot M08/W07).
            }

            searchMode != null && uiState.isSearchNoResults -> {
                SearchNoResultsView()
            }

            !isSearchActive && !uiState.hasBooksInActiveFilter && uiState.isInitialLoadComplete -> {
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
                LazyVerticalGrid(
                    columns = columns,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                    horizontalArrangement = horizontalArrangement,
                    verticalArrangement = verticalArrangement,
                ) {
                    items(
                        items = uiState.books,
                        key = { book -> book.id },
                        contentType = { if (isSearchActive) "search_result" else "book_item" },
                    ) { book ->
                        if (isSearchActive) {
                            BookSearchResultItem(
                                book = book,
                                onClick = {},
                                onLongClick = { onAction(LibraryAction.StartSelection(book.id)) },
                                modifier = Modifier.animateItem(),
                                isOnElevatedSurface = isOnElevatedSurface,
                            )
                        } else {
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
                                onLongClick = { onAction(LibraryAction.StartSelection(book.id)) },
                                onToggleFavorite = { onAction(LibraryAction.ToggleFavorite(book.id)) },
                                onToggleFinished = { onAction(LibraryAction.ToggleFinished(book.id)) },
                                onShare = { onAction(LibraryAction.RequestShareBook(book.id)) },
                                onDelete = { onAction(LibraryAction.RequestDeleteBook(book.id)) },
                                modifier = Modifier.animateItem(),
                                isOnElevatedSurface = isOnElevatedSurface,
                            )
                        }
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

@Composable
private fun LibraryContentPreviewBase(layoutType: AdaptiveLayoutType) {
    PageKeeperTheme {
        val backgroundColor = if (layoutType.isWide) {
            PageKeeperTheme.colors.tabletBlockBg
        } else {
            PageKeeperTheme.colors.bgMain
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor),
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
                layoutType = layoutType,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412, heightDp = 760)
@Composable
private fun LibraryContentCompactPreview() {
    LibraryContentPreviewBase(layoutType = AdaptiveLayoutType.COMPACT)
}

@Preview(showBackground = true, backgroundColor = 0xFFF1EBDF, widthDp = 840, heightDp = 640)
@Composable
private fun LibraryContentWidePreview() {
    LibraryContentPreviewBase(layoutType = AdaptiveLayoutType.WIDE)
}
