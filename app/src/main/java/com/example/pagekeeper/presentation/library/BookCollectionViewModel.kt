package com.example.pagekeeper.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.domain.model.ImportResult
import com.example.pagekeeper.domain.repository.BookRepository
import com.example.pagekeeper.domain.usecase.ImportBookUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BookCollectionViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    private val importBookUseCase: ImportBookUseCase,
) : ViewModel() {

    private val _activeFilter = MutableStateFlow(BookFilter.ALL)
    private val _topBarMode = MutableStateFlow<TopBarMode>(TopBarMode.Normal)
    private val _isImporting = MutableStateFlow(false)
    private val _activeDialog = MutableStateFlow<LibraryDialog?>(null)

    private val _effects = Channel<LibraryEffect>(Channel.BUFFERED)
    val effects: Flow<LibraryEffect> = _effects.receiveAsFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val observedFilterBooks: StateFlow<FilterBooksSnapshot> = _activeFilter
        .flatMapLatest { filter ->
            bookRepository.observeBooks(filter).map { books ->
                FilterBooksSnapshot(
                    isLoaded = true,
                    filter = filter,
                    books = books,
                )
            }
        }
        .onEach { snapshot -> pruneSelection(snapshot.books) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = FilterBooksSnapshot(),
        )

    val uiState: StateFlow<LibraryUiState> = combine(
        observedFilterBooks,
        _topBarMode,
        _isImporting,
        _activeDialog,
    ) { snapshot, topBarMode, isImporting, activeDialog ->
        val visibleBooks = filterBooks(snapshot.books, topBarMode)
        LibraryUiState(
            isInitialLoadComplete = snapshot.isLoaded,
            activeFilter = snapshot.filter,
            books = visibleBooks,
            hasBooksInActiveFilter = snapshot.books.isNotEmpty(),
            topBarMode = topBarMode,
            isImporting = isImporting,
            activeDialog = activeDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LibraryUiState(),
    )

    fun onAction(action: LibraryAction) {
        if (_isImporting.value) return

        when (action) {
            is LibraryAction.SelectFilter -> selectFilter(action.filter)
            is LibraryAction.ImportFileSelected -> importFile(action.uriString)
            is LibraryAction.ToggleFavorite -> toggleFavorite(action.bookId)
            is LibraryAction.ToggleFinished -> toggleFinished(action.bookId)
            is LibraryAction.RequestShareBook -> shareBooks(listOf(action.bookId), exitSelection = false)
            LibraryAction.RequestShareSelected -> requestShareSelected()
            is LibraryAction.RequestDeleteBook -> requestDeleteBook(action.bookId)
            LibraryAction.RequestDeleteSelected -> requestDeleteSelected()
            LibraryAction.ConfirmDelete -> confirmDelete()
            LibraryAction.DismissDialog -> _activeDialog.value = null
            LibraryAction.EnterSearch -> enterSearch()
            is LibraryAction.UpdateSearchQuery -> updateSearchQuery(action.query)
            LibraryAction.ClearSearchQuery -> clearSearchQuery()
            LibraryAction.ExitSearch -> exitSearch()
            is LibraryAction.StartSelection -> startSelection(action.bookId)
            is LibraryAction.ToggleBookSelection -> toggleBookSelection(action.bookId)
            LibraryAction.ExitSelection -> exitSelection()
            LibraryAction.AddSelectedToFavorites -> addSelectedToFavorites()
        }
    }

    private fun selectFilter(filter: BookFilter) {
        _activeFilter.value = filter
        _topBarMode.value = TopBarMode.Normal
        _activeDialog.value = null
    }

    private fun importFile(uriString: String) {
        if (!_isImporting.compareAndSet(expect = false, update = true)) return
        _topBarMode.value = TopBarMode.Normal
        _activeDialog.value = null

        viewModelScope.launch {
            try {
                when (importBookUseCase(uriString)) {
                    is ImportResult.Success -> Unit
                    ImportResult.UnsupportedFormat -> {
                        _activeDialog.value = LibraryDialog.UnsupportedFormat
                    }
                    ImportResult.DuplicateBook -> {
                        _effects.send(LibraryEffect.ShowMessage(LibraryMessage.DUPLICATE_BOOK))
                    }
                    is ImportResult.ParseError -> {
                        _effects.send(LibraryEffect.ShowMessage(LibraryMessage.PARSE_ERROR))
                    }
                    is ImportResult.StorageError -> {
                        _effects.send(LibraryEffect.ShowMessage(LibraryMessage.STORAGE_ERROR))
                    }
                }
            } finally {
                _isImporting.value = false
            }
        }
    }

    private fun toggleFavorite(bookId: String) {
        viewModelScope.launch {
            bookRepository.toggleFavorite(bookId)
        }
    }

    private fun toggleFinished(bookId: String) {
        viewModelScope.launch {
            bookRepository.toggleFinished(bookId)
        }
    }

    private fun requestShareSelected() {
        val currentSelection = _topBarMode.value as? TopBarMode.Selection ?: return
        val orderedIds = observedFilterBooks.value.books
            .map { it.id }
            .filter { it in currentSelection.selectedIds }
        if (orderedIds.isEmpty()) return
        shareBooks(orderedIds, exitSelection = true)
    }

    private fun shareBooks(bookIds: List<String>, exitSelection: Boolean) {
        if (exitSelection) {
            _topBarMode.value = TopBarMode.Normal
        }
        viewModelScope.launch {
            val uris = bookRepository.getShareUris(bookIds)
            if (uris.isNotEmpty()) {
                _effects.send(LibraryEffect.LaunchShareSheet(uris))
            } else {
                _effects.send(LibraryEffect.ShowMessage(LibraryMessage.SHARE_FAILED))
            }
        }
    }

    private fun requestDeleteBook(bookId: String) {
        val book = observedFilterBooks.value.books.firstOrNull { it.id == bookId } ?: return
        _activeDialog.value = LibraryDialog.DeleteSingle(
            bookId = book.id,
            bookTitle = book.title,
        )
    }

    private fun requestDeleteSelected() {
        val currentSelection = _topBarMode.value as? TopBarMode.Selection ?: return
        val selectedIds = currentSelection.selectedIds
        if (selectedIds.isEmpty()) return

        if (selectedIds.size == 1) {
            val singleId = selectedIds.first()
            val book = observedFilterBooks.value.books.firstOrNull { it.id == singleId }
            if (book != null) {
                _activeDialog.value = LibraryDialog.DeleteSingle(
                    bookId = book.id,
                    bookTitle = book.title,
                )
                return
            }
        }
        _activeDialog.value = LibraryDialog.DeleteMultiple(selectedIds)
    }

    private fun confirmDelete() {
        val idsToDelete = when (val dialog = _activeDialog.value) {
            is LibraryDialog.DeleteSingle -> setOf(dialog.bookId)
            is LibraryDialog.DeleteMultiple -> dialog.bookIds
            LibraryDialog.UnsupportedFormat, null -> return
        }
        _activeDialog.value = null
        if (_topBarMode.value is TopBarMode.Selection) {
            _topBarMode.value = TopBarMode.Normal
        }
        viewModelScope.launch {
            bookRepository.deleteBooks(idsToDelete)
        }
    }

    private fun enterSearch() {
        if (_topBarMode.value !is TopBarMode.Search) {
            _topBarMode.value = TopBarMode.Search()
        }
    }

    private fun updateSearchQuery(query: String) {
        when (_topBarMode.value) {
            TopBarMode.Normal, is TopBarMode.Search -> {
                _topBarMode.value = TopBarMode.Search(query)
            }
            is TopBarMode.Selection -> Unit
        }
    }

    private fun clearSearchQuery() {
        if (_topBarMode.value is TopBarMode.Search) {
            _topBarMode.value = TopBarMode.Search(query = "")
        }
    }

    private fun exitSearch() {
        if (_topBarMode.value is TopBarMode.Search) {
            _topBarMode.value = TopBarMode.Normal
        }
    }

    private fun startSelection(bookId: String) {
        if (observedFilterBooks.value.books.none { it.id == bookId }) return
        _topBarMode.update { current ->
            val updatedIds = if (current is TopBarMode.Selection) {
                current.selectedIds + bookId
            } else {
                setOf(bookId)
            }
            TopBarMode.Selection(updatedIds)
        }
    }

    private fun toggleBookSelection(bookId: String) {
        _topBarMode.update { current ->
            if (current !is TopBarMode.Selection) return@update current
            val updatedIds = if (bookId in current.selectedIds) {
                current.selectedIds - bookId
            } else {
                if (observedFilterBooks.value.books.none { it.id == bookId }) return@update current
                current.selectedIds + bookId
            }
            if (updatedIds.isEmpty()) TopBarMode.Normal else TopBarMode.Selection(updatedIds)
        }
    }

    private fun exitSelection() {
        if (_topBarMode.value is TopBarMode.Selection) {
            _topBarMode.value = TopBarMode.Normal
        }
    }

    private fun addSelectedToFavorites() {
        val currentSelection = _topBarMode.value as? TopBarMode.Selection ?: return
        val selectedIds = currentSelection.selectedIds
        if (selectedIds.isEmpty()) return
        _topBarMode.value = TopBarMode.Normal
        viewModelScope.launch {
            bookRepository.markFavorites(selectedIds)
        }
    }

    private fun pruneSelection(availableBooks: List<Book>) {
        _topBarMode.update { mode ->
            if (mode !is TopBarMode.Selection) return@update mode
            val availableIds = availableBooks.mapTo(mutableSetOf()) { it.id }
            val remaining = mode.selectedIds.intersect(availableIds)
            if (remaining.isEmpty()) TopBarMode.Normal else TopBarMode.Selection(remaining)
        }
    }

    private fun filterBooks(books: List<Book>, topBarMode: TopBarMode): List<Book> {
        if (topBarMode !is TopBarMode.Search) return books
        val normalizedQuery = topBarMode.query.trim()
        if (normalizedQuery.isEmpty()) return books
        return books.filter { book ->
            book.title.contains(normalizedQuery, ignoreCase = true) ||
                book.author.contains(normalizedQuery, ignoreCase = true)
        }
    }

    private data class FilterBooksSnapshot(
        val isLoaded: Boolean = false,
        val filter: BookFilter = BookFilter.ALL,
        val books: List<Book> = emptyList(),
    )
}
