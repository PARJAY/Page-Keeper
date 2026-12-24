package com.example.pagekeeper.presentation.library

import com.example.pagekeeper.domain.model.BookFilter

sealed interface LibraryAction {
    data class SelectFilter(val filter: BookFilter) : LibraryAction
    data class ImportFileSelected(val uriString: String) : LibraryAction

    data class ToggleFavorite(val bookId: String) : LibraryAction
    data class ToggleFinished(val bookId: String) : LibraryAction

    data class RequestShareBook(val bookId: String) : LibraryAction
    data object RequestShareSelected : LibraryAction

    data class RequestDeleteBook(val bookId: String) : LibraryAction
    data object RequestDeleteSelected : LibraryAction
    data object ConfirmDelete : LibraryAction
    data object DismissDialog : LibraryAction

    data object EnterSearch : LibraryAction
    data class UpdateSearchQuery(val query: String) : LibraryAction
    data object ClearSearchQuery : LibraryAction
    data object ExitSearch : LibraryAction

    data class StartSelection(val bookId: String) : LibraryAction
    data class ToggleBookSelection(val bookId: String) : LibraryAction
    data object ExitSelection : LibraryAction
    data object AddSelectedToFavorites : LibraryAction
}
