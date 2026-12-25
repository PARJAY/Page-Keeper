package com.example.pagekeeper.presentation.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pagekeeper.R
import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.designsystem.util.ObserveAsEvents
import com.example.pagekeeper.presentation.library.components.BookListItem
import com.example.pagekeeper.presentation.library.components.BookSearchResultItem
import com.example.pagekeeper.presentation.library.components.CategoryEmptyState
import com.example.pagekeeper.presentation.library.components.ImportLoadingOverlay
import com.example.pagekeeper.presentation.library.components.LibraryDialogHost
import com.example.pagekeeper.presentation.library.components.SearchNoResultsView
import kotlinx.coroutines.launch

@Composable
fun LibraryRoute(
    modifier: Modifier = Modifier,
    viewModel: BookCollectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.onAction(LibraryAction.ImportFileSelected(uri.toString()))
        }
    }

    ObserveAsEvents(flow = viewModel.effects) { effect ->
        when (effect) {
            is LibraryEffect.LaunchShareSheet -> {
                launchBookShareSheet(context, effect.shareUris)
            }
            is LibraryEffect.ShowMessage -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = resources.getString(effect.message.toStringRes()),
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = PageKeeperTheme.colors.bgMain,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            LibraryContent(
                uiState = uiState,
                onAction = viewModel::onAction,
                onImportClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.padding(innerPadding),
            )
        }

        LibraryDialogHost(
            dialog = uiState.activeDialog,
            onConfirmDelete = { viewModel.onAction(LibraryAction.ConfirmDelete) },
            onDismiss = { viewModel.onAction(LibraryAction.DismissDialog) },
        )

        if (uiState.isImporting) {
            ImportLoadingOverlay()
        }
    }
}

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
                // Blank Body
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
                    books = listOf(
                        Book(
                            id = "1",
                            title = "The Adventures of Tom Sawyer",
                            author = "Mark Twain",
                            filePath = "books/1.fb2",
                            coverPath = null,
                            dateAdded = 300L,
                            isFavorite = true,
                            isFinished = false,
                        ),
                        Book(
                            id = "2",
                            title = "The Fellowship of the Ring (Book 1) (Illustrated Edition)",
                            author = "J.R.R. Tolkien",
                            filePath = "books/2.fb2",
                            coverPath = null,
                            dateAdded = 200L,
                            isFavorite = false,
                            isFinished = true,
                        ),
                    ),
                    hasBooksInActiveFilter = true,
                ),
                onAction = {},
                onImportClick = {},
            )
        }
    }
}
