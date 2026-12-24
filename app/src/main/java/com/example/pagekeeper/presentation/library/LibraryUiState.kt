package com.example.pagekeeper.presentation.library

import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter

data class LibraryUiState(
    val isInitialLoadComplete: Boolean = false,
    val activeFilter: BookFilter = BookFilter.ALL,
    val books: List<Book> = emptyList(),
    val hasBooksInActiveFilter: Boolean = false,
    val topBarMode: TopBarMode = TopBarMode.Normal,
    val isImporting: Boolean = false,
    val activeDialog: LibraryDialog? = null,
) {
    val isSearchNoResults: Boolean
        get() = topBarMode is TopBarMode.Search &&
            topBarMode.query.isNotBlank() &&
            books.isEmpty()
}

sealed interface TopBarMode {
    data object Normal : TopBarMode
    data class Search(val query: String = "") : TopBarMode
    data class Selection(val selectedIds: Set<String>) : TopBarMode
}

sealed interface LibraryDialog {
    data object UnsupportedFormat : LibraryDialog
    data class DeleteSingle(val bookId: String, val bookTitle: String) : LibraryDialog
    data class DeleteMultiple(val bookIds: Set<String>) : LibraryDialog
}
