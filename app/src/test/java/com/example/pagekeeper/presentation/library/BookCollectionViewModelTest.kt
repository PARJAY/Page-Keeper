package com.example.pagekeeper.presentation.library

import app.cash.turbine.test
import com.example.pagekeeper.data.fb2.XmlPullFb2MetadataParser
import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.domain.storage.BookFileStorage
import com.example.pagekeeper.domain.storage.TempFileWithHash
import com.example.pagekeeper.domain.usecase.ImportBookUseCase
import com.example.pagekeeper.testing.FakeBookFileStorage
import com.example.pagekeeper.testing.FakeBookRepository
import com.example.pagekeeper.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.kxml2.io.KXmlParser

@OptIn(ExperimentalCoroutinesApi::class)
class BookCollectionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private var nextId = 1
    private var nextTimestamp = 1_000L

    private fun createViewModel(
        repository: FakeBookRepository = FakeBookRepository(),
        fileStorage: BookFileStorage = FakeBookFileStorage(),
    ): BookCollectionViewModel {
        val parser = XmlPullFb2MetadataParser(parserFactory = { KXmlParser() })
        val importUseCase = ImportBookUseCase(
            fileStorage = fileStorage,
            metadataParser = parser,
            bookRepository = repository,
            ioDispatcher = mainDispatcherRule.testDispatcher,
            idGenerator = { "imported-${nextId++}" },
            clock = { nextTimestamp++ },
        )
        return BookCollectionViewModel(
            bookRepository = repository,
            importBookUseCase = importUseCase,
        )
    }

    // T4.1: Initial Room emission sets splash readiness (even when library is empty)
    @Test
    fun initialLoad_startsFalse_andBecomesTrueOnFirstEmptyEmission() = runTest {
        val repository = FakeBookRepository(initialBooks = null)
        val viewModel = createViewModel(repository = repository)
        runCurrent()

        assertThat(viewModel.uiState.value.isInitialLoadComplete).isFalse()

        repository.emitBooks(emptyList())
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.isInitialLoadComplete).isTrue()
        assertThat(viewModel.uiState.value.books).isEmpty()
        assertThat(viewModel.uiState.value.hasBooksInActiveFilter).isFalse()
    }

    // T4.2: Filter switching updates observed list and exits Search/Selection cleanly
    @Test
    fun selectFilter_switchesBooks_andExitsActiveSearchAndSelection() = runTest {
        val books = listOf(
            sampleBook(id = "b1", title = "Dune", dateAdded = 100L, isFavorite = true),
            sampleBook(id = "b2", title = "Foundation", dateAdded = 200L, isFinished = true),
            sampleBook(id = "b3", title = "Neuromancer", dateAdded = 300L),
        )
        val viewModel = createViewModel(repository = FakeBookRepository(books))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b3", "b2", "b1").inOrder()

        // Active search exits when switching to FAVORITES
        viewModel.onAction(LibraryAction.EnterSearch)
        viewModel.onAction(LibraryAction.UpdateSearchQuery("Dune"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Search("Dune"))

        viewModel.onAction(LibraryAction.SelectFilter(BookFilter.FAVORITES))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.activeFilter).isEqualTo(BookFilter.FAVORITES)
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b1")

        // Active selection exits when switching to FINISHED
        viewModel.onAction(LibraryAction.StartSelection("b1"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Selection(setOf("b1")))

        viewModel.onAction(LibraryAction.SelectFilter(BookFilter.FINISHED))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.activeFilter).isEqualTo(BookFilter.FINISHED)
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b2")
        assertThat(viewModel.uiState.value.isInitialLoadComplete).isTrue()
    }

    // T4.3: Case-insensitive Unicode search (English + Cyrillic) across title and author
    @Test
    fun search_filtersCaseInsensitiveUnicodeByTitleAndAuthor_andReportsNoResults() = runTest {
        val books = listOf(
            sampleBook(id = "b1", title = "Harry Potter", author = "J. K. Rowling", dateAdded = 300L),
            sampleBook(id = "b2", title = "Война и мир", author = "Лев Толстой", dateAdded = 200L),
            sampleBook(id = "b3", title = "Преступление и наказание", author = "Фёдор Достоевский", dateAdded = 100L),
        )
        val viewModel = createViewModel(repository = FakeBookRepository(books))
        advanceUntilIdle()

        // English case-insensitive title match
        viewModel.onAction(LibraryAction.UpdateSearchQuery("  HARRY "))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b1")
        assertThat(viewModel.uiState.value.isSearchNoResults).isFalse()

        // Cyrillic case-insensitive title match
        viewModel.onAction(LibraryAction.UpdateSearchQuery("война"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b2")

        // Cyrillic case-insensitive author match
        viewModel.onAction(LibraryAction.UpdateSearchQuery("ДОСТОЕВСКИЙ"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b3")

        // Non-matching query shows no results state
        viewModel.onAction(LibraryAction.UpdateSearchQuery("Nonexistent"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books).isEmpty()
        assertThat(viewModel.uiState.value.isSearchNoResults).isTrue()
        assertThat(viewModel.uiState.value.hasBooksInActiveFilter).isTrue()
    }

    // T4.4: Search clear resets query while staying in Search mode; Exit returns to Normal
    @Test
    fun search_clearKeepsSearchMode_andExitReturnsToNormal() = runTest {
        val books = listOf(
            sampleBook(id = "b1", title = "Dune", dateAdded = 200L),
            sampleBook(id = "b2", title = "Solaris", dateAdded = 100L),
        )
        val viewModel = createViewModel(repository = FakeBookRepository(books))
        advanceUntilIdle()

        viewModel.onAction(LibraryAction.EnterSearch)
        viewModel.onAction(LibraryAction.UpdateSearchQuery("Dune"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b1")

        viewModel.onAction(LibraryAction.ClearSearchQuery)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Search(""))
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b1", "b2").inOrder()
        assertThat(viewModel.uiState.value.isSearchNoResults).isFalse()

        viewModel.onAction(LibraryAction.ExitSearch)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)
    }

    // T4.5: Multi-select activation, toggling, auto-exit on 0 selected, and reactive pruning
    @Test
    fun selection_activatesOnLongPress_andAutoExitsWhenAllDeselectedOrRemoved() = runTest {
        val books = listOf(
            sampleBook(id = "b1", title = "Dune", dateAdded = 200L),
            sampleBook(id = "b2", title = "Solaris", dateAdded = 100L),
        )
        val repository = FakeBookRepository(books)
        val viewModel = createViewModel(repository = repository)
        advanceUntilIdle()

        // Long-press from Search mode transitions directly into Selection
        viewModel.onAction(LibraryAction.UpdateSearchQuery("Dune"))
        viewModel.onAction(LibraryAction.StartSelection("b1"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Selection(setOf("b1")))

        // Add second book, then deselect both -> auto-exits to Normal
        viewModel.onAction(LibraryAction.ToggleBookSelection("b2"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Selection(setOf("b1", "b2")))

        viewModel.onAction(LibraryAction.ToggleBookSelection("b1"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Selection(setOf("b2")))

        viewModel.onAction(LibraryAction.ToggleBookSelection("b2"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)

        // Explicit ExitSelection
        viewModel.onAction(LibraryAction.StartSelection("b1"))
        viewModel.onAction(LibraryAction.ExitSelection)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)

        // Reactive pruning if selected book disappears from current filter
        viewModel.onAction(LibraryAction.StartSelection("b1"))
        advanceUntilIdle()
        repository.emitBooks(listOf(books[1]))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)
    }

    // T4.6: Bulk Add to Favorites & Bulk/Single Share emit URIs and exit Selection
    @Test
    fun bulkActions_markFavoritesAndShareOrderedUris_thenExitSelection() = runTest {
        val books = listOf(
            sampleBook(id = "b1", title = "Older", dateAdded = 100L, isFavorite = false),
            sampleBook(id = "b2", title = "Newer", dateAdded = 200L, isFavorite = false),
        )
        val repository = FakeBookRepository(books)
        val viewModel = createViewModel(repository = repository)
        advanceUntilIdle()

        // Bulk favorite marks selected books and exits selection
        viewModel.onAction(LibraryAction.StartSelection("b1"))
        viewModel.onAction(LibraryAction.ToggleBookSelection("b2"))
        viewModel.onAction(LibraryAction.AddSelectedToFavorites)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)
        assertThat(viewModel.uiState.value.books.all { it.isFavorite }).isTrue()

        // Bulk share preserves newest-first display order and exits selection
        viewModel.effects.test {
            viewModel.onAction(LibraryAction.StartSelection("b1"))
            viewModel.onAction(LibraryAction.ToggleBookSelection("b2"))
            viewModel.onAction(LibraryAction.RequestShareSelected)
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)
            assertThat(awaitItem()).isEqualTo(
                LibraryEffect.LaunchShareSheet(
                    listOf(
                        "content://com.example.pagekeeper.fileprovider/books/b2.fb2",
                        "content://com.example.pagekeeper.fileprovider/books/b1.fb2",
                    ),
                ),
            )

            // Single share with missing backing file emits typed error effect
            repository.missingShareBookIds = setOf("b1")
            viewModel.onAction(LibraryAction.RequestShareBook("b1"))
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(LibraryEffect.ShowMessage(LibraryMessage.SHARE_FAILED))
            cancelAndIgnoreRemainingEvents()
        }
    }

    // T4.7: Single & Multi Delete confirmation flow (cancel vs confirm)
    @Test
    fun delete_singleAndMultipleDialogs_cancelPreservesBooks_confirmDeletesAndExitsSelection() = runTest {
        val books = listOf(
            sampleBook(id = "b1", title = "Dune", dateAdded = 300L),
            sampleBook(id = "b2", title = "Solaris", dateAdded = 200L),
            sampleBook(id = "b3", title = "Hyperion", dateAdded = 100L),
        )
        val viewModel = createViewModel(repository = FakeBookRepository(books))
        advanceUntilIdle()

        // Single delete -> cancel keeps book
        viewModel.onAction(LibraryAction.RequestDeleteBook("b1"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.activeDialog)
            .isEqualTo(LibraryDialog.DeleteSingle(bookId = "b1", bookTitle = "Dune"))

        viewModel.onAction(LibraryAction.DismissDialog)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.activeDialog).isNull()
        assertThat(viewModel.uiState.value.books).hasSize(3)

        // Single delete -> confirm deletes only that book
        viewModel.onAction(LibraryAction.RequestDeleteBook("b1"))
        viewModel.onAction(LibraryAction.ConfirmDelete)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.activeDialog).isNull()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b2", "b3").inOrder()

        // Multi-select with 1 selected opens DeleteSingle with exact book title
        viewModel.onAction(LibraryAction.StartSelection("b2"))
        viewModel.onAction(LibraryAction.RequestDeleteSelected)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.activeDialog)
            .isEqualTo(LibraryDialog.DeleteSingle(bookId = "b2", bookTitle = "Solaris"))
        viewModel.onAction(LibraryAction.DismissDialog)

        // Multi-select with 2 selected opens DeleteMultiple and confirm exits Selection
        viewModel.onAction(LibraryAction.ToggleBookSelection("b3"))
        viewModel.onAction(LibraryAction.RequestDeleteSelected)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.activeDialog)
            .isEqualTo(LibraryDialog.DeleteMultiple(setOf("b2", "b3")))

        viewModel.onAction(LibraryAction.ConfirmDelete)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.activeDialog).isNull()
        assertThat(viewModel.uiState.value.topBarMode).isEqualTo(TopBarMode.Normal)
        assertThat(viewModel.uiState.value.books).isEmpty()
    }

    // T4.8a: Import loading overlay blocks duplicate triggers and updates list on success
    @Test
    fun import_showsLoadingOverlay_ignoresConcurrentActions_andAddsBookOnSuccess() = runTest {
        val gate = CompletableDeferred<Unit>()
        val backingStorage = FakeBookFileStorage().apply {
            registerSource("content://valid", "dune.fb2", VALID_FB2.toByteArray())
            registerSource("content://other", "other.fb2", OTHER_VALID_FB2.toByteArray())
        }
        val gatedStorage = GatingBookFileStorage(backingStorage, gate)
        val repository = FakeBookRepository(
            listOf(
                sampleBook(id = "existing", title = "Existing", dateAdded = 500L),
                sampleBook(id = "existing2", title = "Existing Favorite", dateAdded = 600L, isFavorite = true)
            ),
        )
        val viewModel = createViewModel(repository = repository, fileStorage = gatedStorage)
        advanceUntilIdle()

        viewModel.onAction(LibraryAction.ImportFileSelected("content://valid"))
        runCurrent()

        assertThat(viewModel.uiState.value.isImporting).isTrue()

        // Interactions & duplicate import triggers while importing must be ignored
        viewModel.onAction(LibraryAction.ImportFileSelected("content://other"))
        viewModel.onAction(LibraryAction.ToggleFavorite("existing"))
        viewModel.onAction(LibraryAction.ToggleFavorite("existing2"))
        runCurrent()

        gate.complete(Unit)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.isImporting).isFalse()
        assertThat(viewModel.uiState.value.books.map { it.title })
            .containsExactly("Dune", "Existing Favorite", "Existing")
            .inOrder()
        assertThat(viewModel.uiState.value.books.first { it.id == "existing" }.isFavorite).isFalse()
        assertThat(viewModel.uiState.value.books.first { it.id == "existing2" }.isFavorite).isTrue()
    }

    // T4.8b: Import routes UnsupportedFormat to dialog and Duplicate/Parse/Storage errors to typed effects
    @Test
    fun import_routesUnsupportedFormatToDialog_andErrorsToTypedEffects() = runTest {
        val storage = FakeBookFileStorage().apply {
            registerSource("content://pdf", "book.pdf", "pdf".toByteArray())
            registerSource("content://valid", "dune.fb2", VALID_FB2.toByteArray())
            registerSource("content://broken", "broken.fb2", "<FictionBook><broken".toByteArray())
            registerSource("content://unreadable", "io.fb2", VALID_FB2.toByteArray())
        }
        val viewModel = createViewModel(
            repository = FakeBookRepository(),
            fileStorage = storage,
        )
        advanceUntilIdle()

        viewModel.effects.test {
            // Unsupported format -> Dialog
            viewModel.onAction(LibraryAction.ImportFileSelected("content://pdf"))
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.activeDialog)
                .isEqualTo(LibraryDialog.UnsupportedFormat)
            assertThat(viewModel.uiState.value.isImporting).isFalse()
            viewModel.onAction(LibraryAction.DismissDialog)
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.activeDialog).isNull()

            // First valid import succeeds (no error effect), second triggers DuplicateBook effect
            viewModel.onAction(LibraryAction.ImportFileSelected("content://valid"))
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.books).hasSize(1)

            viewModel.onAction(LibraryAction.ImportFileSelected("content://valid"))
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(LibraryEffect.ShowMessage(LibraryMessage.DUPLICATE_BOOK))

            // Malformed XML -> ParseError effect
            viewModel.onAction(LibraryAction.ImportFileSelected("content://broken"))
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(LibraryEffect.ShowMessage(LibraryMessage.PARSE_ERROR))

            // Storage read failure -> StorageError effect
            storage.copyFailure = IOException("Disk full")
            viewModel.onAction(LibraryAction.ImportFileSelected("content://unreadable"))
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(LibraryEffect.ShowMessage(LibraryMessage.STORAGE_ERROR))

            cancelAndIgnoreRemainingEvents()
        }
    }

    // T4.9: Toggle Favorite & Finished symmetrically; book can appear in both filters
    @Test
    fun toggleFavoriteAndFinished_toggleSymmetrically_andBookAppearsInBothFilters() = runTest {
        val book = sampleBook(id = "b1", title = "Dune", dateAdded = 100L)
        val viewModel = createViewModel(repository = FakeBookRepository(listOf(book)))
        advanceUntilIdle()

        viewModel.onAction(LibraryAction.ToggleFavorite("b1"))
        viewModel.onAction(LibraryAction.ToggleFinished("b1"))
        advanceUntilIdle()

        val updated = viewModel.uiState.value.books.single()
        assertThat(updated.isFavorite).isTrue()
        assertThat(updated.isFinished).isTrue()

        viewModel.onAction(LibraryAction.SelectFilter(BookFilter.FAVORITES))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b1")

        viewModel.onAction(LibraryAction.SelectFilter(BookFilter.FINISHED))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b1")

        // Toggling off removes it from FINISHED while keeping it in FAVORITES
        viewModel.onAction(LibraryAction.ToggleFinished("b1"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books).isEmpty()

        viewModel.onAction(LibraryAction.SelectFilter(BookFilter.FAVORITES))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books.map { it.id }).containsExactly("b1")

        viewModel.onAction(LibraryAction.ToggleFavorite("b1"))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.books).isEmpty()
    }

    private fun sampleBook(
        id: String,
        title: String,
        author: String = "Author",
        dateAdded: Long = 100L,
        isFavorite: Boolean = false,
        isFinished: Boolean = false,
    ): Book = Book(
        id = id,
        title = title,
        author = author,
        filePath = "books/$id.fb2",
        coverPath = null,
        dateAdded = dateAdded,
        isFavorite = isFavorite,
        isFinished = isFinished,
    )

    private class GatingBookFileStorage(
        private val delegate: FakeBookFileStorage,
        private val gate: CompletableDeferred<Unit>,
    ) : BookFileStorage by delegate {
        override suspend fun copyToTempAndHash(uriString: String): TempFileWithHash {
            gate.await()
            return delegate.copyToTempAndHash(uriString)
        }
    }

    private companion object {
        val VALID_FB2 = """
            <?xml version="1.0" encoding="utf-8"?>
            <FictionBook>
              <description>
                <title-info>
                  <book-title>Dune</book-title>
                  <author>
                    <first-name>Frank</first-name>
                    <last-name>Herbert</last-name>
                  </author>
                </title-info>
              </description>
            </FictionBook>
        """.trimIndent()

        val OTHER_VALID_FB2 = """
            <?xml version="1.0" encoding="utf-8"?>
            <FictionBook>
              <description>
                <title-info>
                  <book-title>Foundation</book-title>
                </title-info>
              </description>
            </FictionBook>
        """.trimIndent()
    }
}
